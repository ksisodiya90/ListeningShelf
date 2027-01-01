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
    results = null
    query = ""
    go(3)
}

@Composable
fun SearchPage() {
    val app = wave.current
    val route = nav.current
    val q = route.query.trim()
    val keyboard = LocalSoftwareKeyboardController.current
    val url = q.contains("://") || q.startsWith("www.", true)
    val valid = validFeed(q)
    val source = route.directory
    var failed by remember(q, source) { mutableStateOf(false) }
    var retry by remember { mutableIntStateOf(0) }
    fun change(value: String) {
        route.directory = ""
        route.results = null
        route.query = value
    }
    LaunchedEffect(source, q, retry) {
        if (source.isEmpty() || url || q.isBlank() || route.results != null) return@LaunchedEffect
        failed = false
        try {
            route.results = withContext(Dispatchers.IO) {
                val term = encode(q)
                if (source == "Podverse")
                    parsePodverse(fetch("https://api.podverse.fm/api/v1/podcast?searchTitle=$term"))
                else parseFyyd(fetch("https://api.fyyd.de/0.2/search/podcast?count=36&title=$term"))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            failed = true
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
    fun submit() {
        keyboard?.hide()
        if (valid) route.open(Show(feed = q))
    }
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
                        KeyboardOptions(imeAction = if (valid) ImeAction.Go else ImeAction.Done),
                    keyboardActions = KeyboardActions(onGo = { submit() }, onDone = { submit() }),
                )
                Gap(14)
                if (!url) {
                    if (q.isEmpty()) {
                        Label("Explore a topic", 18, true)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(listOf("Science", "Comedy", "History", "Technology", "News", "Music")) { topic ->
                                Chip(topic) { change(topic) }
                            }
                        }
                        Gap(12)
                    }
                    Label(if (q.isBlank()) "Enter a title or pick a topic, then choose Podverse or fyyd."
                          else "Tap a directory to share your search with it.", 14, color = muted)
                    Gap(10)
                    if (q.isNotBlank()) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("Podverse", "fyyd").forEach { name ->
                                Chip(name, I.Search, if (name == source) purple else lavender,
                                     mod = Modifier.weight(1f)) {
                                    keyboard?.hide()
                                    route.results = null
                                    route.directory = name
                                    retry++
                                }
                            }
                        }
                        Gap(12)
                    }
                }
                if (q.isEmpty() || url) {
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
                                submit()
                            }
                        }
                    }
                    PolicyButton("Privacy policy", "privacy.txt")
                }
            }
        }
        if (!url && source.isNotEmpty()) {
            item {
                Heading(source)
                Column(Modifier.padding(horizontal = 18.dp)) {
                    when {
                        failed -> Chip("Try again", I.Refresh) { retry++ }
                        route.results == null -> LinearProgressIndicator(Modifier.fillMaxWidth())
                        route.results.isNullOrEmpty() -> Label("No public shows found. Try another title or directory.", 14)
                    }
                }
            }
            items(route.results.orEmpty(), key = { "directory:" + it.feed }) { ShowRow(it) }
        }
        if (!url && matches.isNotEmpty()) item {
            Heading("On your shelf")
        }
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
