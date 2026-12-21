package com.riiick.aolyrics.ui

import android.text.format.DateFormat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.height
import androidx.compose.ui.layout.layout
import kotlin.math.roundToInt
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.riiick.aolyrics.core.Effect
import com.riiick.aolyrics.core.Look
import com.riiick.aolyrics.core.Mood
import com.riiick.aolyrics.core.Panel
import com.riiick.aolyrics.core.Part
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import com.riiick.aolyrics.core.Player
import com.riiick.aolyrics.core.Store
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun AodScreen(onWake: () -> Unit) {
    val look by Store.look.collectAsStateWithLifecycle()
    val beat by Player.beat.collectAsStateWithLifecycle()
    val mood by Player.mood.collectAsStateWithLifecycle()
    val track by Player.track.collectAsStateWithLifecycle()
    val alone by Player.alone.collectAsStateWithLifecycle()
    var touched by remember { mutableLongStateOf(0L) }
    var controls by remember { mutableStateOf(false) }
    LaunchedEffect(touched) { if (touched > 0) { controls = true; delay(look.skin.stay * 1_000L); controls = false } }

    val (time, minute) = rememberTime()
    val taps = look.panel == Panel.TAP
    val type = remember(look) { look.lockLook }
    val tap = { if (taps && (!controls || look.wakeTwice)) touched = System.nanoTime() else if (!look.wakeTwice) onWake() }
    val touch by rememberUpdatedState(tap)
    val dx by animateFloatAsState(((minute * 7) % 5 - 2) * 3f, tween(2000), label = "dx")
    val dy by animateFloatAsState(((minute * 11) % 7 - 3) * 4f, tween(2000), label = "dy")
    val rest by animateFloatAsState(if (beat.playing) 1f else 0.55f, tween(900), label = "rest")
    val dark = if (look.likeAod) 1f else mix(0.3f, 1f, (look.brightness / 0.25f).coerceAtMost(1f))

    Box(Modifier.fillMaxSize().background(Color.Black)) {
        val glows = beat.playing && look.effect != Effect.NONE
        val shows = controls && taps
        Pulse(glows || beat.playing && (shows || look.panel == Panel.ALWAYS && look.skin.spins(look.lock.hidden)), fast = look.sync && glows)
        Hearing(glows && look.sync)
        PaceMaker(calm = true)
        FieldClock(LocalField.current)
        if (look.aodCover != com.riiick.aolyrics.core.Backdrop.NONE) Box(Modifier.fillMaxSize().graphicsLayer { alpha = look.aodCoverLevel * dark * rest }) { BackdropLayer(true, beat.playing, look.aodCover, look.aodFilm) }
        if (look.effect != Effect.NONE) Glow(
            modifier = Modifier.graphicsLayer { alpha = dark }, mood = mood, playing = beat.playing, level = look.effectLevel, react = if (look.sync) look.react else 0f,
            edge = if (look.effect == Effect.EDGE) 1f else 0f,
            pool = if (look.effect == Effect.POOL) 1f else 0f,
            aura = if (look.effect == Effect.AURA) 1f else 0f,
            faint = com.riiick.aolyrics.aod.Aod.faint.floatValue,
            dots = 0.8f,
        )
        AodStage(
            look, track?.takeUnless { alone }?.let { "${it.title}  ·  ${it.artist}" }.orEmpty(), time, mood, controls && taps, { touched = System.nanoTime() },
            Modifier.fillMaxSize().pointerInput(look.wakeTwice) {
                detectTapGestures(onDoubleTap = if (look.wakeTwice) ({ onWake() }) else null) {
                    touch()
                }
            }.windowInsetsPadding(WindowInsets.displayCutout).padding(horizontal = 28.dp)
                .graphicsLayer { compositingStrategy = CompositingStrategy.ModulateAlpha; translationX = dx * density; translationY = dy * density; alpha = rest * dark },
        ) {
            SongLyrics(
                type, mood, it,
                shade = look.aodCover != com.riiick.aolyrics.core.Backdrop.NONE, onSeek = if (look.aodScroll) ({ touched = System.nanoTime(); Player.seek(it) }) else null, grab = false, onTap = { touch() },
                onTwice = onWake.takeIf { look.wakeTwice }, tapSeeks = look.aodScroll, calm = true, named = look.song && !alone,
            )
        }
    }
}

