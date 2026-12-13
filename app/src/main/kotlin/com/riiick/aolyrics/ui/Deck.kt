package com.riiick.aolyrics.ui

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.riiick.aolyrics.core.Act
import com.riiick.aolyrics.core.Deck
import com.riiick.aolyrics.core.Ear
import com.riiick.aolyrics.core.DeckStyle
import com.riiick.aolyrics.core.Part
import com.riiick.aolyrics.core.Player
import kotlinx.coroutines.delay

private class Tones(c: Colours, lock: Boolean) {
    val play = if (lock) lerp(Color.Black, c.accent, 0.32f) else c.accent
    val onPlay = if (lock) c.accent else c.onAccent
    val side = lerp(Color.Black, c.accent, if (lock) 0.18f else 0.3f)
    val quiet = lerp(Color.Black, c.accent, if (lock) 0.12f else 0.2f)
    val ink = if (lock) c.accent else lerp(c.accent, Color.White, 0.35f)
}

@Composable
fun PlayerDeck(deck: Deck, lock: Boolean, modifier: Modifier = Modifier, onTouch: () -> Unit = {}, onUnlock: (() -> Unit)? = null) =
    CompositionLocalProvider(LocalBoxed provides true) { Parts(deck, lock, modifier, onTouch, onUnlock) }

