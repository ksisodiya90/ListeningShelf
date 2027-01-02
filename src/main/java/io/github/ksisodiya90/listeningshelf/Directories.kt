package io.github.ksisodiya90.listeningshelf

import org.json.JSONArray
import org.json.JSONObject

private fun JSONArray.shows(map: (JSONObject) -> Show?): List<Show> =
    (0 until length())
        .mapNotNull { optJSONObject(it)?.let(map) }
        .filter { validFeed(it.feed) && it.title.isNotBlank() }
        .distinctBy { it.feed }
        .take(36)
        .map { it.copy(art = it.art.takeIf(::validFeed).orEmpty()) }

private fun JSONObject.label(key: String) =
    optString(key).trim().takeUnless { it == "null" }.orEmpty()

fun parsePodverse(body: String): List<Show> =
    JSONArray(body).getJSONArray(0).shows { row ->
        if (row.optBoolean("credentialsRequired")) return@shows null
        val urls = row.optJSONArray("feedUrls") ?: return@shows null
        val feed =
            (0 until urls.length())
                .mapNotNull { urls.optJSONObject(it)?.label("url") }
                .firstOrNull { it.startsWith("https://") } ?: return@shows null
        Show(
            row.label("title"),
            row.label("author").ifBlank { "Podverse" },
            feed,
            row.label("shrunkImageUrl").ifBlank { row.label("imageUrl").replace("&amp;", "&") },
        )
    }

fun parseFyyd(body: String): List<Show> {
    val response = JSONObject(body)
    check(response.optInt("status") == 1)
    return response.getJSONArray("data").shows { row ->
        Show(
            row.label("title"),
            row.label("author").ifBlank { "fyyd" },
            row.label("xmlURL"),
            row.label("smallImageURL").ifBlank { row.label("imgURL") },
        )
    }
}

val catalogs = listOf("Podverse", "fyyd", "Apple")
val shelves = listOf("Top charts", "Trending", "New")
val markets =
    listOf(
        "US",
        "IN",
        "GB",
        "CA",
        "AU",
        "DE",
        "FR",
        "ES",
        "BR",
        "JP",
        "IT",
        "MX",
        "NZ",
        "IE",
        "ZA",
        "NL",
        "SE",
        "SG",
        "PH",
    )

fun appleShows(body: String, order: List<String> = emptyList()): List<Show> {
    val rows = JSONObject(body).getJSONArray("results")
    val shows =
        (0 until rows.length()).mapNotNull { index ->
            val row = rows.optJSONObject(index) ?: return@mapNotNull null
            val feed = row.label("feedUrl")
            val title = row.label("collectionName").ifBlank { row.label("trackName") }
            if (!validFeed(feed) || title.isBlank() || row.optDouble("collectionPrice", 0.0) > 0)
                return@mapNotNull null
            row.label("collectionId").ifBlank { row.label("trackId") } to
                Show(title, row.label("artistName"), feed)
        }
    val byId = shows.toMap()
    return (if (order.isEmpty()) shows.map { it.second }
        else order.mapIndexedNotNull { index, id -> byId[id]?.apply { chartRank = index + 1 } })
        .distinctBy { it.feed }
}

fun discover(
    source: String,
    term: String,
    country: String,
    read: (String) -> String = ::fetch,
): List<Show> {
    val q = encode(term)
    val pv = "https://api.podverse.fm/api/v1/podcast?"
    val fy = "https://api.fyyd.de/0.2/"
    return when (source) {
        "Top charts" -> {
            val body =
                read(
                    "https://rss.marketingtools.apple.com/api/v2/$country/podcasts/top/25/podcasts.json"
                )
            val rows = JSONObject(body).getJSONObject("feed").getJSONArray("results")
            val ids =
                (0 until rows.length())
                    .mapNotNull {
                        rows.optJSONObject(it)?.label("id")?.takeIf { id ->
                            id.isNotEmpty() && id.all(Char::isDigit)
                        }
                    }
                    .distinct()
                    .take(25)
            if (ids.isEmpty()) emptyList()
            else
                appleShows(
                    read(
                        "https://itunes.apple.com/lookup?country=$country&entity=podcast&id=" +
                            ids.joinToString(",")
                    ),
                    ids,
                )
        }
        "Trending" -> parsePodverse(read(pv + "sort=top-past-day"))
        "New" -> {
            val url = fy + "podcasts?count=20"
            val first = read(url)
            val last =
                JSONObject(first).getJSONObject("meta").getJSONObject("paging").getInt("last_page")
            fun page(n: Int) = parseFyyd(if (n == 0) first else read("$url&page=$n")).asReversed()
            val newest = page(last)
            val previous =
                if (newest.size < 12 && last > 0)
                    runCatching { page(last - 1) }.getOrDefault(emptyList())
                else emptyList()
            (newest + previous).distinctBy { it.feed }.take(20)
        }
        "Apple" ->
            appleShows(
                read(
                    "https://itunes.apple.com/search?country=$country&media=podcast&entity=podcast&limit=25&term=$q"
                )
            )
        "Podverse" -> parsePodverse(read(pv + "searchTitle=$q"))
        "fyyd" -> parseFyyd(read(fy + "search/podcast?count=36&title=$q"))
        else -> error("Unknown directory")
    }
}

fun blend(groups: List<List<Show>>): List<Show> =
    (0 until (groups.maxOfOrNull { it.size } ?: 0))
        .flatMap { i -> groups.mapNotNull { it.getOrNull(i) } }
        .distinctBy { it.feed.trimEnd('/') }
