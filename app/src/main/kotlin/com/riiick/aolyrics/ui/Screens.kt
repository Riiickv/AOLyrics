package com.riiick.aolyrics.ui

import androidx.compose.ui.res.pluralStringResource
import androidx.compose.animation.core.animate
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Velocity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.sp
import com.riiick.aolyrics.core.Panel
import com.riiick.aolyrics.core.Type
import com.riiick.aolyrics.R
import androidx.compose.ui.res.stringResource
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
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.MutableFloatState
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
import com.riiick.aolyrics.core.Skin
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
fun SongLyrics(look: Look, mood: Mood, modifier: Modifier = Modifier, onSeek: ((Long) -> Unit)? = null, onRole: ((Role) -> Unit)? = null, onTap: () -> Unit = {}, onTwice: (() -> Unit)? = null, tapSeeks: Boolean = true, calm: Boolean = false, grab: Boolean = true, shade: Boolean = false, onHold: (() -> Unit)? = null, named: Boolean = false) {
    val found by Player.found.collectAsStateWithLifecycle()
    val track by Player.track.collectAsStateWithLifecycle()
    val beat by Player.beat.collectAsStateWithLifecycle()
    val synced = found as? Found.Synced
    val none = found == Found.None
    val no = stringResource(R.string.no_lyrics)
    val title = remember(track, none, no) {
        track?.let { t -> listOf(sung(t.title, t.duration)) + (listOf(t.artist) + listOfNotNull(no.takeIf { none })).map { Line(0, 0, Lyrics.split(it)) } }
    }
    Crossfade(synced?.lines ?: title.takeUnless { named && found == Found.Loading }, modifier, tween(420), label = "song") { lines ->
        if (lines == null) {
            AlmostLines(look, mood, Modifier.fillMaxSize().pointerInput(onTap, onTwice, onHold) { detectTapGestures(onDoubleTap = onTwice?.let { f -> { f() } }, onLongPress = onHold?.let { f -> { f() } }) { onTap() } })
            return@Crossfade
        }
        LyricsStage(
            lines, if (lines === synced?.lines) look else look.copy(lines = 3), mood, Modifier.fillMaxSize(),
            playing = beat.playing, follow = lines === synced?.lines, position = Player::position, onSeek = onSeek, onRole = onRole, onTap = onTap, onTwice = onTwice, tapSeeks = tapSeeks, calm = calm, grab = grab, shade = shade, onHold = onHold, slow = lines !== synced?.lines,
        )
    }
}

private fun sung(title: String, long: Long): Line {
    val words = Lyrics.split(title)
    if (long <= 0 || words.isEmpty()) return Line(0, 0, words)
    val all = words.sumOf { it.text.length }.coerceAtLeast(1)
    var at = 0
    return Line(0, long, words.map { w -> val from = at; at += w.text.length; w.copy(start = long * from / all, end = long * at / all) })
}

@Composable
fun NowScreen(setup: Setup?) {
    val look by Store.look.collectAsStateWithLifecycle()
    val mood by Player.mood.collectAsStateWithLifecycle()
    val beat by Player.beat.collectAsStateWithLifecycle()
    val c = LocalColours.current
    val context = LocalContext.current
    val alone by Player.alone.collectAsStateWithLifecycle()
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
                Txt(setup.about, Flex.text(16, 450, c.muted), align = TextAlign.Center, lines = 10)
                Spacer(Modifier.height(20.dp))
                Chip(setup.action, true, Modifier.fillMaxWidth(), Flex.text(18, 700, c.ink), 60.dp, onClick = setup.go)
                setup.skip?.let { Spacer(Modifier.height(8.dp)); Chip(stringResource(R.string.not_now), false, Modifier.fillMaxWidth(), Flex.text(16, 600, c.ink), 52.dp, onClick = it) }
            }
        } else {
            SongLyrics(look, mood, Modifier.weight(1f).fillMaxWidth().padding(horizontal = 26.dp), onSeek = Player::seek, onTap = { if (!look.homeShown) tap() }, tapSeeks = look.homeShown, shade = look.backdrop != Backdrop.NONE, onHold = if (whole) ({ view.performHapticFeedback(android.view.HapticFeedbackConstants.LONG_PRESS); sheets.show { CoverSheet() } }) else null, named = look.homeShown && Part.SONG !in look.home.hidden && !alone)
        }
        if (look.homeShown) PlayerDeck(look.home, Modifier.padding(horizontal = 16.dp).pushes(round = if (look.home.style == DeckStyle.NEURAL) 44.dp else 38.dp).then(if (look.home.style == DeckStyle.NEURAL) Modifier.soft(44.dp, 14.dp, inner = c.accent.copy(alpha = 0.3f)) else Modifier.soft(38.dp)).padding(horizontal = 10.dp, vertical = 12.dp))
    }
    if (flash.value > 0f) Box(Modifier.align(Alignment.Center).graphicsLayer { alpha = (flash.value * 2f).coerceAtMost(1f); val s = 1.15f - 0.15f * flash.value; scaleX = s; scaleY = s }.soft(60.dp).size(112.dp), contentAlignment = Alignment.Center) {
        PlayGlyph(if (beat.playing) 0f else 1f, c.accent, 46.dp)
    }
    }
}

class Setup(val title: String, val about: String, val action: String, val skip: (() -> Unit)? = null, val go: () -> Unit)

