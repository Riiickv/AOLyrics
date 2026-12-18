package com.riiick.aolyrics.ui

import androidx.compose.ui.unit.toSize
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.geometry.Rect
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.DisposableEffect
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.foundation.ScrollState
import androidx.compose.runtime.produceState
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.animation.core.Animatable
import kotlin.math.abs
import androidx.compose.ui.graphics.lerp
import kotlinx.coroutines.launch
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.heightIn
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.riiick.aolyrics.core.SeenApp
import com.riiick.aolyrics.core.Near
import com.riiick.aolyrics.core.Maker
import com.riiick.aolyrics.core.Apps
import com.riiick.aolyrics.core.Part
import com.riiick.aolyrics.core.Ear
import com.riiick.aolyrics.core.DeckStyle
import com.riiick.aolyrics.core.Deck
import com.riiick.aolyrics.core.Backdrop
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.animation.AnimatedVisibility
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.compose.rememberLauncherForActivityResult
import android.view.HapticFeedbackConstants
import android.provider.Settings
import android.net.Uri
import android.content.Intent
import android.app.Activity
import android.Manifest
import android.os.SystemClock
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.riiick.aolyrics.aod.Aod
import com.riiick.aolyrics.core.Effect
import com.riiick.aolyrics.core.Flow
import com.riiick.aolyrics.core.Found
import com.riiick.aolyrics.core.Line
import com.riiick.aolyrics.core.LineStyle
import com.riiick.aolyrics.core.Look
import com.riiick.aolyrics.core.Lyrics
import com.riiick.aolyrics.core.Mood
import com.riiick.aolyrics.core.Player
import com.riiick.aolyrics.core.Role
import com.riiick.aolyrics.core.Shine
import com.riiick.aolyrics.core.Store
import com.riiick.aolyrics.core.Tint
import com.riiick.aolyrics.core.TintKind
import com.riiick.aolyrics.core.Word
import com.riiick.aolyrics.core.presets
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

@Composable
fun AppTheme(content: @Composable () -> Unit) {
    val mood by Player.mood.collectAsStateWithLifecycle()
    val a by animateColorAsState(Color(mood.a), tween(900), label = "accent")
    val b by animateColorAsState(Color(mood.b), tween(900), label = "second")
    CompositionLocalProvider(LocalColours provides Colours(a, b), LocalPace provides remember { Pace() }, LocalPulse provides remember { mutableFloatStateOf(40f) }, LocalSheets provides remember { Sheets() }, LocalField provides remember { Field() }, content = content)
}

@Composable
fun SongLyrics(look: Look, mood: Mood, modifier: Modifier = Modifier, onSeek: ((Long) -> Unit)? = null, onRole: ((Role) -> Unit)? = null, onTap: () -> Unit = {}, onTwice: (() -> Unit)? = null, tapSeeks: Boolean = true, calm: Boolean = false, grab: Boolean = true, shade: Boolean = false, onHold: (() -> Unit)? = null) {
    val found by Player.found.collectAsStateWithLifecycle()
    val track by Player.track.collectAsStateWithLifecycle()
    val beat by Player.beat.collectAsStateWithLifecycle()
    val synced = found as? Found.Synced
    val none = found == Found.None
    val title = remember(track, none) {
        track?.let { t -> (listOf(t.title, t.artist) + listOfNotNull("No lyrics".takeIf { none })).map { Line(0, 0, Lyrics.split(it)) } } ?: listOf(Line(0, 0, Lyrics.split("Play something")))
    }
    Crossfade(synced?.lines ?: title, modifier, tween(420), label = "song") { lines ->
        LyricsStage(
            lines, if (lines === synced?.lines) look else look.copy(lines = 3), mood, Modifier.fillMaxSize(),
            playing = beat.playing, follow = lines === synced?.lines, position = Player::position, onSeek = onSeek, onRole = onRole, onTap = onTap, onTwice = onTwice, tapSeeks = tapSeeks, calm = calm, grab = grab, shade = shade, onHold = onHold,
        )
    }
}

