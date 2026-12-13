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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import com.riiick.aolyrics.core.Player
import com.riiick.aolyrics.core.Store
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun AodScreen(onUnlock: () -> Unit, onWake: () -> Unit) {
    val look by Store.look.collectAsStateWithLifecycle()
    val beat by Player.beat.collectAsStateWithLifecycle()
    val mood by Player.mood.collectAsStateWithLifecycle()
    val track by Player.track.collectAsStateWithLifecycle()
    var touched by remember { mutableLongStateOf(0L) }
    var controls by remember { mutableStateOf(false) }
    LaunchedEffect(touched) { if (touched > 0) { controls = true; delay(5_000); controls = false } }

    val context = LocalContext.current
    var minute by remember { mutableIntStateOf(0) }
    var time by remember { mutableStateOf("") }
    LaunchedEffect(Unit) {
        val format = SimpleDateFormat(if (DateFormat.is24HourFormat(context)) "H:mm" else "h:mm", Locale.getDefault())
        while (true) {
            time = format.format(Date())
            minute++
            delay(60_000 - System.currentTimeMillis() % 60_000 + 50)
        }
    }
    val dx by animateFloatAsState(((minute * 7) % 5 - 2) * 3f, tween(2000), label = "dx")
    val dy by animateFloatAsState(((minute * 11) % 7 - 3) * 4f, tween(2000), label = "dy")
    val rest by animateFloatAsState(if (beat.playing) 1f else 0.55f, tween(900), label = "rest")
    val dark = if (look.likeAod) 1f else mix(0.3f, 1f, (look.brightness / 0.25f).coerceAtMost(1f))

    Box(Modifier.fillMaxSize().background(Color.Black)) {
        val glows = beat.playing && look.effect != Effect.NONE
        val shows = controls && look.controls
        Pulse(glows || beat.playing && shows, fast = look.sync && glows)
        Hearing(glows && look.sync)
        PaceMaker(calm = true)
        FieldClock(LocalField.current)
        if (look.effect != Effect.NONE) Glow(
            modifier = Modifier.graphicsLayer { alpha = dark }, mood = mood, playing = beat.playing, level = look.effectLevel, react = if (look.sync) look.react else 0f,
            edge = if (look.effect == Effect.EDGE) 1f else 0f,
            pool = when (look.effect) { Effect.EDGE -> 0f; Effect.DOTS -> 0.4f; else -> 1f },
            faint = com.riiick.aolyrics.aod.Aod.faint.floatValue,
            dots = if (look.effect == Effect.DOTS) 1.4f else 0.8f,
        )
        Box(
            Modifier.fillMaxSize().pointerInput(look.controls, look.wakeTwice) {
                detectTapGestures(onDoubleTap = if (!look.controls && look.wakeTwice) ({ onWake() }) else null) {
                    if (look.controls) touched = System.nanoTime() else if (!look.wakeTwice) onWake()
                }
            }.windowInsetsPadding(WindowInsets.displayCutout).padding(horizontal = 28.dp)
                .graphicsLayer { compositingStrategy = CompositingStrategy.ModulateAlpha; translationX = dx * density; translationY = dy * density; alpha = rest * dark },
            contentAlignment = Alignment.BottomCenter,
        ) {
            SongLyrics(
                look, mood, Modifier.fillMaxSize().padding(top = 150.dp, bottom = 250.dp),
                onSeek = { touched = System.nanoTime(); Player.seek(it) }, onTap = { if (look.controls) touched = System.nanoTime() else if (!look.wakeTwice) onWake() },
                onTwice = onWake.takeIf { !look.controls && look.wakeTwice }, tapSeeks = look.controls || look.wakeTwice, calm = true,
            )
            if (look.clock) LitTxt(time, Flex.text(58, 560, Color.White.copy(alpha = 0.9f)), mood, Modifier.align(Alignment.TopCenter).padding(top = 56.dp).pushes(round = 30.dp, text = true), each = true)
            if (look.song) LitTxt(track?.let { "${it.title}  ·  ${it.artist}" }.orEmpty(), Flex.text(15, 500, Color.White.copy(alpha = 0.5f)), mood, Modifier.padding(bottom = 44.dp).pushes(round = 14.dp, text = true), Alignment.Center)
            androidx.compose.animation.AnimatedVisibility(
                controls && look.controls, Modifier.padding(bottom = 78.dp),
                enter = fadeIn(tween(220)) + scaleIn(spring(0.6f, 380f), 0.86f) + slideInVertically(spring(0.65f, 320f)) { it / 4 },
                exit = fadeOut(tween(260)) + scaleOut(tween(260), 0.94f),
            ) {
                PlayerDeck(look.lock, lock = true, Modifier.pushes(round = 38.dp).soft(38.dp, 14.dp, inner = LocalColours.current.accent.copy(alpha = 0.14f)).padding(vertical = 8.dp), { touched = System.nanoTime() }, onUnlock)
            }
        }
    }
}