@Composable
private fun demo(): List<Line> {
    val all = listOf(stringResource(R.string.demo_look), stringResource(R.string.play_something), stringResource(R.string.demo_action))
    return remember(all) { demo(all) }
}

private fun demo(all: List<String>) = all.mapIndexed { i, s ->
        val words = Lyrics.split(s)
        val start = i * 3200L
        val step = minOf(480L, 2800L / words.size)
        Line(start, start + 3200, words.mapIndexed { k, w -> w.copy(start = start + 300 + k * step, end = start + 300 + (k + 1) * step) })
    }.let { three -> List(40) { three[it % 3].run { copy(start = it * 3200L, end = (it + 1) * 3200L, words = words.map { w -> w.copy(start = w.start - start + it * 3200L, end = w.end - start + it * 3200L) }) } } }

internal val plain = Look()

@Composable
fun TypeScreen() {
    val look by Store.look.collectAsStateWithLifecycle()
    val mood by Player.mood.collectAsStateWithLifecycle()
    var lock by rememberSaveable { mutableStateOf(false) }
    var roleName by rememberSaveable { mutableStateOf(Role.NOW.name) }
    var spotName by rememberSaveable { mutableStateOf(Spot.CLOCK.name) }
    var partName by rememberSaveable { mutableStateOf("") }
    val role = Role.valueOf(roleName)
    val spot = Spot.valueOf(spotName)
    val context = LocalContext.current
    Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.statusBars).padding(top = 12.dp)) {
        Chips(listOf(false, true), lock, { stringResource(if (it) R.string.lock_screen else R.string.home) }, Modifier.padding(horizontal = 20.dp)) { lock = it }
        Spacer(Modifier.height(10.dp))
        val scope = rememberCoroutineScope()
        val open = rememberSaveable { mutableFloatStateOf(1f) }
        val fold = remember { Folding(scope, open) }
        val folds = rememberSaveable { HashMap<String, Float>() }
        val pages = rememberSaveableStateHolder()
        val group = Group.of(spot)
        if (lock) {
            val whole = (LocalWindowInfo.current.containerSize.height / LocalDensity.current.density * 0.45f).dp
            Box(Modifier.fillMaxWidth().layout { m, c ->
                val full = whole.roundToPx()
                val p = m.measure(c.copy(minHeight = 0, maxHeight = full))
                val least = 270.dp.toPx().coerceAtMost(full.toFloat())
                fold.span = full - least
                val now = mix(least, full.toFloat(), fold.t)
                layout(p.width, now.roundToInt()) { p.placeWithLayer(0, 0) { scaleX = now / full; scaleY = now / full; transformOrigin = TransformOrigin(0.5f, 0f) } }
            }) { AodEditor(look, mood, spot, fold, Modifier.fillMaxWidth().height(whole)) { s, p ->
                spotName = s.name
                if (Group.of(s) == Group.PLAYER) partName = p?.name ?: when {
                    s == Spot.BAR && partName != Part.TIME.name -> Part.PROGRESS.name
                    s == Spot.KEYS && (partName == Part.PROGRESS.name || partName == Part.TIME.name) -> Part.PLAY.name
                    else -> partName
                }
            } }
        } else HomePreview(look, mood) { roleName = it.name }
        if (lock) {
            Spacer(Modifier.height(10.dp))
            Chips(Group.entries, Group.of(spot), { stringResource(it.label) }, Modifier.padding(horizontal = 14.dp)) { g -> if (group != g) { folds[group.name] = fold.t; fold.go(folds[g.name] ?: 1f); spotName = g.lead(look).name } }
        }
        CompositionLocalProvider(LocalMelt provides (0.dp to 62.dp)) { pages.SaveableStateProvider(if (lock) group.name else "home") { Column(
            Modifier.weight(1f).padding(top = 6.dp).then(if (lock) Modifier.nestedScroll(fold) else Modifier).meltEdges(22.dp, DOCK).verticalScroll(rememberScrollState()).padding(top = 14.dp, bottom = DOCK + 12.dp),
            Arrangement.spacedBy(8.dp),
        ) {
            if (!lock) TypeEditor(look.type, mood, role, { roleName = it.name }, { change -> Store.set { it.wear(change(it.type)) } }) {
                DeckFold(stringResource(R.string.player), look.home) { d -> Store.set { it.copy(home = d) } }
                Fold(stringResource(R.string.glow), stringResource(look.shine.label)) {
                    Chips(Shine.entries, look.shine, { stringResource(it.label) }) { v -> Store.set { it.copy(shine = v) } }
                    Slide(stringResource(R.string.intensity), look.shineLevel * 100, 10f..150f, "%", steps = 28, reset = plain.shineLevel * 100) { v -> Store.set { it.copy(shineLevel = v / 100) } }
                    Slide(stringResource(R.string.response), look.react * 100, 0f..100f, "%", steps = 20, reset = plain.react * 100) { v -> Store.set { it.copy(react = v / 100) } }
                }
            } else when (Group.of(spot)) {
                Group.LYRICS -> TypeEditor(look.locked, mood, role, { roleName = it.name }, { change -> Store.set { it.copy(lockType = change(it.locked)) } }) {
                    Tile(stringResource(R.string.scroll), look.aodScroll, Modifier.fillMaxWidth()) { Store.set { it.copy(aodScroll = !it.aodScroll) } }
                }
                Group.CLOCK -> Column(Modifier.padding(horizontal = 20.dp), Arrangement.spacedBy(8.dp)) {
                    Tile(stringResource(R.string.show), look.clock, Modifier.fillMaxWidth()) { Store.set { it.copy(clock = !it.clock) } }
                    if (look.clock) StyleEditor(look.clockAt.style, plain.clockAt.style, mood, 20f..160f) { s -> Store.set { it.copy(clockAt = it.clockAt.copy(style = s)) } }
                }
                Group.SONG -> Column(Modifier.padding(horizontal = 20.dp), Arrangement.spacedBy(8.dp)) {
                    Tile(stringResource(R.string.show), look.song, Modifier.fillMaxWidth()) { Store.set { it.copy(song = !it.song) } }
                    if (look.song) StyleEditor(look.songAt.style, plain.songAt.style, mood, 10f..48f) { s -> Store.set { it.copy(songAt = it.songAt.copy(style = s)) } }
                }
                Group.BACK -> Column(Modifier.padding(horizontal = 20.dp), Arrangement.spacedBy(8.dp)) {
                    Fold(stringResource(R.string.cover), stringResource(look.aodCover.label)) {
                        Chips(Backdrop.entries, look.aodCover, { stringResource(it.label) }) { b -> Store.set { it.copy(aodCover = b) } }
                        AnimatedVisibility(look.aodCover != Backdrop.NONE) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Slide(stringResource(R.string.opacity), look.aodCoverLevel * 100, 5f..100f, "%", steps = 19, reset = plain.aodCoverLevel * 100) { v -> Store.set { it.copy(aodCoverLevel = v / 100) } }
                                if (!com.riiick.aolyrics.BuildConfig.LRCLIB_ONLY) Tile(stringResource(R.string.film), look.aodFilm, Modifier.fillMaxWidth(), stringResource(R.string.film_about)) { Store.set { it.copy(aodFilm = !it.aodFilm) } }
                            }
                        }
                    }
                    Fold(stringResource(R.string.brightness), if (look.likeAod) stringResource(R.string.bright_same) else "${(look.brightness * 100).roundToInt()}%") {
                        Chips(listOf(true, false), look.likeAod, { stringResource(if (it) R.string.bright_aod else R.string.custom) }) { a -> Store.set { it.copy(likeAod = a) } }
                        AnimatedVisibility(!look.likeAod) { Slide(stringResource(R.string.brightness), look.brightness * 100, 0f..100f, "%", steps = 50, reset = plain.brightness * 100) { v -> Store.set { it.copy(brightness = v / 100) } } }
                    }
                    Fold(stringResource(R.string.effect), stringResource(look.effect.label)) {
                        Chips(Effect.entries, look.effect, { stringResource(it.label) }) { e -> Store.set { it.copy(effect = e) } }
                        AnimatedVisibility(look.effect != Effect.NONE) { Slide(stringResource(R.string.intensity), look.effectLevel * 100, 10f..150f, "%", steps = 28, reset = plain.effectLevel * 100) { v -> Store.set { it.copy(effectLevel = v / 100) } } }
                    }
                    Chip(stringResource(R.string.preview), false, Modifier.fillMaxWidth(), height = 60.dp) { Aod.open(context, preview = true) }
                }
                Group.PLAYER -> Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Chips(Panel.entries, look.panel, { stringResource(it.label) }, Modifier.padding(horizontal = 20.dp)) { p -> Store.set { it.copy(panel = p) }; spotName = (if (p == Panel.ALWAYS) Spot.KEYS else Spot.PANEL).name }
                    if (look.panel != Panel.OFF) SkinEditor(look, mood, Part.entries.firstOrNull { it.name == partName }) { p ->
                        partName = p?.name.orEmpty()
                        if (look.panel == Panel.ALWAYS) spotName = (if (p == Part.PROGRESS || p == Part.TIME) Spot.BAR else Spot.KEYS).name
                    }
                }
            }
        } } }
    }
}