@Composable
fun NowScreen(setup: Setup?) {
    val look by Store.look.collectAsStateWithLifecycle()
    val mood by Player.mood.collectAsStateWithLifecycle()
    val beat by Player.beat.collectAsStateWithLifecycle()
    val c = LocalColours.current
    val context = LocalContext.current
    val flash = remember { Animatable(0f) }
    var turns by remember { mutableIntStateOf(0) }
    val tap = { turns++; Player.toggle() }
    LaunchedEffect(turns) { if (turns > 0) { flash.snapTo(1f); flash.animateTo(0f, tween(750)) } }
    Box(Modifier.fillMaxSize()) {
    Column(
        Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.statusBars).padding(top = 24.dp, bottom = DOCK),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        val sheets = LocalSheets.current
        val view = androidx.compose.ui.platform.LocalView.current
        val whole = look.backdrop == Backdrop.COVER
        if (!whole) Cover(beat.playing, Modifier.weight(0.82f, fill = false)) { if (look.homeShown) Player.openApp(context) else tap() }
        if (setup != null) {
            Column(Modifier.weight(1f).fillMaxWidth().padding(horizontal = 32.dp), Arrangement.Center, Alignment.CenterHorizontally) {
                Txt(setup.title, Flex.text(28, 700, c.ink), align = TextAlign.Center, lines = 2)
                Spacer(Modifier.height(10.dp))
                Txt(setup.about, Flex.text(16, 450, c.muted), align = TextAlign.Center, lines = 5)
                Spacer(Modifier.height(20.dp))
                Chip(setup.action, true, Modifier.fillMaxWidth(), Flex.text(18, 700, c.ink), 60.dp, setup.go)
                setup.skip?.let { Spacer(Modifier.height(8.dp)); Chip("Not now", false, Modifier.fillMaxWidth(), Flex.text(16, 600, c.ink), 52.dp, it) }
            }
        } else {
            SongLyrics(look, mood, Modifier.weight(1f).fillMaxWidth().padding(horizontal = 26.dp), onSeek = Player::seek, onTap = { if (!look.homeShown) tap() }, tapSeeks = look.homeShown, shade = look.backdrop != Backdrop.NONE, onHold = if (whole) ({ view.performHapticFeedback(android.view.HapticFeedbackConstants.LONG_PRESS); sheets.show { CoverSheet() } }) else null)
        }
        if (look.homeShown) PlayerDeck(look.home, lock = false, Modifier.padding(horizontal = 16.dp).pushes(round = if (look.home.style == DeckStyle.NEURAL) 44.dp else 38.dp).then(if (look.home.style == DeckStyle.NEURAL) Modifier.soft(44.dp, 14.dp, inner = c.accent.copy(alpha = 0.3f)) else Modifier.soft(38.dp)).padding(horizontal = 10.dp, vertical = 12.dp))
    }
    if (flash.value > 0f) Box(Modifier.align(Alignment.Center).graphicsLayer { alpha = (flash.value * 2f).coerceAtMost(1f); val s = 1.15f - 0.15f * flash.value; scaleX = s; scaleY = s }.soft(60.dp).size(112.dp), contentAlignment = Alignment.Center) {
        PlayGlyph(if (beat.playing) 0f else 1f, c.accent, 46.dp)
    }
    }
}

class Setup(val title: String, val about: String, val action: String, val skip: (() -> Unit)? = null, val go: () -> Unit)

private val demo = listOf("This is what lyrics look like", "Play something", "to see it in action")
    .mapIndexed { i, s ->
        val words = s.split(' ')
        val start = i * 3200L
        Line(start, start + 3200, words.mapIndexed { k, w -> Word(w, start + 300 + k * 480L, start + 780 + k * 480L) })
    }.let { three -> List(40) { three[it % 3].run { copy(start = it * 3200L, end = (it + 1) * 3200L, words = words.map { w -> w.copy(start = w.start - start + it * 3200L, end = w.end - start + it * 3200L) }) } } }

private val plain = Look()

