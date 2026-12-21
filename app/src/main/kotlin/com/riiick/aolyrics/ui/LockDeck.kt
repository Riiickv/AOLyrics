package com.riiick.aolyrics.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.HorizontalAlignmentLine
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.riiick.aolyrics.R
import com.riiick.aolyrics.core.Act
import com.riiick.aolyrics.core.Beside
import com.riiick.aolyrics.core.Count
import com.riiick.aolyrics.core.Ear
import com.riiick.aolyrics.core.Key
import com.riiick.aolyrics.core.Look
import com.riiick.aolyrics.core.Mood
import com.riiick.aolyrics.core.Part
import com.riiick.aolyrics.core.Player
import com.riiick.aolyrics.core.Rail
import com.riiick.aolyrics.core.Skin
import com.riiick.aolyrics.core.Tint
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

internal val MainRow = HorizontalAlignmentLine(::minOf)

private fun Tint.pair(mood: Mood) = ends(mood).let { (a, b) -> Color(a) to Color(b) }

private fun Color.over(back: Color): Color {
    val a = luminance() + 0.05f
    val b = back.luminance() + 0.05f
    return if (maxOf(a, b) / minOf(a, b) < 1.8f && b > 0.2f) lerp(Color.Black, this, 0.18f) else this
}

@Composable
fun LockDeck(
    look: Look, mood: Mood, modifier: Modifier = Modifier, onTouch: () -> Unit = {}, bar: Boolean = true, keys: Boolean = true, calm: Boolean = false,
    demo: Boolean = false, seen: ((Part, LayoutCoordinates) -> Unit)? = null,
) {
    val skin = look.skin
    val hidden = look.lock.hidden
    val density = LocalDensity.current
    fun at(p: Part) = if (seen == null) Modifier else Modifier.onGloballyPositioned { seen(p, it) }
    CompositionLocalProvider(LocalBoxed provides true, LocalDensity provides Density(density.density * skin.scale, density.fontScale)) {
        Column(modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp), Alignment.CenterHorizontally) {
            if (bar && (Part.PROGRESS !in hidden || Part.TIME !in hidden)) Times(skin, Part.PROGRESS !in hidden, Part.TIME !in hidden, Flex.text(look.barAt.style, mood), mood, calm, onTouch, at(Part.PROGRESS), at(Part.TIME))
            if (keys) Keys(skin, hidden, mood, onTouch, demo, ::at)
        }
    }
}

@Composable
private fun Keys(skin: Skin, hidden: Set<Part>, mood: Mood, onTouch: () -> Unit, demo: Boolean, part: (Part) -> Modifier) {
    val beat by Player.beat.collectAsStateWithLifecycle()
    val acts by Player.acts.collectAsStateWithLifecycle()
    val t by animateFloatAsState(if (beat.playing) 1f else 0f, spring(0.7f, 420f), label = "play")
    val names = Skin.buttons.associateWith { stringResource(it.label) }
    val extra = if (!demo) emptyList() else Skin.buttons.drop(3).filter { p -> acts.none { it.part == p } }.map { Act("", names.getValue(it), it, null, null) }
    val order = listOf(Part.LIKE, Part.SHUFFLE, Part.REPEAT, Part.MORE)
    val shown = (acts + extra).filter { it.part !in hidden }.sortedBy { order.indexOf(it.part) }

    @Composable
    fun One(p: Part) {
        val key = skin.key(p)
        when (p) {
            Part.PREVIOUS -> Press(names.getValue(p), key, mood, part(p), onClick = { onTouch(); Player.previous() }) { ink, side -> if (key.solid) GlyphIcon(Glyph.BACK, ink, side) else ThinIcon(Glyph.BACK, ink, side) }
            Part.NEXT -> Press(names.getValue(p), key, mood, part(p), onClick = { onTouch(); Player.next() }) { ink, side -> if (key.solid) GlyphIcon(Glyph.NEXT, ink, side) else ThinIcon(Glyph.NEXT, ink, side) }
            else -> Press(stringResource(if (beat.playing) R.string.pause else R.string.play), key, mood, part(p), play = true, onClick = { onTouch(); Player.toggle() }) { ink, side -> PlayGlyph(t, ink, side, key.solid) }
        }
    }

    @Composable
    fun More(a: Act) = Press(a.name, skin.key(a.part), mood, part(a.part), onClick = { onTouch(); if (a.id.isNotEmpty()) Player.act(a) }) { ink, side ->
        val art = a.icon
        if (art != null) Image(remember(art) { art.asImageBitmap() }, null, Modifier.size(side), colorFilter = ColorFilter.tint(ink)) else Sign(a.part, ink, side)
    }

    val (first, below) = Skin.buttons.take(3).filter { it !in hidden }.partition { skin.key(it).main }
    val (near, far) = shown.partition { skin.key(it.part).main }
    val (left, right) = near.partition { it.part == Part.LIKE || it.part == Part.SHUFFLE }
    if (first.isNotEmpty() || near.isNotEmpty()) Fit(skin.gap.dp, Modifier.padding(top = 10.dp, bottom = 8.dp), lead = true) {
        left.forEach { More(it) }
        first.forEach { One(it) }
        right.forEach { More(it) }
    }
    if (below.isNotEmpty() || far.isNotEmpty()) Fit(minOf(skin.gap, 24f).dp, Modifier.padding(bottom = 4.dp)) {
        below.forEach { One(it) }
        far.forEach { More(it) }
    }
}