private val guides = listOf(0.25f, 0.5f, 0.75f)

private class Folding(private val scope: CoroutineScope, at: MutableFloatState) : NestedScrollConnection {
    var t by at
        private set
    var span = 1f
    private var run: Job? = null

    fun go(to: Float) { run?.cancel(); run = scope.launch { animate(t, to, animationSpec = spring(0.85f, 420f)) { v, _ -> t = v.coerceIn(0f, 1f) } } }

    fun open() { if (t < 1f) go(1f) }

    private fun pull(y: Float): Offset {
        if (span < 1f) return Offset.Zero
        run?.cancel()
        val was = t
        t = (t + y / span).coerceIn(0f, 1f)
        return Offset(0f, (t - was) * span)
    }

    override fun onPreScroll(available: Offset, source: NestedScrollSource) = if (available.y < 0f && t > 0f) pull(available.y) else Offset.Zero

    override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource) = if (available.y > 0f && t < 1f) pull(available.y) else Offset.Zero

    override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
        if (t > 0f && t < 1f) go(if (t > 0.5f) 1f else 0f)
        return Velocity.Zero
    }
}

private enum class Group(val label: Int) {
    CLOCK(R.string.clock), LYRICS(R.string.lyrics), SONG(R.string.song_info), PLAYER(R.string.player), BACK(R.string.background);

    fun lead(look: Look) = when (this) { CLOCK -> Spot.CLOCK; LYRICS -> Spot.LYRICS; SONG -> Spot.SONG; BACK -> Spot.BACK; PLAYER -> if (look.panel == Panel.ALWAYS) Spot.KEYS else Spot.PANEL }