@Composable
fun TypeScreen() {
    val look by Store.look.collectAsStateWithLifecycle()
    var preset by rememberSaveable { mutableStateOf(presets.firstOrNull { it.now == look.now }?.name ?: presets[0].name) }
    var whole by rememberSaveable { mutableStateOf(Flow.MELT) }
    if (!look.flow.byWord) whole = look.flow
    val mood by Player.mood.collectAsStateWithLifecycle()
    val found by Player.found.collectAsStateWithLifecycle()
    val beat by Player.beat.collectAsStateWithLifecycle()
    var roleName by rememberSaveable { mutableStateOf(Role.NOW.name) }
    val role = Role.valueOf(roleName)
    val s = look.style(role)
    fun set(change: (LineStyle) -> LineStyle) = Store.set { it.with(role, change(it.style(role))) }
    val c = LocalColours.current
    val began = remember { SystemClock.elapsedRealtime() }

    Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.statusBars).padding(top = 16.dp)) {
        Box(Modifier.fillMaxWidth().padding(horizontal = 16.dp).height(270.dp).pushes(round = 44.dp).soft(44.dp).meltEdges(34.dp, 34.dp).padding(horizontal = 16.dp)) {
            val own = remember { Field() }
            if (look.voice && look.shine != Shine.OFF) {
                FieldClock(own)
                CompositionLocalProvider(LocalField provides own) {
                    Glow(mood, true, Modifier.onGloballyPositioned { own.origin = it.positionInRoot() }, edge = 0f, pool = 0f, level = look.shineLevel)
                }
            }
            CompositionLocalProvider(LocalField provides own) { if (found is Found.Synced && beat.playing) SongLyrics(look, mood, Modifier.fillMaxSize(), onRole = { roleName = it.name })
            else LyricsStage(demo, look, mood, Modifier.fillMaxSize(), position = { (SystemClock.elapsedRealtime() - began) % (39 * 3200L) }, onRole = { roleName = it.name }) }
        }
        CompositionLocalProvider(LocalMelt provides (0.dp to 62.dp)) { Column(
            Modifier.weight(1f).padding(top = 6.dp).meltEdges(22.dp, DOCK).verticalScroll(rememberScrollState()).padding(top = 14.dp, bottom = DOCK + 12.dp),
            Arrangement.spacedBy(8.dp),
        ) {
            Side {
                presets.forEach { p ->
                    val on = look.prev == p.prev && look.now == p.now && look.next == p.next
                    val cut = p.now
                    Chip(p.name, on, style = Flex.text(19, cut.weight.toInt(), c.ink, cut.width.toInt(), cut.round.toInt()), height = 60.dp) { preset = p.name; Store.set { it.copy(prev = p.prev, now = p.now, next = p.next) } }
                }
            }
            Head("Animation")
            Side { Flow.entries.filter { !it.byWord }.forEach { f -> Chip(f.label, look.flow == f) { Store.set { it.copy(flow = f) } } } }
            Column(Modifier.padding(horizontal = 20.dp).padding(top = 6.dp), Arrangement.spacedBy(8.dp)) {
                Tile("Karaoke", look.fill, Modifier.fillMaxWidth(), "Highlights words as they're sung") { Store.set { it.copy(fill = !it.fill) } }
                Fold("Text style", "Size, weight, color") {
                    val base = (presets.firstOrNull { it.name == preset } ?: presets[0]).let { p -> when (role) { Role.PREV -> p.prev; Role.NOW -> p.now; Role.NEXT -> p.next } }
                    Chips(Role.entries, role, { it.label }) { roleName = it.name }
                    Slide("Size", s.size, 12f..72f, steps = 60, reset = base.size) { v -> set { it.copy(size = v) } }
                    Slide("Weight", s.weight, 100f..1000f, steps = 45, reset = base.weight) { v -> set { it.copy(weight = v) } }
                    Slide("Width", s.width, 25f..151f, "%", steps = 63, reset = base.width) { v -> set { it.copy(width = v) } }
                    Slide("Roundness", s.round, 0f..100f, "%", steps = 20, reset = base.round) { v -> set { it.copy(round = v) } }
                    Slide("Slant", -s.slant, 0f..10f, "°", steps = 10, reset = -base.slant) { v -> set { it.copy(slant = -v) } }
                    Slide("Letter spacing", s.spacing * 100, -6f..20f, "%", steps = 26, reset = base.spacing * 100) { v -> set { it.copy(spacing = v / 100) } }
                    Slide("Opacity", s.alpha * 100, 5f..100f, "%", steps = 19, reset = base.alpha * 100) { v -> set { it.copy(alpha = v / 100) } }
                    Cap("Color")
                    Tints(s.tint, mood) { t -> set { it.copy(tint = t) } }
                }
                Fold("Layout", "${if (look.lines == 1) "1 line" else "${look.lines} lines"}, ${if (look.left) "left" else "center"}") {
                    Chips(listOf(1, 3, 5), look.lines, { if (it == 1) "1 line" else "$it lines" }) { n -> Store.set { it.copy(lines = n) } }
                    Chips(listOf(false, true), look.left, { if (it) "Left" else "Center" }) { l -> Store.set { it.copy(left = l) } }
                    Tile("Duets on both sides", look.duet, Modifier.fillMaxWidth(), "Second singer on the right") { Store.set { it.copy(duet = !it.duet) } }
                }
                Fold("Advanced", "Duration, word effects, karaoke") {
                    Slide("Duration", look.flowMs / 1000f, 0.2f..1.6f, " s", steps = 28, decimals = 2, reset = plain.flowMs / 1000f) { v -> Store.set { it.copy(flowMs = (v * 1000).roundToInt()) } }
                    Cap("Word by word")
                    Chips(listOf(null) + Flow.entries.filter { it.byWord }, look.flow.takeIf { it.byWord }, { it?.label ?: "Off" }) { f -> Store.set { it.copy(flow = f ?: if (it.flow.byWord) whole else it.flow) } }
                    Cap("Karaoke")
                    Tile("Animate letters", look.sung, Modifier.fillMaxWidth(), "Letters move the way they're sung") { Store.set { it.copy(sung = !it.sung) } }
                    Tile("Light follows the voice", look.voice, Modifier.fillMaxWidth()) { Store.set { it.copy(voice = !it.voice) } }
                    Tile("Glow on long notes", look.held, Modifier.fillMaxWidth()) { Store.set { it.copy(held = !it.held) } }
                    Tile("Estimate missing timings", look.guess, Modifier.fillMaxWidth(), "For songs without word sync") { Store.set { it.copy(guess = !it.guess) } }
                }
            }
        } }
    }
}

