@file:OptIn(
    androidx.compose.foundation.layout.ExperimentalLayoutApi::class,
    androidx.compose.material3.ExperimentalMaterial3Api::class,
    androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class,
)

package io.github.ksisodiya90.listeningshelf

import android.content.ComponentName
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.*
import androidx.compose.material.icons.automirrored.rounded.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.platform.*
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.*
import androidx.compose.ui.text.style.*
import androidx.compose.ui.unit.*
import androidx.core.view.WindowCompat
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import kotlin.math.*
import kotlinx.coroutines.*

class Nav : androidx.lifecycle.ViewModel() {
    var settings by mutableStateOf(false)
    var tab by mutableIntStateOf(0)
    var show by mutableStateOf<Show?>(null)
    var full by mutableStateOf(false)
    var sheet by mutableStateOf("")
    var detail by mutableStateOf<Episode?>(null)
    var directory by mutableStateOf("")
    var browse by mutableStateOf("Top charts")
    val directoryCache = linkedMapOf<String, Pair<Long, List<Show>>>()
    var query by mutableStateOf("")
    var library by mutableStateOf("Shows")

    fun go(i: Int) {
        settings = false
        tab = i
        show = null
        full = false
        sheet = ""
    }

    fun open(s: Show) {
        settings = false
        show = s
        full = false
        sheet = ""
    }

    fun info(e: Episode) {
        detail = e
        sheet = "Episode"
    }
}

val nav = staticCompositionLocalOf<Nav> { error("No navigation") }