@Composable
private fun Fit(gap: Dp, modifier: Modifier, lead: Boolean = false, content: @Composable () -> Unit) = Layout(content, modifier) { all, c ->
    val placed = all.map { it.measure(Constraints()) }
    val wide = placed.sumOf { it.width }
    val room = if (c.hasBoundedWidth) c.maxWidth.toFloat() else Float.MAX_VALUE
    val n = placed.size - 1
    val space = if (n < 1) 0f else gap.toPx().coerceAtMost(((room - wide) / n).coerceAtLeast(4.dp.toPx()))
    val total = (wide + space * n).coerceAtLeast(1f)
    val s = (room / total).coerceAtMost(1f)
    val tall = placed.maxOfOrNull { it.height } ?: 0
    layout((total * s).roundToInt(), (tall * s).roundToInt(), if (lead) mapOf(MainRow to (tall * s / 2).roundToInt()) else emptyMap()) {
        var x = 0f
        placed.forEach { p ->
            val y = ((tall - p.height) / 2f * s).roundToInt()
            if (s == 1f) p.place(x.roundToInt(), y) else p.placeWithLayer((x * s).roundToInt(), y) { scaleX = s; scaleY = s; transformOrigin = TransformOrigin(0f, 0f) }
            x += p.width + space
        }
    }
}

@Composable
private fun Press(name: String, key: Key, mood: Mood, modifier: Modifier, play: Boolean = false, onClick: () -> Unit, icon: @Composable (Color, Dp) -> Unit) {
    val c = LocalColours.current
    val beat by Player.beat.collectAsStateWithLifecycle()
    val (b0, b1) = key.back.pair(mood).let { (a, b) -> lerp(Color.Black, a, key.level) to lerp(Color.Black, b, key.level) }
    val (i0, i1) = key.ink.pair(mood).let { (a, b) -> if (key.shape == Key.BARE) a to b else a.over(b0) to b.over(b1) }
    val wide = key.stretch / 100f
    val mark = @Composable {
        Box(
            Modifier.graphicsLayer { alpha = key.alpha; if (i0 != i1) compositingStrategy = CompositingStrategy.Offscreen }
                .drawWithContent { drawContent(); if (i0 != i1) drawRect(Brush.linearGradient(listOf(i0, i1), Offset.Zero, Offset(size.width, size.height)), blendMode = BlendMode.SrcIn) },
        ) { icon(i0, key.icon.dp) }
    }
    if (key.cut) {
        val pulse = LocalPulse.current
        val shape by animateFloatAsState(if (!play || beat.playing) 0f else 1f, spring(0.65f, 220f), label = "shape")
        val rest = shapes[key.shape] ?: shapes.getValue("Circle")
        val held = shapes.getValue(when (key.shape) { "Cookie9Sided" -> "Square"; "Cookie4Sided" -> "Clover4Leaf"; "Circle" -> "Cookie6Sided"; else -> "Circle" })
        Blob(
            name, rest, held, key.size.dp, b0, b1, modifier, halo = if (play) 0.25f else 0f, wide = wide,
            turn = { if (key.spin) (1f - shape) * (pulse.floatValue * 14f % 360f) else 0f }, swell = { if (play && beat.playing && Ear.hears) Ear.low else 0f }, mix = { shape }, onClick = onClick,
        ) { mark() }
        return
    }
    val hold = rememberHold()
    val bare = key.shape == Key.BARE
    val round = minOf(key.size, key.size * wide) / 2 * if (bare) 1f else key.round / 100f
    Box(
        modifier.press(0.97f, light = hold, onClick = onClick).size((key.size * wide).dp, key.size.dp).semantics { role = Role.Button; contentDescription = name }
            .drawBehind { if (!bare) drawRoundRect(Brush.linearGradient(listOf(b0, b1), Offset.Zero, Offset(size.width, size.height)), cornerRadius = CornerRadius(round.dp.toPx())) }
            .ground(c.panel, round.dp, hold, c.accent, bare = true),
        contentAlignment = Alignment.Center,
    ) { mark() }
}