    companion object { fun of(s: Spot) = when (s) { Spot.CLOCK -> CLOCK; Spot.LYRICS -> LYRICS; Spot.SONG -> SONG; Spot.BACK -> BACK; else -> PLAYER } }
}

@Composable
private fun HomePreview(look: Look, mood: Mood, onRole: (Role) -> Unit) {
    val found by Player.found.collectAsStateWithLifecycle()
    val beat by Player.beat.collectAsStateWithLifecycle()
    val began = remember { SystemClock.elapsedRealtime() }
    Box(Modifier.fillMaxWidth().padding(horizontal = 16.dp).height(270.dp).pushes(round = 44.dp).soft(44.dp).meltEdges(34.dp, 34.dp).padding(horizontal = 16.dp)) {
        val own = remember { Field() }
        if (look.fill && look.shine != Shine.OFF) {
            FieldClock(own)
            CompositionLocalProvider(LocalField provides own) {
                Glow(mood, true, Modifier.onGloballyPositioned { own.origin = it.positionInRoot() }, edge = 0f, pool = 0f, level = look.shineLevel)
            }
        }
        CompositionLocalProvider(LocalField provides own) { if (found is Found.Synced && beat.playing) SongLyrics(look, mood, Modifier.fillMaxSize(), onRole = onRole)
        else LyricsStage(demo(), look, mood, Modifier.fillMaxSize(), position = { (SystemClock.elapsedRealtime() - began) % (39 * 3200L) }, onRole = onRole) }
    }
}

@Composable
private fun ColumnScope.TypeEditor(type: Type, mood: Mood, role: Role, pick: (Role) -> Unit, change: ((Type) -> Type) -> Unit, more: @Composable () -> Unit) {
    var preset by rememberSaveable { mutableStateOf(presets.firstOrNull { it.now == type.now }?.name ?: presets[0].name) }
    var whole by rememberSaveable { mutableStateOf(Flow.MELT) }
    if (!type.flow.byWord) whole = type.flow
    val c = LocalColours.current
    Side {
        presets.forEach { p ->
            val on = type.prev == p.prev && type.now == p.now && type.next == p.next
            val cut = p.now
            Chip(stringResource(p.name), on, style = Flex.text(19, cut.weight.toInt(), c.ink, cut.width.toInt(), cut.round.toInt()), height = 60.dp) { preset = p.name; change { it.copy(prev = p.prev, now = p.now, next = p.next) } }
        }
    }
    Head(stringResource(R.string.animation))
    Side { Flow.entries.filter { !it.byWord }.forEach { f -> Chip(stringResource(f.label), type.flow == f) { change { it.copy(flow = f) } } } }
    Column(Modifier.padding(horizontal = 20.dp).padding(top = 6.dp), Arrangement.spacedBy(8.dp)) {
        Tile(stringResource(R.string.karaoke), type.fill, Modifier.fillMaxWidth()) { change { it.copy(fill = !it.fill) } }
        Fold(stringResource(R.string.text_style), stringResource(R.string.text_style_about)) {
            val base = (presets.firstOrNull { it.name == preset } ?: presets[0]).let { p -> when (role) { Role.PREV -> p.prev; Role.NOW -> p.now; Role.NEXT -> p.next } }
            Chips(Role.entries, role, { stringResource(it.label) }, pick = pick)
            StyleEditor(type.style(role), base, mood, 12f..72f) { s -> change { it.with(role, s) } }
        }
        Fold(stringResource(R.string.layout), "${pluralStringResource(R.plurals.lines, type.lines, type.lines)}, ${stringResource(if (type.left) R.string.left_in else R.string.center_in)}") {
            Chips(listOf(1, 3, 5), type.lines, { pluralStringResource(R.plurals.lines, it, it) }) { n -> change { it.copy(lines = n) } }
            Chips(listOf(false, true), type.left, { stringResource(if (it) R.string.left else R.string.center) }) { l -> change { it.copy(left = l) } }
        }
        Fold(stringResource(R.string.advanced)) {
            Slide(stringResource(R.string.duration), type.flowMs / 1000f, 0.2f..1.6f, " s", steps = 28, decimals = 2, reset = plain.flowMs / 1000f) { v -> change { it.copy(flowMs = (v * 1000).roundToInt()) } }
            Cap(stringResource(R.string.transition))
            Chips(listOf(null) + Flow.entries.filter { it.byWord }, type.flow.takeIf { it.byWord }, { stringResource(it?.label ?: R.string.off) }) { f -> change { it.copy(flow = f ?: if (it.flow.byWord) whole else it.flow) } }
        }
        val look by Store.look.collectAsStateWithLifecycle()
        Cap(stringResource(R.string.romanize))
        Chips(com.riiick.aolyrics.core.Roman.entries, look.roman, { stringResource(it.label) }) { r -> Store.set { it.copy(roman = r) } }
        Slide(stringResource(R.string.offset), look.offset / 1000f, -2f..2f, " s", steps = 80, decimals = 2, reset = plain.offset / 1000f) { v -> Store.set { it.copy(offset = (v * 1000).roundToInt()) } }
        more()
    }
}