@Composable
private fun Parts(deck: Deck, lock: Boolean, modifier: Modifier, onTouch: () -> Unit, onUnlock: (() -> Unit)?) {
    val beat by Player.beat.collectAsStateWithLifecycle()
    val track by Player.track.collectAsStateWithLifecycle()
    val acts by Player.acts.collectAsStateWithLifecycle()
    val c = LocalColours.current
    val tones = Tones(c, lock)
    fun on(p: Part) = p !in deck.hidden
    val shown = acts.filter { on(it.part) }
    val likes = shown.filter { it.part == Part.LIKE }
    val unlock = onUnlock?.takeIf { on(Part.UNLOCK) }
    val act: (Act) -> Unit = { onTouch(); Player.act(it) }

    val mood by Player.mood.collectAsStateWithLifecycle()

    @Composable
    fun Title() {
        if (deck.style == DeckStyle.NEURAL) {
            if (on(Part.SONG) && !lock) Column(Modifier.fillMaxWidth().padding(horizontal = 8.dp)) {
                LitTxt(track?.title ?: "Nothing playing", Flex.text(27, 320, c.ink), mood)
                LitTxt(track?.artist.orEmpty(), Flex.text(16, 350, c.muted), mood)
            }
            return
        }
        if (on(Part.SONG) && !lock) Column(Modifier.fillMaxWidth().padding(horizontal = 8.dp)) {
            LitTxt(track?.title ?: "Nothing playing", Flex.text(21, 750, c.ink), mood)
            LitTxt(track?.artist.orEmpty(), Flex.text(15, 450, c.muted), mood)
        }
    }

    val rest = shown.filter { it.part != Part.LIKE }
    val main = listOf(Part.PREVIOUS, Part.PLAY, Part.NEXT).filter(::on)
    val small = likes + rest
    val t by animateFloatAsState(if (beat.playing) 1f else 0f, spring(0.7f, 420f), label = "play")
    val playName = if (beat.playing) "Pause" else "Play"
    Column(modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp), Alignment.CenterHorizontally) {
        Title()
        if (on(Part.PROGRESS) || on(Part.TIME)) Progress(deck, beat.playing, lock, on(Part.PROGRESS), on(Part.TIME), onTouch)
        if (deck.style == DeckStyle.NEURAL) {
            val thin = if (lock) c.accent else c.ink
            val left = rest.firstOrNull { it.part == Part.SHUFFLE }
            val right = rest.firstOrNull { it.part == Part.REPEAT }
            @Composable fun Extra(a: Act) = LightButton(a.name, Modifier.size(50.dp), onClick = { act(a) }) { ActIcon(a, thin, 23.dp) }
            if (main.isNotEmpty() || left != null || right != null) Row(Modifier.fillMaxWidth().padding(top = 10.dp, bottom = 8.dp), Arrangement.SpaceEvenly, Alignment.CenterVertically) {
                if (left != null) Extra(left)
                main.forEach { p ->
                    when (p) {
                        Part.PREVIOUS -> LightButton("Previous", Modifier.size(58.dp), onClick = { onTouch(); Player.previous() }) { ThinIcon(Glyph.BACK, thin, 31.dp) }
                        Part.NEXT -> LightButton("Next", Modifier.size(58.dp), onClick = { onTouch(); Player.next() }) { ThinIcon(Glyph.NEXT, thin, 31.dp) }
                        else -> LightButton(
                            playName, Modifier.size(96.dp, 64.dp), tones.play, onClick = { onTouch(); Player.toggle() },
                        ) { PlayGlyph(t, tones.onPlay, 27.dp) }
                    }
                }
                if (right != null) Extra(right)
            }
            val others = likes + rest.filter { it !== left && it !== right }
            if (others.isNotEmpty() || unlock != null) Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                others.forEach { Extra(it) }
                if (unlock != null) LightButton("Unlock", Modifier.size(50.dp), onClick = unlock) { ThinIcon(Glyph.LOCK, thin, 25.dp) }
            }
        } else if (deck.style == DeckStyle.EXPRESSIVE) {
            if (main.isNotEmpty()) {
                val pulse = LocalPulse.current
                val shape by animateFloatAsState(if (beat.playing) 0f else 1f, spring(0.65f, 220f), label = "shape")
                val swell = { if (beat.playing && Ear.hears) Ear.low else 0f }
                Row(Modifier.padding(vertical = 6.dp), Arrangement.spacedBy(22.dp), Alignment.CenterVertically) {
                    main.forEach { p ->
                        when (p) {
                            Part.PREVIOUS -> Blob("Previous", MaterialShapes.Cookie4Sided, MaterialShapes.Clover4Leaf, 66.dp, tones.side, tones.side, lean = -1f, onClick = { onTouch(); Player.previous() }) { GlyphIcon(Glyph.BACK, tones.ink, 28.dp) }
                            Part.NEXT -> Blob("Next", MaterialShapes.Cookie4Sided, MaterialShapes.Clover4Leaf, 66.dp, tones.side, tones.side, lean = 1f, onClick = { onTouch(); Player.next() }) { GlyphIcon(Glyph.NEXT, tones.ink, 28.dp) }
                            else -> Blob(
                                playName, MaterialShapes.Cookie9Sided, MaterialShapes.Square, 98.dp,
                                tones.play, tones.play, halo = if (lock) 0.25f else 0.8f,
                                turn = { (1f - shape) * (pulse.floatValue * 14f % 360f) }, swell = swell, mix = { shape }, onClick = { onTouch(); Player.toggle() },
                            ) { PlayGlyph(t, tones.onPlay, 36.dp) }
                        }
                    }
                }
            }
            if (small.isNotEmpty() || unlock != null) Row(Modifier.padding(bottom = 4.dp), Arrangement.spacedBy(16.dp)) {
                small.forEach { a ->
                    val rested = when (a.part) { Part.LIKE -> MaterialShapes.Sunny; Part.SHUFFLE -> MaterialShapes.Cookie6Sided; Part.REPEAT -> MaterialShapes.Cookie12Sided; else -> MaterialShapes.Pentagon }
                    Blob(a.name, rested, MaterialShapes.Circle, 50.dp, tones.quiet, tones.quiet, onClick = { act(a) }) { ActIcon(a, tones.ink, 22.dp) }
                }
                if (unlock != null) Blob("Unlock", MaterialShapes.Cookie7Sided, MaterialShapes.Circle, 50.dp, tones.quiet, tones.quiet, onClick = unlock) { GlyphIcon(Glyph.LOCK, tones.ink, 22.dp) }
            }
        } else {
            if (main.isNotEmpty()) Row(Modifier.fillMaxWidth(when (main.size) { 1 -> 0.42f; 2 -> 0.74f; else -> 1f }), Arrangement.spacedBy(8.dp)) {
                main.forEach { p ->
                    when (p) {
                        Part.PREVIOUS -> Pill("Previous", tones.side, 1f, 72.dp, { onTouch(); Player.previous() }) { GlyphIcon(Glyph.BACK, tones.ink, 28.dp) }
                        Part.NEXT -> Pill("Next", tones.side, 1f, 72.dp, { onTouch(); Player.next() }) { GlyphIcon(Glyph.NEXT, tones.ink, 28.dp) }
                        else -> Pill(playName, tones.play, 1.7f, 72.dp, { onTouch(); Player.toggle() }, round = if (beat.playing) 24.dp else 36.dp) { PlayGlyph(t, tones.onPlay, 30.dp) }
                    }
                }
            }
            val count = small.size + if (unlock != null) 1 else 0
            if (count > 0) Row(Modifier.fillMaxWidth(when (count) { 1 -> 0.3f; 2 -> 0.62f; else -> 1f }), Arrangement.spacedBy(8.dp)) {
                small.forEach { a -> Pill(a.name, tones.quiet, 1f, 50.dp, { act(a) }, round = 18.dp) { ActIcon(a, tones.ink, 22.dp) } }
                if (unlock != null) Pill("Unlock", tones.quiet, 1f, 50.dp, unlock, round = 18.dp) { GlyphIcon(Glyph.LOCK, tones.ink, 22.dp) }
            }
        }
    }
}