@Composable
private fun Head(text: String) = Txt(text, Flex.text(20, 700, LocalColours.current.ink), Modifier.padding(start = 28.dp, top = 12.dp, bottom = 2.dp).pushes(round = 12.dp, text = true))

@Composable
private fun Tints(tint: Tint, mood: Mood, set: (Tint) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) {
            TintKind.entries.forEach { kind ->
                val on = tint.kind == kind
                val t by animateFloatAsState(if (on) 1f else 0f, spring(0.5f, 380f), label = "tint")
                val (l, r) = tint.copy(kind = kind).ends(mood)
                Box(
                    Modifier.weight(1f + 0.35f * t).press { set(tint.copy(kind = kind)) }.height(64.dp)
                        .clip(RoundedCornerShape(32.dp - (12 * t).dp)).background(Brush.horizontalGradient(listOf(Color(l), Color(r))))
                        .semantics { contentDescription = when (kind) { TintKind.WHITE -> "White"; TintKind.COVER -> "Cover color"; TintKind.BLEND -> "Cover gradient"; TintKind.OWN -> "Custom gradient" } },
                    contentAlignment = Alignment.Center,
                ) { Canvas(Modifier.size(24.dp)) { drawPath(flower(center, size.minDimension / 2 * t.coerceAtLeast(0f), 0.11f, 8, t * 90f), Color.Black, alpha = 0.8f) } }
            }
        }
        AnimatedVisibility(tint.kind == TintKind.OWN) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Hue("Start", tint.from, tint.strength) { set(tint.copy(from = it)) }
                Hue("End", tint.to, tint.strength) { set(tint.copy(to = it)) }
                Slide("Saturation", tint.strength * 100, 0f..100f, "%", steps = 20, reset = Tint(TintKind.OWN).strength * 100) { set(tint.copy(strength = it / 100)) }
            }
        }
    }
}

@Composable
private fun Hue(label: String, hue: Float, strength: Float, set: (Float) -> Unit) {
    val colour = Color.hsv(hue.coerceIn(0f, 360f), strength, 1f)
    CompositionLocalProvider(LocalColours provides Colours(colour, colour)) { Slide(label, hue, 0f..360f, "°", steps = 72, onChange = set) }
}