@Composable
internal fun StyleEditor(s: LineStyle, base: LineStyle, mood: Mood, sizes: ClosedFloatingPointRange<Float>, set: (LineStyle) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Slide(stringResource(R.string.size), s.size, sizes, steps = (sizes.endInclusive - sizes.start).roundToInt(), reset = base.size) { v -> set(s.copy(size = v)) }
        Slide(stringResource(R.string.weight), s.weight, 100f..1000f, steps = 45, reset = base.weight) { v -> set(s.copy(weight = v)) }
        Slide(stringResource(R.string.width), s.width, 25f..151f, "%", steps = 63, reset = base.width) { v -> set(s.copy(width = v)) }
        Slide(stringResource(R.string.roundness), s.round, 0f..100f, "%", steps = 20, reset = base.round) { v -> set(s.copy(round = v)) }
        Slide(stringResource(R.string.slant), -s.slant, 0f..10f, "°", steps = 10, reset = -base.slant) { v -> set(s.copy(slant = -v)) }
        Slide(stringResource(R.string.letter_spacing), s.spacing * 100, -6f..20f, "%", steps = 26, reset = base.spacing * 100) { v -> set(s.copy(spacing = v / 100)) }
        Slide(stringResource(R.string.opacity), s.alpha * 100, 5f..100f, "%", steps = 19, reset = base.alpha * 100) { v -> set(s.copy(alpha = v / 100)) }
        Cap(stringResource(R.string.color))
        Tints(s.tint, mood) { t -> set(s.copy(tint = t)) }
    }
}

