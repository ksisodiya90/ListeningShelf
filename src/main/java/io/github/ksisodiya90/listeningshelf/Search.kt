@file:OptIn(
    androidx.compose.material3.ExperimentalMaterial3Api::class,
    androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class,
)

package io.github.ksisodiya90.listeningshelf

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.*
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.automirrored.rounded.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.platform.*
import androidx.compose.ui.text.font.*
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.*
import androidx.compose.ui.unit.*
import kotlin.math.*
import kotlinx.coroutines.*

@Composable
fun PolicyButton(title: String, file: String) {
    val app = wave.current
    var open by remember { mutableStateOf(false) }
    TextButton({ open = true }) { Text(title) }
    if (open)
        AlertDialog(
            onDismissRequest = { open = false },
            title = { Label(title, 20, true) },
            text = {
                val body =
                    remember(file) { app.assets.open(file).bufferedReader().use { it.readText() } }
                androidx.compose.foundation.text.selection.SelectionContainer {
                    Text(body, Modifier.verticalScroll(rememberScrollState()))
                }
            },
            confirmButton = { TextButton({ open = false }) { Text("Close") } },
        )
}

fun Nav.addFeed() {
    directory = ""
    query = ""
    go(1)
}

@Composable
fun SearchPage() {
    val app = wave.current
    val route = nav.current
    val q = route.query.trim()
    val keyboard = LocalSoftwareKeyboardController.current
    val url = q.contains("://") || q.startsWith("www.", true)
    val valid = validFeed(q)
    var country by remember {
        mutableStateOf(
            app.prefs.getString("market", null)?.takeIf { it in markets }
                ?: java.util.Locale.getDefault().country.takeIf { it in markets }
                ?: "US"
        )
    }
    val source = if (url) "" else if (q.isBlank()) route.browse else route.directory
    val providers =
        when (source) {
            "" -> emptyList()
            "All" -> catalogs
            else -> listOf(source)
        }
    var retry by remember { mutableIntStateOf(0) }
    val groups = remember(q, source, country, retry) { mutableStateMapOf<String, List<Show>>() }
    val errors = remember(q, source, country, retry) { mutableStateListOf<String>() }
    val results = blend(providers.mapNotNull { groups[it] })
    val loading = groups.size + errors.size < providers.size
    fun change(value: String) {
        route.directory = ""
        route.query = value
    }
    fun search(provider: String = "All") {
        keyboard?.hide()
        if (valid) route.open(Show(feed = q))
        else if (!url && q.isNotBlank()) route.directory = provider
    }
    fun key(name: String) =
        name + ":" + (if (name == "Apple" || name == "Top charts") country else "") + ":" + q
    LaunchedEffect(source, q, country, retry) {
        providers.forEach { name ->
            launch {
                val id = key(name)
                val cached = route.directoryCache[id]
                if (
                    cached != null &&
                        android.os.SystemClock.elapsedRealtime() - cached.first < 900000L
                ) {
                    groups[name] = cached.second
                    return@launch
                }
                try {
                    val shows =
                        withContext(Dispatchers.IO) { discover(name, q, country.lowercase()) }
                    groups[name] = shows
                    route.directoryCache[id] = android.os.SystemClock.elapsedRealtime() to shows
                    if (route.directoryCache.size > 24)
                        route.directoryCache.remove(route.directoryCache.keys.first())
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    errors.add(name)
                }
            }
        }
    }
    val matches =
        (app.followed + original)
            .distinctBy { it.feed }
            .filter { it.title.contains(q, true) || it.author.contains(q, true) }
    val episodes =
        if (q.isBlank() || url) emptyList()
        else
            (app.history +
                    app.queue +
                    app.saved +
                    app.likes +
                    app.followed.flatMap { app.feeds[it.feed].orEmpty() })
                .distinctBy { it.id }
                .filter { it.title.contains(q, true) }
                .take(25)
    LazyColumn(
        Modifier.fillMaxSize().statusBarsPadding(),
        contentPadding = PaddingValues(bottom = 26.dp),
    ) {
        item {
            PageTitle("Discover")
            Column(Modifier.padding(horizontal = 16.dp)) {
                OutlinedTextField(
                    route.query,
                    { change(it) },
                    Modifier.fillMaxWidth(),
                    placeholder = {
                        Text("Search or paste RSS link", fontSize = 14.sp, maxLines = 1)
                    },
                    leadingIcon = { Icon(if (url) I.RssFeed else I.Search, null) },
                    isError = url && !valid,
                    singleLine = true,
                    shape = pill,
                    trailingIcon = {
                        if (route.query.isNotEmpty()) Round(I.Close, "Clear") { change("") }
                    },
                    keyboardOptions =
                        KeyboardOptions(imeAction = if (valid) ImeAction.Go else ImeAction.Search),
                    keyboardActions = KeyboardActions(onGo = { search() }, onSearch = { search() }),
                )
                Gap(14)
                if (!url) {
                    if (q.isBlank()) {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                            items(
                                listOf(
                                    "Science",
                                    "Comedy",
                                    "History",
                                    "Technology",
                                    "News",
                                    "Music",
                                    "Sports",
                                    "Business",
                                )
                            ) { topic ->
                                Chip(topic, bg = surfaceTile) {
                                    change(topic)
                                    route.directory = "All"
                                    keyboard?.hide()
                                }
                            }
                        }
                        Gap(16)
                    }
                    val choices = if (q.isBlank()) shelves else listOf("All") + catalogs
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        items(choices) { name ->
                            val active = source == name
                            Chip(
                                name,
                                if (name == "All") I.Search else null,
                                if (active) purple else lavender,
                                shape = rnd(if (active) 16 else 30),
                            ) {
                                if (q.isBlank()) route.browse = name else search(name)
                            }
                        }
                    }
                    if (q.isNotBlank() && source.isBlank()) {
                        Gap(10)
                        Label(
                            "Search all three directories or choose one above. Shelf matches stay local.",
                            14,
                            color = muted,
                        )
                    }
                    if (source.isNotEmpty()) {
                        Gap(10)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            val caption =
                                when (source) {
                                    "Top charts" -> "Apple Podcasts · Top shows"
                                    "Trending" -> "Podverse · Past 24 hours"
                                    "New" -> "New to fyyd · Recently listed"
                                    "All" -> "Podverse, fyyd & Apple"
                                    else -> source
                                }
                            Label(caption, 14, true, muted, Modifier.weight(1f))
                            if ("Apple" in providers || source == "Top charts") {
                                var expanded by remember { mutableStateOf(false) }
                                Box {
                                    Chip(country, I.KeyboardArrowDown, surfaceTile) {
                                        expanded = true
                                    }
                                    DropdownMenu(expanded, { expanded = false }) {
                                        markets.forEach { code ->
                                            DropdownMenuItem(
                                                text = {
                                                    Text(
                                                        java.util.Locale.Builder()
                                                            .setRegion(code)
                                                            .build()
                                                            .displayCountry
                                                    )
                                                },
                                                onClick = {
                                                    country = code
                                                    app.prefs
                                                        .edit()
                                                        .putString("market", code)
                                                        .apply()
                                                    expanded = false
                                                },
                                            )
                                        }
                                    }
                                }
                            }
                            Round(I.Refresh, "Refresh results") {
                                providers.forEach { route.directoryCache.remove(key(it)) }
                                retry++
                            }
                        }
                        if (loading) LinearProgressIndicator(Modifier.fillMaxWidth())
                        if (errors.isNotEmpty()) {
                            Label(
                                "Couldn’t reach " +
                                    errors.joinToString() +
                                    ". Tap refresh to retry.",
                                14,
                                color = muted,
                            )
                        } else if (!loading && results.isEmpty()) {
                            Label(
                                "No public feeds found. Try another directory or topic.",
                                14,
                                color = muted,
                            )
                        }
                    }
                }
                if (url) {
                    Column(
                        Modifier.fillMaxWidth().background(surfaceTile, rnd(26)).padding(16.dp)
                    ) {
                        Label(if (valid) "Preview this podcast" else "Add a podcast", 19, true)
                        Gap(7)
                        Label(
                            if (url && !valid)
                                "Use a public https:// feed URL without a password or fragment."
                            else if (valid)
                                "Preview connects to the publisher and media hosts. Tap Follow on the next page to add it."
                            else
                                "Paste a public RSS feed above. Previewing connects to its publisher and media hosts.",
                            14,
                            color = if (url && !valid) MaterialTheme.colorScheme.error else muted,
                        )
                        Gap(8)
                        Label(
                            "Use feeds you’re allowed to access. Avoid private links and access tokens.",
                            13,
                            color = muted,
                        )
                        if (valid) {
                            Gap(12)
                            Chip(
                                "Preview RSS feed",
                                I.RssFeed,
                                purple,
                                onAccent,
                                Modifier.fillMaxWidth(),
                            ) {
                                search()
                            }
                        }
                    }
                    PolicyButton("Privacy policy", "privacy.txt")
                }
            }
        }
        itemsIndexed(results, key = { _, show -> "directory:" + show.feed }) { index, show ->
            val knownArt = app.feeds[show.feed]?.firstOrNull()?.show?.art.orEmpty()
            if (show.art.isBlank() && (knownArt.isBlank() || source == "Top charts")) {
                Row(
                    Modifier.fillMaxWidth().bounce { route.open(show) }.padding(18.dp, 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        Modifier.size(60.dp)
                            .background(
                                if (show.chartRank == 1) purple
                                else if (index % 2 == 0) lavender else surfaceTile,
                                rnd(20),
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Label(
                            if (source == "Top charts") show.chartRank.toString()
                            else show.title.take(1).uppercase(),
                            23,
                            true,
                            if (show.chartRank == 1) onAccent else ink,
                        )
                    }
                    Column(Modifier.weight(1f)) {
                        Label(show.title, 17, true, lines = 2)
                        Label(show.author, 13, color = muted, lines = 1)
                    }
                    val following = app.followed.any { it.feed == show.feed }
                    Round(
                        if (following) I.Check else I.Add,
                        if (following) "Unfollow" else "Follow",
                    ) {
                        app.follow(show)
                    }
                }
            } else ShowRow(if (show.art.isBlank()) show.copy(art = knownArt) else show)
        }
        if (q.isBlank())
            item {
                Column(Modifier.padding(horizontal = 18.dp)) {
                    Label(
                        "Topics and keyboard searches use all three directories. Paste a public HTTPS feed to preview it directly.",
                        14,
                        color = muted,
                    )
                    PolicyButton("Privacy policy", "privacy.txt")
                }
            }
        if (!url && matches.isNotEmpty()) item { Heading("On your shelf") }
        if (!url) items(matches, key = { it.feed }) { ShowRow(it) }
        if (episodes.isNotEmpty()) {
            item { Heading("Episodes") }
            itemsIndexed(episodes) { i, e -> EpisodeCard(e, i) }
        }
        if (source.isEmpty() && !url && matches.isEmpty() && episodes.isEmpty())
            item {
                Empty(
                    I.Search,
                    "No matches on your shelf",
                    "Choose a directory above to search online.",
                )
            }
    }
}

fun validFeed(value: String): Boolean =
    runCatching {
            val u = java.net.URI(value)
            u.scheme == "https" &&
                !u.host.isNullOrBlank() &&
                u.rawUserInfo == null &&
                u.fragment == null
        }
        .getOrDefault(false)