@Composable
fun SettingsScreen() {
    val look by Store.look.collectAsStateWithLifecycle()
    val seen by Player.seen.collectAsStateWithLifecycle()
    val c = LocalColours.current
    val context = LocalContext.current
    val bar = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    var feel by remember { mutableStateOf(false) }
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        if (ok) Store.set { if (feel) it.copy(haptics = true) else it.copy(sync = true) }
        else if ((context as? Activity)?.shouldShowRequestPermissionRationale(Manifest.permission.RECORD_AUDIO) == false)
            context.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null)))
    }
    val scroll = rememberScrollState()
    var policy by rememberSaveable { mutableStateOf(false) }
    var licenses by rememberSaveable { mutableStateOf(false) }
    if (policy) { PrivacyScreen { policy = false }; return }
    if (licenses) { LicensesScreen { licenses = false }; return }
    Box(Modifier.fillMaxSize()) {
    CompositionLocalProvider(LocalMelt provides (bar + 58.dp to 62.dp)) { Column(
        Modifier.fillMaxSize().meltEdges(bar + 76.dp, DOCK, gone = bar + 40.dp).verticalScroll(scroll).padding(horizontal = 20.dp).padding(top = bar + 96.dp, bottom = DOCK + 12.dp),
        Arrangement.spacedBy(8.dp),
    ) {
        Title("Lock screen")
        val may by produceState(Settings.canDrawOverlays(context), LocalLifecycleOwner.current) { (context as? androidx.activity.ComponentActivity)?.repeatOnLifecycle(Lifecycle.State.RESUMED) { value = Settings.canDrawOverlays(context) } }
        Tile("Show lyrics on lock screen", look.aod && may, Modifier.fillMaxWidth(), if (look.aod && !may) "AOLyrics has to be selected in \"Display over other apps\"" else "") {
            if (look.aod && !may) runCatching { context.startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION)) } else Store.set { it.copy(aod = !it.aod) }
        }
        if (look.aod && !Near.on) Tile("Auto detect media", look.detect, Modifier.fillMaxWidth()) { Store.set { it.copy(detect = !it.detect) } }
        if (Maker.xiaomi && look.aod) Chip("Xiaomi permissions", false, Modifier.fillMaxWidth(), height = 60.dp) { Maker.open(context) }
        Fold("What to show", listOfNotNull("Clock".takeIf { look.clock }, "song info".takeIf { look.song }, "player".takeIf { look.controls }).joinToString(", ").replaceFirstChar { it.uppercase() }.ifEmpty { "Lyrics only" }) {
            Tile("Clock", look.clock, Modifier.fillMaxWidth()) { Store.set { it.copy(clock = !it.clock) } }
            Tile("Song info", look.song, Modifier.fillMaxWidth()) { Store.set { it.copy(song = !it.song) } }
            Tile("Scroll lyrics", look.aodScroll, Modifier.fillMaxWidth(), "Drag the lyrics, tap a line to jump to it") { Store.set { it.copy(aodScroll = !it.aodScroll) } }
            AnimatedVisibility(!look.controls) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Cap("Wake phone with")
                    Chips(listOf(false, true), look.wakeTwice, { if (it) "Double tap" else "Single tap" }) { w -> Store.set { it.copy(wakeTwice = w) } }
                }
            }
        }
        Fold("Layout", "Clock, lyrics, song info") {
            Cap("Height on screen")
            Slide("Clock", look.clockY * 100, 0f..100f, "%", steps = 50, reset = plain.clockY * 100) { v -> Store.set { it.copy(clockY = v / 100) } }
            Slide("Lyrics", look.lyricsY * 100, 0f..100f, "%", steps = 50, reset = plain.lyricsY * 100) { v -> Store.set { it.copy(lyricsY = v / 100) } }
            Slide("Song info", look.songY * 100, 0f..100f, "%", steps = 50, reset = plain.songY * 100) { v -> Store.set { it.copy(songY = v / 100) } }
            Cap("Clock")
            Slide("Size", look.clockSize, 30f..120f, steps = 45, reset = plain.clockSize) { v -> Store.set { it.copy(clockSize = v) } }
            Slide("Weight", look.clockWeight, 100f..1000f, steps = 45, reset = plain.clockWeight) { v -> Store.set { it.copy(clockWeight = v) } }
            Slide("Width", look.clockWidth, 25f..151f, steps = 42, reset = plain.clockWidth) { v -> Store.set { it.copy(clockWidth = v) } }
        }
        Fold("Album cover", look.aodCover.label) {
            Chips(Backdrop.entries, look.aodCover, { it.label }) { b -> Store.set { it.copy(aodCover = b) } }
            AnimatedVisibility(look.aodCover != Backdrop.NONE) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Slide("Opacity", look.aodCoverLevel * 100, 5f..100f, "%", steps = 19, reset = plain.aodCoverLevel * 100) { v -> Store.set { it.copy(aodCoverLevel = v / 100) } }
                    if (!com.riiick.aolyrics.BuildConfig.LRCLIB_ONLY) Tile("Animated cover", look.aodFilm, Modifier.fillMaxWidth(), "Uses more battery") { Store.set { it.copy(aodFilm = !it.aodFilm) } }
                }
            }
        }
        Fold("Brightness", if (look.likeAod) "Same as always-on display" else "${(look.brightness * 100).roundToInt()}%") {
            Chips(listOf(true, false), look.likeAod, { if (it) "Same as AOD" else "Custom" }) { a -> Store.set { it.copy(likeAod = a) } }
            AnimatedVisibility(!look.likeAod) { Slide("Brightness", look.brightness * 100, 0f..100f, "%", steps = 50, reset = plain.brightness * 100) { v -> Store.set { it.copy(brightness = v / 100) } } }
        }
        Fold("Background effect", look.effect.label) {
            Chips(Effect.entries, look.effect, { it.label }) { e -> Store.set { it.copy(effect = e) } }
            AnimatedVisibility(look.effect != Effect.NONE) { Slide("Intensity", look.effectLevel * 100, 10f..150f, "%", steps = 28, reset = plain.effectLevel * 100) { v -> Store.set { it.copy(effectLevel = v / 100) } } }
        }
        Tile("Turn off in pocket", look.pocket, Modifier.fillMaxWidth()) { Store.set { it.copy(pocket = !it.pocket) } }
        Chip("Preview", false, Modifier.fillMaxWidth(), height = 60.dp) { Aod.open(context, preview = true) }

        Title("Player")
        DeckFold("Home player", look.home, lock = false, look.homeShown, { v -> Store.set { it.copy(homeShown = v) } }) { d -> Store.set { it.copy(home = d) } }
        DeckFold("Lock screen player", look.lock, lock = true, look.controls, { v -> Store.set { it.copy(controls = v) } }) { d -> Store.set { it.copy(lock = d) } }

        Title("Glow")
        Chips(Shine.entries, look.shine, { it.label }) { v -> Store.set { it.copy(shine = v) } }
        Tile("Sync to music", look.sync && Ear.allowed(context), Modifier.fillMaxWidth(), "Works with headphones. Needs the microphone permission.") {
            if (look.sync && Ear.allowed(context)) Store.set { it.copy(sync = false) }
            else if (Ear.allowed(context)) Store.set { it.copy(sync = true) }
            else { feel = false; ask.launch(Manifest.permission.RECORD_AUDIO) }
        }
        AnimatedVisibility(look.sync) {
            Chips(Reaction.entries, Reaction.entries.minByOrNull { kotlin.math.abs(it.react - look.react) }, { it?.label.orEmpty() }) { r -> if (r != null) Store.set { it.copy(react = r.react) } }
        }
        Fold("Advanced", "Intensity, response") {
            Slide("Intensity", look.shineLevel * 100, 10f..150f, "%", steps = 28, reset = plain.shineLevel * 100) { v -> Store.set { it.copy(shineLevel = v / 100) } }
            Slide("Response", look.react * 100, 0f..100f, "%", steps = 20, reset = plain.react * 100) { v -> Store.set { it.copy(react = v / 100) } }
        }

        Title("Haptics")
        Tile("Music haptics", look.haptics && Ear.allowed(context), Modifier.fillMaxWidth(), "Feel the beat on the home tab. Media volume has to be on.") {
            if (look.haptics && Ear.allowed(context)) Store.set { it.copy(haptics = false) }
            else if (Ear.allowed(context)) Store.set { it.copy(haptics = true) }
            else { feel = true; ask.launch(Manifest.permission.RECORD_AUDIO) }
        }
        AnimatedVisibility(look.haptics) { Slide("Intensity", look.thump * 100, 10f..100f, "%", steps = 17, reset = plain.thump * 100) { v -> Store.set { it.copy(thump = v / 100) } } }

        Title("Lyrics")
        Cap("Romanize lyrics")
        Chips(com.riiick.aolyrics.core.Roman.entries, look.roman, { it.label }) { r -> Store.set { it.copy(roman = r) } }
        Slide("Sync offset", look.offset / 1000f, -2f..2f, " s", steps = 80, decimals = 2, reset = plain.offset / 1000f) { v -> Store.set { it.copy(offset = (v * 1000).roundToInt()) } }

        Title("Music apps")
        var hidden by remember { mutableStateOf(Apps.hidden(context)) }
        val list by produceState(emptyList<SeenApp>(), seen, hidden, look.apps) { value = Player.players() }
        val mute by Near.mute.collectAsStateWithLifecycle()
        val sheets = LocalSheets.current
        val see = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { hidden = !it; sheets.show { AddApp() } }
        Fold("Apps", list.filter { Player.allowed(it.id) }.joinToString(", ") { it.name }.ifEmpty { "None" }) {
            LaunchedEffect(list) { list.forEach { Near.check(it.id) } }
            list.forEach { app ->
                val on = look.apps[app.id] ?: Player.allowed(app.id)
                val about = when { !Near.on -> ""; app.id == Near.SPOTIFY -> "Needs Device Broadcast Status, in Spotify's settings"; app.id in mute -> "Doesn't share its songs"; else -> "" }
                Tile(app.name, on, Modifier.fillMaxWidth(), about, size = 16) { Player.allow(app.id, !on) }
            }
            Chip("Add app", false, Modifier.fillMaxWidth(), height = 56.dp) { if (hidden) see.launch(Apps.SEE) else sheets.show { AddApp() } }
        }

        Title("About")
        if (com.riiick.aolyrics.BuildConfig.UPDATES) {
            val release by com.riiick.aolyrics.core.Updates.found.collectAsStateWithLifecycle()
            val context = LocalContext.current
            Tile("Check for updates", look.updates, Modifier.fillMaxWidth(), "On GitHub, when the app opens") { Store.set { it.copy(updates = !it.updates) } }
            release?.let { r -> Chip("Download ${r.version}", true, Modifier.fillMaxWidth(), height = 60.dp) { download(context, r) } }
        }
        Chip("Privacy policy", false, Modifier.fillMaxWidth(), height = 60.dp) { policy = true }
        Chip("Licenses", false, Modifier.fillMaxWidth(), height = 60.dp) { licenses = true }
        Txt("AOLyrics ${com.riiick.aolyrics.BuildConfig.VERSION_NAME}${if (com.riiick.aolyrics.BuildConfig.UPDATES) " · GitHub" else ""}", Flex.text(14, 500, c.muted), Modifier.fillMaxWidth().padding(top = 18.dp), align = TextAlign.Center)
    } }
    PageTitle("Settings", scroll, bar)
    Logo(Modifier.align(Alignment.TopEnd).padding(top = bar + 22.dp, end = 16.dp))
    }
}