@Composable
private fun AodEditor(look: Look, mood: Mood, on: Spot, fold: Folding, modifier: Modifier, pick: (Spot, Part?) -> Unit) {
    val found by Player.found.collectAsStateWithLifecycle()
    val beat by Player.beat.collectAsStateWithLifecycle()
    val track by Player.track.collectAsStateWithLifecycle()
    val (time, _) = rememberTime()
    val began = remember { SystemClock.elapsedRealtime() }
    val c = LocalColours.current
    val view = LocalView.current
    val real = LocalDensity.current
    val window = LocalWindowInfo.current.containerSize
    val notch = with(real) { WindowInsets.displayCutout.asPaddingValues().calculateTopPadding() }
    val own = remember { Field() }
    val rects = remember { mutableStateMapOf<Spot, Rect>() }
    val parts = remember { mutableStateMapOf<Part, Rect>() }
    val frame = remember { arrayOfNulls<LayoutCoordinates>(2) }
    val touch = remember { arrayOf(Offset.Zero) }
    var guide by remember { mutableStateOf(-1 to -1) }
    val now by rememberUpdatedState(look)
    val here by rememberUpdatedState(on)
    val chosen by rememberUpdatedState(pick)
    var held by remember { mutableStateOf(false) }
    val lift by animateFloatAsState(if (held) 1f else 0f, spring(0.7f, 500f), label = "lift")
    fun shown(s: Spot) = when (s) {
        Spot.CLOCK -> now.clock
        Spot.SONG -> now.song
        Spot.LYRICS -> true
        Spot.BACK -> false
        Spot.PANEL -> now.panel == Panel.TAP && here == Spot.PANEL
        Spot.BAR -> now.panel == Panel.ALWAYS && (Part.PROGRESS !in now.lock.hidden || Part.TIME !in now.lock.hidden)
        Spot.KEYS -> now.panel == Panel.ALWAYS
    }
    val near = with(real) { 10.dp.toPx() }
    val open by rememberUpdatedState(::shown)
    fun under(p: Offset): Spot? = rects.filter { (s, r) -> open(s) && r.inflate(near).contains(p) }.minByOrNull { it.value.width * it.value.height }?.key
    BoxWithConstraints(modifier, contentAlignment = Alignment.Center) {
        val scale = minOf(constraints.maxHeight / window.height.toFloat(), constraints.maxWidth * 0.9f / window.width)
        val small = Density(real.density * scale, real.fontScale)
        val round = RoundedCornerShape(30.dp)
        Box(
            Modifier.size(with(real) { (window.width * scale).toDp() }, with(real) { (window.height * scale).toDp() }).pushes(round = 30.dp)
                .border(1.5.dp, Color.White.copy(alpha = 0.16f), round).clip(round).background(Color.Black),
        ) {
            FieldClock(own)
            CompositionLocalProvider(LocalDensity provides small, LocalField provides own, LocalBoxed provides false) {
                val dark = if (look.likeAod) 1f else mix(0.3f, 1f, (look.brightness / 0.25f).coerceAtMost(1f))
                if (look.aodCover != Backdrop.NONE) Box(Modifier.fillMaxSize().graphicsLayer { alpha = look.aodCoverLevel * dark }) { BackdropLayer(true, beat.playing, look.aodCover, false) }
                if (look.effect != Effect.NONE) Glow(
                    mood, true, Modifier.onGloballyPositioned { own.origin = it.positionInRoot() }.graphicsLayer { alpha = dark }, level = look.effectLevel, react = if (look.sync) look.react else 0f,
                    edge = if (look.effect == Effect.EDGE) 1f else 0f, pool = if (look.effect == Effect.POOL) 1f else 0f, aura = if (look.effect == Effect.AURA) 1f else 0f, dots = 0.8f,
                )
                AodStage(
                    look, track?.let { "${it.title}  ·  ${it.artist}" } ?: stringResource(R.string.song_info), time, mood, shown(Spot.PANEL), {},
                    Modifier.fillMaxSize().padding(top = notch).padding(horizontal = 28.dp).onGloballyPositioned { frame[1] = it }.graphicsLayer { alpha = dark },
                    seen = { s, at -> frame[0]?.takeIf { it.isAttached && at.isAttached }?.let { box ->
                        val r = box.localBoundingBoxOf(at, false)
                        val type = now.locked
                        val tall = with(small) { (type.now.size * 1.35f * (if (type.now.size > 26f) 2 else 1) + (type.lines / 2) * (type.prev.size + type.next.size) * 1.7f).sp.toPx() }
                        rects[s] = if (s == Spot.LYRICS) Rect(r.left, r.center.y - tall / 2, r.right, r.center.y + tall / 2) else r
                    } },
                    part = { p, at -> frame[0]?.takeIf { it.isAttached && at.isAttached }?.let { box -> parts[p] = box.localBoundingBoxOf(at, false) } },
                ) { m ->
                    val type = remember(look) { look.lockLook }
                    if (found is Found.Synced && beat.playing) SongLyrics(type, mood, m, grab = false, calm = true, shade = look.aodCover != Backdrop.NONE)
                    else LyricsStage(demo(), type, mood, m, position = { (SystemClock.elapsedRealtime() - began) % (39 * 3200L) }, grab = false, calm = true, shade = look.aodCover != Backdrop.NONE)
                }
            }
            val named = stringResource(R.string.preview)
            Canvas(
                Modifier.fillMaxSize().onGloballyPositioned { frame[0] = it }.semantics { contentDescription = named }
                    .pointerInput(Unit) { detectTapGestures(onPress = { touch[0] = it }) { p -> view.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK); if (fold.t < 0.98f) fold.open() else {
                        val s = under(p) ?: Spot.BACK
                        chosen(s, if (Group.of(s) != Group.PLAYER) null else parts.filter { (it, r) -> it !in now.lock.hidden && r.inflate(near / 2).contains(p) }.minByOrNull { it.value.width * it.value.height }?.key)
                    } } }
                    .pointerInput(Unit) {
                        var spot: Spot? = null
                        var at = Offset.Zero
                        var above = 0f
                        var room = Rect.Zero
                        detectDragGestures(
                            onDragStart = { _ ->
                                if (fold.t < 0.98f) { fold.open(); return@detectDragGestures }
                                spot = under(touch[0])
                                val r = spot?.let { rects[it] }
                                val inner = frame[1]
                                val outer = frame[0]
                                if (r != null && inner != null && outer != null) {
                                    val row = if (spot != Spot.KEYS) null else parts.filter { (p, _) -> p in Skin.buttons && p !in now.lock.hidden && now.skin.key(p).main }.values.firstOrNull()?.center?.y
                                    at = Offset(r.center.x, row ?: r.center.y)
                                    above = at.y - r.top
                                    room = outer.localBoundingBoxOf(inner, false)
                                    guide = -1 to -1
                                    held = true
                                    view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                                    chosen(spot!!, null)
                                }
                            },
                            onDragEnd = { held = false; spot = null }, onDragCancel = { held = false; spot = null },
                        ) { ch, by ->
                            val s = spot ?: return@detectDragGestures
                            ch.consume()
                            at += by
                            val r = rects[s] ?: Rect(at, 0f)
                            val half = r.width / 2 / room.width
                            val top = above / room.height
                            fun snap(v: Float, all: Int, from: Float, long: Float, low: Float, high: Float): Pair<Int, Float> {
                                fun fit(v: Float) = if (low >= high) (low + high) / 2 else v.coerceIn(low, high)
                                val g = guides.indexOfFirst { abs(v - it * all) < 7.dp.toPx() && ((it * all - from) / long).let { to -> abs(fit(to) - to) < 0.002f } }
                                return g to fit(((if (g < 0) v else guides[g] * all) - from) / long)
                            }
                            val free = s == Spot.CLOCK || s == Spot.SONG
                            val (gx, x) = snap(at.x, size.width, room.left, room.width, half, 1f - half)
                            val (gy, y) = snap(at.y, size.height, room.top, room.height, top, 1f - (r.height / room.height - top))
                            val next = (if (free) gx else -1) to gy
                            if (next.first >= 0 && next.first != guide.first || next.second >= 0 && next.second != guide.second) view.performHapticFeedback(HapticFeedbackConstants.SEGMENT_TICK)
                            guide = next
                            Store.set {
                                when (s) {
                                    Spot.CLOCK -> it.copy(clockAt = it.clockAt.copy(x = x, y = y))
                                    Spot.SONG -> it.copy(songAt = it.songAt.copy(x = x, y = y))
                                    Spot.LYRICS -> it.copy(lyricsY = y)
                                    Spot.PANEL -> it.copy(panelY = y)
                                    Spot.BAR -> it.copy(barAt = it.barAt.copy(y = y))
                                    Spot.KEYS -> it.copy(keysY = y)
                                    Spot.BACK -> it
                                }
                            }
                        }
                    },
            ) {
                Spot.entries.forEach { s ->
                    val r = rects[s]?.takeIf { shown(s) } ?: return@forEach
                    val here = s == on
                    val box = r.inflate((if (here) 5f + 2f * lift else 3f) * density).intersect(Rect(Offset.Zero, size).deflate(4.dp.toPx()))
                    if (box.width <= 0f || box.height <= 0f) return@forEach
                    drawRoundRect(if (here) c.accent else Color.White, box.topLeft, box.size, CornerRadius(12.dp.toPx()), Stroke((if (here) 2f else 1f).dp.toPx()), alpha = if (here) 0.8f + 0.2f * lift else 0.14f)
                }
                if (lift > 0.01f) guides.forEachIndexed { i, g ->
                    val free = on == Spot.CLOCK || on == Spot.SONG
                    val up = guide.first == i
                    val flat = guide.second == i
                    val near = lift.coerceAtMost(1f)
                    if (free) drawLine(if (up) c.accent else Color.White, Offset(size.width * g, 0f), Offset(size.width * g, size.height), 1.dp.toPx(), alpha = (if (up) 0.8f else 0.1f) * near)
                    drawLine(if (flat) c.accent else Color.White, Offset(0f, size.height * g), Offset(size.width, size.height * g), 1.dp.toPx(), alpha = (if (flat) 0.8f else 0.1f) * near)
                }
            }
        }
    }
}