enum class Spot { CLOCK, LYRICS, SONG, PANEL, BAR, KEYS, BACK }

@Composable
internal fun rememberTime(): Pair<String, Int> {
    val context = LocalContext.current
    var now by remember { mutableStateOf("" to 0) }
    LaunchedEffect(Unit) {
        val format = SimpleDateFormat(if (DateFormat.is24HourFormat(context)) "H:mm" else "h:mm", Locale.getDefault())
        while (true) {
            now = format.format(Date()) to now.second + 1
            delay(60_000 - System.currentTimeMillis() % 60_000 + 50)
        }
    }
    return now
}

@Composable
internal fun AodStage(look: Look, song: String, time: String, mood: Mood, panel: Boolean, onTouch: () -> Unit, modifier: Modifier, seen: ((Spot, LayoutCoordinates) -> Unit)? = null, part: ((Part, LayoutCoordinates) -> Unit)? = null, lyrics: @Composable (Modifier) -> Unit) {
    fun Modifier.spot(s: Spot) = if (seen == null) this else onGloballyPositioned { seen(s, it) }
    val glow = LocalColours.current.accent.copy(alpha = 0.14f)
    BoxWithConstraints(modifier) {
        lyrics(Modifier.at(0.5f, look.lyricsY, free = true).spot(Spot.LYRICS).fillMaxWidth().height(maxHeight * 0.5f))
        if (look.clock) LitTxt(time, Flex.text(look.clockAt.style, mood), mood, Modifier.at(look.clockAt.x, look.clockAt.y).spot(Spot.CLOCK).pushes(round = 30.dp, text = true), each = true)
        if (look.song) LitTxt(song, Flex.text(look.songAt.style, mood), mood, Modifier.at(look.songAt.x, look.songAt.y).spot(Spot.SONG).pushes(round = 14.dp, text = true), Alignment.Center)
        androidx.compose.animation.AnimatedVisibility(
            panel, Modifier.at(0.5f, look.panelY).spot(Spot.PANEL),
            enter = fadeIn(tween(220)) + scaleIn(spring(0.6f, 380f), 0.86f) + slideInVertically(spring(0.65f, 320f)) { it / 4 },
            exit = fadeOut(tween(260)) + scaleOut(tween(260), 0.94f),
        ) {
            LockDeck(look, mood, Modifier.pushes(round = 38.dp).soft(38.dp, 14.dp, 0.92f * look.skin.back, glow.copy(alpha = glow.alpha * look.skin.back)).padding(vertical = 8.dp), onTouch, demo = part != null, seen = part)
        }
        if (look.panel == Panel.ALWAYS) {
            if (Part.PROGRESS !in look.lock.hidden || Part.TIME !in look.lock.hidden) LockDeck(look, mood, Modifier.at(0.5f, look.barAt.y).spot(Spot.BAR).pushes(round = 20.dp), onTouch, keys = false, calm = true, seen = part)
            LockDeck(look, mood, Modifier.at(0.5f, look.keysY, row = true).spot(Spot.KEYS).pushes(round = 38.dp), onTouch, bar = false, calm = true, demo = part != null, seen = part)
        }
    }
}

internal fun Modifier.at(x: Float, y: Float, free: Boolean = false, row: Boolean = false) = layout { m, c ->
    val p = m.measure(c.copy(minWidth = 0, minHeight = 0))
    val w = if (c.hasBoundedWidth) c.maxWidth else p.width
    val h = if (c.hasBoundedHeight) c.maxHeight else p.height
    val mid = p[MainRow].takeIf { row && it != androidx.compose.ui.layout.AlignmentLine.Unspecified }?.toFloat() ?: (p.height / 2f)
    layout(w, h) { p.place((w * x - p.width / 2f).roundToInt().coerceIn(0, (w - p.width).coerceAtLeast(0)), (h * y - mid).roundToInt().let { if (free) it else it.coerceIn(0, (h - p.height).coerceAtLeast(0)) }) }
}