@Composable
private fun AddApp() {
    val c = LocalColours.current
    val sheets = LocalSheets.current
    val list by produceState<List<SeenApp>?>(null) { value = Player.others() }
    Column(Modifier.padding(horizontal = 20.dp)) {
        Txt("Add app", Flex.text(26, 750, c.ink), Modifier.padding(start = 8.dp, bottom = 10.dp))
        LazyColumn(Modifier.heightIn(max = 520.dp).meltEdges(0.dp, 34.dp), verticalArrangement = Arrangement.spacedBy(6.dp), contentPadding = PaddingValues(bottom = 34.dp)) {
            items(list.orEmpty(), key = { it.id }) { app -> Chip(app.name, false, Modifier.fillMaxWidth(), height = 52.dp) { Player.allow(app.id, true); sheets.hide() } }
        }
    }
}

@Composable
internal fun PageTitle(text: String, scroll: ScrollState, bar: Dp) {
    val field = LocalField.current
    val ink = LocalColours.current.ink
    val density = LocalDensity.current
    val way = with(density) { 84.dp.toPx() }
    LaunchedEffect(scroll) {
        field.headAt = with(density) { Offset(90.dp.toPx(), (bar + 30.dp).toPx()) }
        snapshotFlow { (1f - scroll.value / way).coerceIn(0f, 1f) }.collect { field.head = it }
    }
    val key = remember { Any() }
    DisposableEffect(Unit) { onDispose { field.head = 0f; field.free(key) } }
    Canvas(Modifier.fillMaxWidth().height(bar + 84.dp).semantics { heading(); contentDescription = text }) {
        val t = FastOutSlowInEasing.transform((scroll.value / way).coerceIn(0f, 1f))
        val size = mix(46f, 22f, t)
        val paint = Flex.paint(size, mix(330f, 640f, t), 100f, 100f, 0f)
        paint.shader = null
        paint.color = ink.toArgb()
        paint.letterSpacing = mix(-0.02f, 0f, t)
        paint.textSize = size * density.density * density.fontScale
        val left = 28.dp.toPx()
        val line = (bar + mix(62f, 30f, t).dp).toPx()
        field.block(key, Rect(left - 4.dp.toPx(), line - paint.textSize * 0.82f, left + paint.measureText(text) + 4.dp.toPx(), line + paint.textSize * 0.26f), 14.dp.toPx(), text = true)
        drawIntoCanvas { it.nativeCanvas.drawText(text, left, line, paint) }
    }
}