@Composable
internal fun Head(text: String) = Txt(text, Flex.text(20, 700, LocalColours.current.ink), Modifier.padding(start = 28.dp, top = 12.dp, bottom = 2.dp).pushes(round = 12.dp, text = true))

@Composable
internal fun Tints(tint: Tint, mood: Mood, set: (Tint) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) {
            TintKind.entries.forEach { kind ->
                val on = tint.kind == kind
                val t by animateFloatAsState(if (on) 1f else 0f, spring(0.5f, 380f), label = "tint")
                val (l, r) = tint.copy(kind = kind).ends(mood)
                val named = stringResource(when (kind) { TintKind.WHITE -> R.string.tint_white; TintKind.COVER -> R.string.tint_cover; TintKind.BLEND -> R.string.tint_blend; TintKind.OWN -> R.string.tint_own })
                Box(
                    Modifier.weight(1f + 0.35f * t).press { set(tint.copy(kind = kind)) }.height(64.dp)
                        .clip(RoundedCornerShape(32.dp - (12 * t).dp)).background(Brush.horizontalGradient(listOf(Color(l), Color(r))))
                        .semantics { contentDescription = named },
                    contentAlignment = Alignment.Center,
                ) { Canvas(Modifier.size(24.dp)) { drawPath(flower(center, size.minDimension / 2 * t.coerceAtLeast(0f), 0.11f, 8, t * 90f), Color.Black, alpha = 0.8f) } }
            }
        }
        AnimatedVisibility(tint.kind == TintKind.OWN) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Hue(stringResource(R.string.start), tint.from, tint.strength) { set(tint.copy(from = it)) }
                Hue(stringResource(R.string.end), tint.to, tint.strength) { set(tint.copy(to = it)) }
                Slide(stringResource(R.string.saturation), tint.strength * 100, 0f..100f, "%", steps = 20, reset = Tint(TintKind.OWN).strength * 100) { set(tint.copy(strength = it / 100)) }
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
        Title(stringResource(R.string.lock_screen))
        val may by produceState(Settings.canDrawOverlays(context), LocalLifecycleOwner.current) { (context as? androidx.activity.ComponentActivity)?.repeatOnLifecycle(Lifecycle.State.RESUMED) { value = Settings.canDrawOverlays(context) } }
        Tile(stringResource(R.string.show_lock), look.aod && may, Modifier.fillMaxWidth(), if (look.aod && !may) stringResource(R.string.show_lock_about) else "") {
            if (look.aod && !may) runCatching { context.startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION)) } else Store.set { it.copy(aod = !it.aod) }
        }
        if (look.aod && !Near.on) Tile(stringResource(R.string.detect), look.detect, Modifier.fillMaxWidth()) { Store.set { it.copy(detect = !it.detect) } }
        if (Maker.xiaomi && look.aod) Chip(stringResource(R.string.xiaomi), false, Modifier.fillMaxWidth(), height = 60.dp) { Maker.open(context) }
        Cap(stringResource(R.string.wake))
        Chips(listOf(false, true), look.wakeTwice, { stringResource(if (it) R.string.double_tap else R.string.single_tap) }) { w -> Store.set { it.copy(wakeTwice = w) } }
        Tile(stringResource(R.string.pocket), look.pocket, Modifier.fillMaxWidth()) { Store.set { it.copy(pocket = !it.pocket) } }

        Title(stringResource(R.string.music))
        Tile(stringResource(R.string.sync), look.sync && Ear.allowed(context), Modifier.fillMaxWidth()) {
            if (look.sync && Ear.allowed(context)) Store.set { it.copy(sync = false) }
            else if (Ear.allowed(context)) Store.set { it.copy(sync = true) }
            else { feel = false; ask.launch(Manifest.permission.RECORD_AUDIO) }
        }
        if (com.riiick.aolyrics.BuildConfig.SONGBPM.isNotEmpty()) AnimatedVisibility(look.sync) {
            Tile(stringResource(R.string.tempo), look.tempo, Modifier.fillMaxWidth(), stringResource(R.string.tempo_about)) { Store.set { it.copy(tempo = !it.tempo) } }
        }
        AnimatedVisibility(look.sync) {
            Chips(Reaction.entries, Reaction.entries.minByOrNull { kotlin.math.abs(it.react - look.react) }, { if (it != null) stringResource(it.label) else "" }) { r -> if (r != null) Store.set { it.copy(react = r.react) } }
        }
        Tile(stringResource(R.string.music_haptics), look.haptics && Ear.allowed(context), Modifier.fillMaxWidth()) {
            if (look.haptics && Ear.allowed(context)) Store.set { it.copy(haptics = false) }
            else if (Ear.allowed(context)) Store.set { it.copy(haptics = true) }
            else { feel = true; ask.launch(Manifest.permission.RECORD_AUDIO) }
        }
        AnimatedVisibility(look.haptics) { Slide(stringResource(R.string.intensity), look.thump * 100, 10f..100f, "%", steps = 17, reset = plain.thump * 100) { v -> Store.set { it.copy(thump = v / 100) } } }

        var hidden by remember { mutableStateOf(Apps.hidden(context)) }
        val list by produceState(emptyList<SeenApp>(), seen, hidden, look.apps) { value = Player.players() }
        val mute by Near.mute.collectAsStateWithLifecycle()
        val sheets = LocalSheets.current
        val see = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { hidden = !it; sheets.show { AddApp() } }
        Fold(stringResource(R.string.music_apps), list.filter { Player.allowed(it.id) }.joinToString(", ") { it.name }.ifEmpty { stringResource(R.string.apps_none) }) {
            LaunchedEffect(list) { list.forEach { Near.check(it.id) } }
            list.forEach { app ->
                val on = look.apps[app.id] ?: Player.allowed(app.id)
                val about = when { !Near.on -> ""; app.id == Near.SPOTIFY -> stringResource(R.string.broadcast); app.id in mute -> stringResource(R.string.mute); else -> "" }
                Tile(app.name, on, Modifier.fillMaxWidth(), about, size = 16) { Player.allow(app.id, !on) }
            }
            Chip(stringResource(R.string.add_app), false, Modifier.fillMaxWidth(), height = 56.dp) { if (hidden) see.launch(Apps.SEE) else sheets.show { AddApp() } }
        }

        Title(stringResource(R.string.about))
        if (com.riiick.aolyrics.BuildConfig.UPDATES) {
            val release by com.riiick.aolyrics.core.Updates.found.collectAsStateWithLifecycle()
            val context = LocalContext.current
            release?.let { r -> Chip(stringResource(R.string.download_version, r.version), true, Modifier.fillMaxWidth(), height = 60.dp) { download(context, r) } }
        }
        Tongue()
        Chip(stringResource(R.string.privacy), false, Modifier.fillMaxWidth(), height = 60.dp) { policy = true }
        Chip(stringResource(R.string.licenses), false, Modifier.fillMaxWidth(), height = 60.dp) { licenses = true }
        Txt("AOLyrics ${com.riiick.aolyrics.BuildConfig.VERSION_NAME}${if (com.riiick.aolyrics.BuildConfig.UPDATES) " GitHub" else ""}", Flex.text(14, 500, c.muted), Modifier.fillMaxWidth().padding(top = 18.dp), align = TextAlign.Center)
    } }
    PageTitle(stringResource(R.string.settings), scroll, bar)
    Logo(Modifier.align(Alignment.TopEnd).padding(top = bar + 22.dp, end = 16.dp))
    }
}