class MainActivity : ComponentActivity() {
    private val route by viewModels<Nav>()
    private val controller by lazy {
        MediaController.Builder(this, SessionToken(this, ComponentName(this, Radio::class.java)))
            .buildAsync()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val app = application as Wave
        controller
        if (savedInstanceState == null) incoming(intent)
        setContent {
            val theme = remember { Appearance(app) }
            val night =
                when (theme.mode) {
                    "Light" -> false
                    "Dark" -> true
                    else -> isSystemInDarkTheme()
                }
            CompositionLocalProvider(
                wave provides app,
                nav provides route,
                appearance provides theme,
                dark provides night,
            ) {
                MaterialExpressiveTheme(colorScheme = waveScheme(night, theme)) {
                    val darkPage = route.full || route.show != null
                    val current = app.current
                    val panel = remember { PanelMotion(app) }
                    SideEffect {
                        val bars = WindowCompat.getInsetsController(window, window.decorView)
                        bars.isAppearanceLightStatusBars =
                            !night && !darkPage
                        bars.isAppearanceLightNavigationBars =
                            !night && current == null && !darkPage
                    }
                    BackHandler(
                        route.settings || route.full || route.show != null || route.tab != 0
                    ) {
                        if (route.full) route.full = false
                        else if (route.settings) route.settings = false
                        else if (route.show != null) route.show = null else route.go(0)
                    }
                    val holder = rememberSaveableStateHolder()
                    val density = LocalDensity.current
                    val miniHeight =
                        if (current == null) 0
                        else
                            with(density) { 66.dp.roundToPx() } +
                                WindowInsets.navigationBars.getBottom(density)
                    LaunchedEffect(route.full, current != null, app.motion) {
                        panel.settle(route.full && current != null)
                    }
                    Box(
                        Modifier.fillMaxSize()
                            .background(if (current == null) paper else Color.Black)
                            .imePadding()
                            .followPlayer(panel, route, miniHeight, rememberTick()),
                        contentAlignment = Alignment.TopCenter,
                    ) {
                        Column(Modifier.widthIn(max = 660.dp).fillMaxSize()) {
                            Box(
                                Modifier.weight(1f)
                                    .fillMaxWidth()
                                    .clip(
                                        if (current == null) RectangleShape
                                        else
                                            RoundedCornerShape(
                                                bottomStart = 32.dp,
                                                bottomEnd = 32.dp,
                                            )
                                    )
                                    .background(paper)
                            ) {
                                AnimatedContent(
                                    targetState = route.settings to route.show,
                                    transitionSpec = {
                                        if (!app.motion)
                                            EnterTransition.None togetherWith ExitTransition.None
                                        else if (targetState.first || targetState.second != null)
                                            (slideInHorizontally(tween(300)) { it / 4 } +
                                                fadeIn(tween(210))) togetherWith
                                                (scaleOut(targetScale = .96f) + fadeOut(tween(140)))
                                        else
                                            (scaleIn(initialScale = .96f) +
                                                fadeIn(tween(180))) togetherWith
                                                (slideOutHorizontally(tween(230)) { it / 4 } +
                                                    fadeOut(tween(170)))
                                    },
                                    label = "Open details",
                                ) { (settings, show) ->
                                    if (settings) SettingsPage()
                                    else if (show != null) ShowPage(show)
                                    else
                                        Column(Modifier.fillMaxSize()) {
                                            AnimatedContent(
                                                route.tab,
                                                modifier = Modifier.weight(1f).fillMaxWidth(),
                                                transitionSpec = {
                                                    val dir =
                                                        if (targetState > initialState) 1 else -1
                                                    if (!app.motion)
                                                        EnterTransition.None togetherWith
                                                            ExitTransition.None
                                                    else
                                                        (slideInHorizontally(tween(275)) {
                                                            dir * it / 7
                                                        } + fadeIn(tween(200))) togetherWith
                                                            (slideOutHorizontally(tween(175)) {
                                                                -dir * it / 7
                                                            } + fadeOut(tween(125)))
                                                },
                                                label = "Switch section",
                                            ) { page ->
                                                holder.SaveableStateProvider(page) {
                                                    when (page) {
                                                        0 -> Home()
                                                        1 -> SearchPage()
                                                        2 -> QueuePage()
                                                        else -> LibraryPage()
                                                    }
                                                }
                                            }
                                            if (!WindowInsets.isImeVisible)
                                                Dock(
                                                    Modifier.align(Alignment.CenterHorizontally)
                                                        .then(
                                                            if (current == null)
                                                                Modifier.navigationBarsPadding()
                                                            else Modifier
                                                        )
                                                )
                                        }
                                }
                            }
                            if (current != null)
                                Spacer(Modifier.height(with(density) { miniHeight.toDp() }))
                        }
                        if (current != null) PlayerSurface(current, panel, miniHeight)
                        if (route.sheet != "") Sheets()
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        incoming(intent)
    }

    private fun incoming(i: Intent) {
        if (i.action == "player") {
            route.full = true
        }
        if (i.action == Intent.ACTION_SEND) {
            val raw = i.getStringExtra(Intent.EXTRA_TEXT).orEmpty()
            route.addFeed()
            route.query = Regex("""https://\S+""").find(raw)?.value ?: raw
        }
    }

    override fun onDestroy() {
        MediaController.releaseFuture(controller)
        super.onDestroy()
    }
}

@Composable
fun Dock(mod: Modifier) {
    val route = nav.current
    val app = wave.current
    val motion = app.motion
    val labels = listOf("Home", "Discover", "Queue", "Library")
    val icons = listOf(I.Home, I.Search, A.QueueMusic, I.LibraryMusic)
    BoxWithConstraints(
        mod.padding(horizontal = 12.dp, vertical = 7.dp)
            .widthIn(max = 460.dp)
            .fillMaxWidth()
            .shadow(4.dp, pill)
            .background(surfaceTile, pill)
            .padding(5.dp)
    ) {
        val cell = maxWidth / 4
        val position by
            animateDpAsState(
                cell * route.tab,
                if (motion) spring(.72f, 570f) else snap(),
                label = "Tab indicator",
            )
        Box(Modifier.offset(x = position).width(cell).matchTabHeight().background(purple, pill))
        Row(Modifier.fillMaxWidth().selectableGroup()) {
            labels.forEachIndexed { i, name ->
                val active = route.tab == i
                val tint by
                    animateColorAsState(
                        if (active) onAccent else ink,
                        if (motion) tween(140) else snap(),
                        label = "Tab tint",
                    )
                val size by
                    animateFloatAsState(
                        if (active && motion) 1.12f else 1f,
                        if (motion) spring(.49f, 550f) else snap(),
                        label = "Tab spring",
                    )
                Column(
                    Modifier.weight(1f)
                        .matchTabHeight()
                        .semantics {
                            selected = active
                            role = Role.Tab
                        }
                        .bounce { route.go(i) },
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    BadgedBox(
                        badge = {
                            if (i == 2 && app.queue.isNotEmpty())
                                Badge {
                                    Text(
                                        if (app.queue.size > 99) "99+"
                                        else app.queue.size.toString()
                                    )
                                }
                        }
                    ) {
                        Icon(icons[i], null, Modifier.size(22.dp).scale(size), tint = tint)
                    }
                    Spacer(Modifier.height(3.dp))
                    Label(name, 12, active, tint, lines = 1)
                }
            }
        }
    }
}

@Composable
private fun Modifier.matchTabHeight() =
    height(56.dp + 12.dp * (LocalDensity.current.fontScale - 1f).coerceIn(0f, 1f))

// The drag lives on a stationary parent. Neither the sliding artwork nor a
// recomposition at the mini-player boundary can change its coordinate frame.
private class PanelMotion(private val app: Wave) {
    var progress by mutableFloatStateOf(0f)
    var animation: Job? = null

    suspend fun settle(open: Boolean) {
        animation?.cancel()
        coroutineScope {
            animation = launch {
                val end = if (open) 1f else 0f
                if (app.motion && progress != end)
                    animate(
                        progress,
                        end,
                        animationSpec =
                            spring(
                                dampingRatio = 1f,
                                stiffness = 510f,
                                visibilityThreshold = .0005f,
                            ),
                    ) { value, _ ->
                        progress = value.coerceIn(0f, 1f)
                    }
                progress = end
            }
        }
    }
}

private fun Modifier.followPlayer(panel: PanelMotion, route: Nav, miniHeight: Int, tick: () -> Unit) =
    if (miniHeight == 0) this
    else
        pointerInput(panel, miniHeight) {
            val scope = CoroutineScope(currentCoroutineContext())
            awaitEachGesture {
                val down =
                    awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                val travel = (size.height - miniHeight).coerceAtLeast(1)
                val top = travel * (1f - panel.progress)
                if (route.sheet.isNotEmpty() || down.position.y < top) return@awaitEachGesture
                val initial = panel.progress
                val tracker = VelocityTracker()
                tracker.addPosition(down.uptimeMillis, down.position)
                var dragging = false
                var cancelled = true
                while (true) {
                    val event = awaitPointerEvent(PointerEventPass.Initial)
                    val change = event.changes.firstOrNull { it.id == down.id } ?: break
                    tracker.addPosition(change.uptimeMillis, change.position)
                    if (!change.pressed) {
                        cancelled = false
                        break
                    }
                    val delta = change.position - down.position
                    if (!dragging) {
                        if (
                            abs(delta.x) > viewConfiguration.touchSlop &&
                                abs(delta.x) > abs(delta.y)
                        )
                            return@awaitEachGesture
                        if (abs(delta.y) <= viewConfiguration.touchSlop) continue
                        if (
                            initial >= 1f &&
                                (delta.y < 0 ||
                                    down.position.y > max(240.dp.toPx(), size.height * .56f))
                        )
                            return@awaitEachGesture
                        if (initial <= 0f && delta.y > 0) return@awaitEachGesture
                        panel.animation?.cancel()
                        dragging = true
                    }
                    change.consume()
                    panel.progress = (initial - delta.y / travel).coerceIn(0f, 1f)
                }
                if (dragging) {
                    val velocity = tracker.calculateVelocity().y
                    val target =
                        when {
                            cancelled -> route.full
                            abs(velocity) > 550.dp.toPx() -> velocity < 0
                            route.full -> panel.progress > .72f
                            else -> panel.progress > .28f
                        }
                    if (route.full != target) { tick(); route.full = target }
                    else scope.launch { panel.settle(target) }
                }
            }
        }

@Composable
private fun PlayerSurface(e: Episode, panel: PanelMotion, miniHeight: Int) {
    val fraction = panel.progress
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val travel = (constraints.maxHeight - miniHeight).coerceAtLeast(0)
        val radius = 32.dp * (1f - fraction)
        Box(
            Modifier.fillMaxSize()
                .offset { IntOffset(0, ((1f - fraction) * travel).roundToInt()) }
                .clip(RoundedCornerShape(topStart = radius, topEnd = radius))
                .background(Color.Black)
        ) {
            if (fraction > 0f) PlayerPage(e, fraction)
            if (fraction < .23f)
                Box(Modifier.graphicsLayer { alpha = 1f - fraction / .23f }) { MiniPlayer(e) }
        }
    }
}

@Composable
fun MiniPlayer(e: Episode) {
    val tick = rememberTick()
    val app = wave.current
    val route = nav.current
    val accent = accentPalette(true)[appearance.current.accent]
    val dim = lerp(Color.Black, accent, .21f)
    val elapsed = app.position
    val duration = app.duration
    val progress = (elapsed.toFloat() / duration.coerceAtLeast(1)).coerceIn(0f, 1f)
    BoxWithConstraints(
        Modifier.fillMaxWidth().background(Color.Black).navigationBarsPadding().height(66.dp)
    ) {
        Row(
            Modifier.fillMaxSize().padding(start = 17.dp, end = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                Modifier.weight(1f).fillMaxHeight().clickable(onClickLabel = "Expand player") {
                    tick()
                    route.full = true
                },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Cover(e.art, Modifier.size(43.dp), 11)
                Column(Modifier.weight(1f)) {
                    Label(e.title, 14, true, Color.White, lines = 1)
                    Label(
                        if (app.sleepTime != 0L)
                            "Sleep · " +
                                (if (app.sleepTime < 0) "End of episode" else clock(app.remaining))
                        else e.show.title,
                        12,
                        false,
                        accent,
                        lines = 1,
                    )
                }
            }
            Spacer(Modifier.width(6.dp))
            Round(I.Replay30, "Back 30 seconds", dim, Color.White, 48, joined(-1), 23) {
                app.seek(app.position - 30000)
            }
            Spacer(Modifier.width(3.dp))
            Box(
                Modifier.size(54.dp, 48.dp).bounce(
                    accent,
                    if (this@BoxWithConstraints.maxWidth >= 345.dp) rnd(9) else joined(1),
                ) {
                    app.toggle(e)
                },
                contentAlignment = Alignment.Center,
            ) {
                if (app.buffering)
                    CircularProgressIndicator(Modifier.size(24.dp), Color.Black, strokeWidth = 2.dp)
                else
                    Icon(
                        if (app.playing) I.Pause else I.PlayArrow,
                        if (app.playing) "Pause" else "Play",
                        Modifier.size(28.dp),
                        Color.Black,
                    )
            }
            if (this@BoxWithConstraints.maxWidth >= 345.dp) {
                Spacer(Modifier.width(3.dp))
                Round(I.Forward30, "Forward 30 seconds", dim, Color.White, 48, joined(1), 23) {
                    app.seek(app.position + 30000)
                }
            }
        }
        Box(
            Modifier.align(Alignment.BottomCenter)
                .padding(horizontal = 17.dp)
                .fillMaxWidth()
                .height(3.dp)
                .background(dim, pill)
        ) {
            Box(Modifier.fillMaxHeight().fillMaxWidth(progress).background(accent, pill))
        }
    }
}