private enum class Reaction(val label: String, val react: Float) { SUBTLE("Subtle", 0.3f), MEDIUM("Medium", 0.6f), STRONG("Strong", 1f) }

@Composable
private fun DeckFold(title: String, deck: Deck, lock: Boolean, shown: Boolean, show: (Boolean) -> Unit, set: (Deck) -> Unit) {
    val all = Part.entries.filter { if (lock) it != Part.SONG else it != Part.UNLOCK }
    Fold(title, if (shown) "${deck.style.label}, ${all.count { it !in deck.hidden }} of ${all.size} shown" else "Hidden") {
        Tile("Show player", shown, Modifier.fillMaxWidth(), if (lock) "Tap the screen to show it" else "When off, tap the screen to play or pause") { show(!shown) }
        AnimatedVisibility(shown) { Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Chips(DeckStyle.entries, deck.style, { it.label }) { s -> set(deck.copy(style = s)) }
        Cap("Buttons")
        all.chunked(2).forEach { row ->
            Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) {
                row.forEach { p -> val on = p !in deck.hidden; Tile(p.label, on, Modifier.weight(1f), size = 15) { set(deck.copy(hidden = if (on) deck.hidden + p else deck.hidden - p)) } }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
        }
        } }
    }
}

@Composable
internal fun Title(text: String) = Txt(text, Flex.text(20, 700, LocalColours.current.ink), Modifier.padding(start = 8.dp, top = 16.dp, bottom = 2.dp).pushes(round = 12.dp, text = true))