@Composable
private fun AddApp() {
    val c = LocalColours.current
    val sheets = LocalSheets.current
    val list by produceState<List<SeenApp>?>(null) { value = Player.others() }
    Column(Modifier.padding(horizontal = 20.dp)) {
        Txt(stringResource(R.string.add_app), Flex.text(26, 750, c.ink), Modifier.padding(start = 8.dp, bottom = 10.dp))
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

private enum class Reaction(val label: Int, val react: Float) { SUBTLE(R.string.subtle, 0.3f), MEDIUM(R.string.medium, 0.6f), STRONG(R.string.strong, 1f) }

@Composable
private fun DeckFold(title: String, deck: Deck, set: (Deck) -> Unit) {
    val look by Store.look.collectAsStateWithLifecycle()
    val all = Part.entries
    Fold(title, if (look.homeShown) stringResource(R.string.shown, stringResource(deck.style.label), all.count { it !in deck.hidden }, all.size) else stringResource(R.string.hidden)) {
        Tile(stringResource(R.string.show_player), look.homeShown, Modifier.fillMaxWidth()) { Store.set { it.copy(homeShown = !it.homeShown) } }
        AnimatedVisibility(look.homeShown) { DeckEditor(deck, set) }
    }
}

@Composable
private fun DeckEditor(deck: Deck, set: (Deck) -> Unit) = Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
    Chips(DeckStyle.entries, deck.style, { stringResource(it.label) }) { s -> set(deck.copy(style = s)) }
    Cap(stringResource(R.string.what_to_show))
    Part.entries.chunked(2).forEach { row ->
        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) {
            row.forEach { p -> val on = p !in deck.hidden; Tile(stringResource(p.label), on, Modifier.weight(1f), size = 15) { set(deck.copy(hidden = if (on) deck.hidden + p else deck.hidden - p)) } }
            if (row.size == 1) Spacer(Modifier.weight(1f))
        }
    }
}

@Composable
internal fun Title(text: String) = Txt(text, Flex.text(20, 700, LocalColours.current.ink), Modifier.padding(start = 8.dp, top = 16.dp, bottom = 2.dp).pushes(round = 12.dp, text = true))

val DOCK = 116.dp

enum class Place(val glyph: Glyph, val label: Int) { NOW(Glyph.SONG, R.string.home), TYPE(Glyph.TYPE, R.string.lyrics), SETTINGS(Glyph.GEAR, R.string.settings) }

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
                    val named = stringResource(p.label)
                    val ink = lerp(c.ink, c.onAccent, (1f - abs(x - p.ordinal)).coerceIn(0f, 1f))
                    Box(Modifier.weight(1f).fillMaxSize().press(0.85f) { go(p) }.semantics { contentDescription = named }, contentAlignment = Alignment.Center) { GlyphIcon(p.glyph, ink, 25.dp) }
                }
            }
        }
    }
}