@Composable
private fun ActIcon(a: Act, color: Color, size: Dp) {
    val art = a.icon ?: return Txt(a.name.take(1), Flex.text(17, 700, color))
    androidx.compose.foundation.Image(remember(art) { art.asImageBitmap() }, null, Modifier.size(size), colorFilter = ColorFilter.tint(color))
}

@Composable
private fun RowScope.Pill(label: String, ground: Color, share: Float, height: Dp, onClick: () -> Unit, round: Dp = height / 2, content: @Composable () -> Unit) {
    val source = remember { MutableInteractionSource() }
    val down by source.collectIsPressedAsState()
    val wide by animateFloatAsState(if (down) share * 1.1f else share, spring(0.6f, 700f), label = "wide")
    val hold = rememberHold()
    Box(
        Modifier.weight(wide).press(1f, source, hold, onClick = onClick).height(height).ground(ground, round, hold, LocalColours.current.accent).semantics { role = Role.Button; contentDescription = label },
        contentAlignment = Alignment.Center,
    ) { content() }
}

private fun clock(ms: Long): String { val s = ms.coerceAtLeast(0) / 1000; return "%d:%02d".format(s / 60, s % 60) }

@Composable
private fun Progress(deck: Deck, playing: Boolean, lock: Boolean, bar: Boolean, time: Boolean, onTouch: () -> Unit) {
    val track by Player.track.collectAsStateWithLifecycle()
    val length = (track?.duration ?: 0L).coerceAtLeast(1)
    var tick by remember { mutableLongStateOf(0L) }
    val owner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    LaunchedEffect(playing) { var shown = -1L; while (true) { owner.seen(); val at = Player.position(); if (at != shown) { shown = at; tick++ }; delay(if (!playing) 1_000L else if (lock) 500L else 200L) } }
    val c = LocalColours.current
    Column(Modifier.fillMaxWidth().padding(horizontal = 8.dp)) {
        val at = { tick; Player.position().toFloat() / length }
        val seek = { f: Float -> onTouch(); Player.seek((f * length).toLong()) }
        if (bar) when (deck.style) { DeckStyle.NEURAL -> LightBar(at, playing, lock, Modifier.fillMaxWidth(), seek); DeckStyle.EXPRESSIVE -> DotBar(at, playing, lock, Modifier.fillMaxWidth(), seek); else -> Scrubber(at, playing, Modifier.fillMaxWidth(), seek) }
        if (time) Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
            tick
            val style = Flex.text(13, 500, c.muted)
            Txt(clock(Player.position()), style)
            Txt(clock(track?.duration ?: 0), style)
        }
    }
}