val DOCK = 116.dp

enum class Place(val glyph: Glyph, val label: String) { NOW(Glyph.SONG, "Home"), TYPE(Glyph.TYPE, "Lyrics"), SETTINGS(Glyph.GEAR, "Settings") }

@Composable
fun Dock(at: Place, modifier: Modifier = Modifier, go: (Place) -> Unit) {
    val c = LocalColours.current
    val view = LocalView.current
    var held by remember { mutableFloatStateOf(-1f) }
    val goal = if (held >= 0f) held else at.ordinal.toFloat()
    val x by animateFloatAsState(goal, spring(0.72f, if (held >= 0f) 2_400f else 340f), label = "dock")
    val lag by animateFloatAsState(goal, spring(0.85f, if (held >= 0f) 700f else 160f), label = "lag")
    val grow by animateFloatAsState(if (held >= 0f) 1.05f else 1f, spring(0.6f, 500f), label = "grow")
    val now by rememberUpdatedState(at)
    val pick by rememberUpdatedState(go)
    fun follow(px: Float, width: Float) {
        held = (px / width * 3 - 0.5f).coerceIn(0f, 2f)
        val under = Place.entries[held.roundToInt()]
        if (under != now) { view.performHapticFeedback(HapticFeedbackConstants.SEGMENT_TICK); pick(under) }
    }
    val hold = rememberHold()
    val field = LocalField.current
    val ground = remember { arrayOf(Rect.Zero) }
    LaunchedEffect(field) {
        var last = x
        var time = System.nanoTime()
        snapshotFlow { x }.collect {
            val r = ground[0]
            val cell = r.width / 3
            val dx = (it - last) * cell
            last = it
            val now = System.nanoTime()
            val dt = (now - time) / 1e9f
            time = now
            if (!r.isEmpty) field.sweep(Rect(r.left + it * cell, r.top, r.left + (it + 1) * cell, r.bottom), dx, 0f, dx, 0f, dt, reach = 46f)
        }
    }
    Box(modifier.pushes(round = 38.dp).graphicsLayer { scaleX = grow; scaleY = grow }.soft(38.dp, 12.dp, inner = c.accent.copy(alpha = 0.34f)).padding(6.dp)) {
        Box(
            Modifier.size(228.dp, 60.dp).onGloballyPositioned { ground[0] = Rect(it.positionInRoot(), it.size.toSize()) }.holds(hold, keeps = true)
                .pointerInput(Unit) {
                    detectHorizontalDragGestures(onDragStart = { follow(it.x, size.width.toFloat()) }, onDragEnd = { held = -1f }, onDragCancel = { held = -1f }) { ch, _ -> ch.consume(); follow(ch.position.x, size.width.toFloat()) }
                }
                .pointerInput(Unit) {
                    detectDragGesturesAfterLongPress(onDragStart = { view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS); follow(it.x, size.width.toFloat()) }, onDragEnd = { held = -1f }, onDragCancel = { held = -1f }) { ch, _ -> ch.consume(); follow(ch.position.x, size.width.toFloat()) }
                },
        ) {
            Canvas(Modifier.fillMaxSize()) {
                val cell = size.width / 3
                val from = minOf(x, lag) * cell
                val to = (maxOf(x, lag) + 1) * cell
                drawRoundRect(c.accent, Offset(from, 0f), Size(to - from, size.height), CornerRadius(size.height / 2))
                translate(from, 0f) { heldLight(hold, Size(to - from, size.height), size.height / 2, Color.White, at = Offset((hold.at.x - from).coerceIn(0f, to - from), hold.at.y)) }
            }
            Row(Modifier.fillMaxSize()) {
                Place.entries.forEach { p ->
                    val ink = lerp(c.ink, c.onAccent, (1f - abs(x - p.ordinal)).coerceIn(0f, 1f))
                    Box(Modifier.weight(1f).fillMaxSize().press(0.85f) { go(p) }.semantics { contentDescription = p.label }, contentAlignment = Alignment.Center) { GlyphIcon(p.glyph, ink, 25.dp) }
                }
            }
        }
    }
}