@Composable
private fun Sign(part: Part, color: Color, side: Dp) = Canvas(Modifier.size(side)) {
    val u = size.minDimension
    val pen = Stroke(u * 0.08f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    fun path(vararg p: Float) = Path().apply { for (i in p.indices step 2) if (i == 0) moveTo(p[0] * u, p[1] * u) else lineTo(p[i] * u, p[i + 1] * u) }
    when (part) {
        Part.LIKE -> drawPath(Path().apply {
            moveTo(u * 0.5f, u * 0.82f)
            cubicTo(u * 0.05f, u * 0.55f, u * 0.08f, u * 0.2f, u * 0.32f, u * 0.2f); cubicTo(u * 0.42f, u * 0.2f, u * 0.48f, u * 0.27f, u * 0.5f, u * 0.33f)
            cubicTo(u * 0.52f, u * 0.27f, u * 0.58f, u * 0.2f, u * 0.68f, u * 0.2f); cubicTo(u * 0.92f, u * 0.2f, u * 0.95f, u * 0.55f, u * 0.5f, u * 0.82f); close()
        }, color, style = pen)
        Part.SHUFFLE -> drawPath(path(0.12f, 0.3f, 0.3f, 0.3f, 0.62f, 0.7f, 0.86f, 0.7f).apply {
            addPath(path(0.12f, 0.7f, 0.3f, 0.7f, 0.38f, 0.6f)); addPath(path(0.54f, 0.4f, 0.62f, 0.3f, 0.86f, 0.3f)); addPath(path(0.76f, 0.2f, 0.87f, 0.3f, 0.76f, 0.4f)); addPath(path(0.76f, 0.6f, 0.87f, 0.7f, 0.76f, 0.8f))
        }, color, style = pen)
        Part.REPEAT -> drawPath(path(0.16f, 0.48f, 0.16f, 0.3f, 0.82f, 0.3f).apply {
            addPath(path(0.84f, 0.52f, 0.84f, 0.7f, 0.18f, 0.7f)); addPath(path(0.72f, 0.18f, 0.84f, 0.3f, 0.72f, 0.42f)); addPath(path(0.28f, 0.58f, 0.16f, 0.7f, 0.28f, 0.82f))
        }, color, style = pen)
        else -> for (i in 0..2) drawCircle(color, u * 0.07f, Offset(u * (0.24f + 0.26f * i), u * 0.5f))
    }
}

private fun digits(ms: Long): String { val s = ms.coerceAtLeast(0) / 1000; return "%d:%02d".format(s / 60, s % 60) }

@Composable
private fun Times(skin: Skin, bar: Boolean, time: Boolean, style: TextStyle, mood: Mood, calm: Boolean, onTouch: () -> Unit, railAt: Modifier, timeAt: Modifier) {
    val beat by Player.beat.collectAsStateWithLifecycle()
    val track by Player.track.collectAsStateWithLifecycle()
    val length = (track?.duration ?: 0L).coerceAtLeast(1)
    var tick by remember { mutableLongStateOf(0L) }
    val owner = LocalLifecycleOwner.current
    LaunchedEffect(beat.playing, calm) { var shown = -1L; while (true) { owner.seen(); val at = Player.position(); if (at != shown) { shown = at; tick++ }; delay(if (!beat.playing || calm) 1_000L else 500L) } }

    @Composable
    fun Track(modifier: Modifier) {
        val b = skin.bar
        val (from, to) = b.tint.pair(mood)
        val at = { tick; Player.position().toFloat() / length }
        val seek = { f: Float -> onTouch(); Player.seek((f * length).toLong()) }
        Box(modifier, contentAlignment = Alignment.Center) {
            CompositionLocalProvider(LocalColours provides Colours(from, to)) {
                val m = Modifier.fillMaxWidth(b.wide).then(railAt).graphicsLayer { alpha = b.alpha; compositingStrategy = CompositingStrategy.ModulateAlpha }
                when (b.rail) { Rail.LIGHT -> LightBar(at, beat.playing, true, m, seek, b); Rail.DOTS -> LightBar(at, beat.playing, true, m, seek, b, dust = true); Rail.WAVE -> Scrubber(at, beat.playing, m, seek, b) }
            }
        }
    }

    @Composable fun Now() { tick; Txt(digits(Player.position()), style) }
    @Composable fun Rest() { tick; Txt(if (skin.count == Count.LEFT) "-" + digits(length - Player.position()) else digits(length), style) }

    @Composable
    fun Pair() = Row(Modifier.fillMaxWidth(skin.bar.wide).then(timeAt), if (skin.count == Count.GONE) Arrangement.Center else Arrangement.SpaceBetween) { Now(); if (skin.count != Count.GONE) Rest() }

    Column(Modifier.fillMaxWidth().padding(horizontal = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        if (bar && time && skin.beside == Beside.SIDES) Row(Modifier.fillMaxWidth().then(timeAt), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) { Now(); Track(Modifier.weight(1f)); if (skin.count != Count.GONE) Rest() }
        else {
            if (time && skin.beside == Beside.ABOVE) Pair()
            if (bar) Track(Modifier.fillMaxWidth())
            if (time && skin.beside != Beside.ABOVE) Pair()
        }
    }
}
