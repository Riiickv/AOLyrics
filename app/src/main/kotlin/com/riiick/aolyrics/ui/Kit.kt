package com.riiick.aolyrics.ui

import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.text.TextAutoSize
import com.riiick.aolyrics.R
import androidx.compose.ui.res.stringResource
import androidx.compose.runtime.CompositionLocalProvider
import com.riiick.aolyrics.core.Bar
import com.riiick.aolyrics.core.Store
import com.riiick.aolyrics.core.Tempo
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.expandHorizontally
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.combinedClickable
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.expandVertically
import androidx.compose.animation.AnimatedVisibility
import android.graphics.BlurMaskFilter
import android.view.HapticFeedbackConstants
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@Stable
class Colours(val accent: Color, val second: Color) {
    val ink = Color.White
    val muted = Color.White.copy(alpha = 0.62f)
    val panel = Color.White.copy(alpha = 0.09f)
    val lit = lerp(Color.Black, accent, 0.3f)
    val onAccent = lerp(accent, Color.Black, 0.86f)
}

val LocalColours = compositionLocalOf { Colours(Color.White, Color.White) }

val bouncy = spring<Float>(dampingRatio = 0.55f, stiffness = Spring.StiffnessMediumLow)

fun Modifier.press(scaleTo: Float = 0.94f, source: MutableInteractionSource? = null, light: Hold? = null, boxed: Boolean = false, onHold: (() -> Unit)? = null, onClick: () -> Unit): Modifier = composed {
    val from = source ?: remember { MutableInteractionSource() }
    val pressed by from.collectIsPressedAsState()
    val view = LocalView.current
    val scale by animateFloatAsState(if (pressed) scaleTo else 1f, spring(0.5f, Spring.StiffnessMedium), label = "press")
    (if (light == null) this else this.pushes(light, boxed = boxed).holds(light)).graphicsLayer { scaleX = scale; scaleY = scale }
        .combinedClickable(from, null, onLongClick = onHold?.let { { view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS); it() } }) { view.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK); onClick() }
}

@Composable
fun Txt(text: String, style: TextStyle, modifier: Modifier = Modifier, align: TextAlign = TextAlign.Start, lines: Int = 1, least: Int = 0) =
    BasicText(text, modifier, style.copy(textAlign = align), maxLines = lines, overflow = TextOverflow.Ellipsis, autoSize = if (least > 0) TextAutoSize.StepBased(least.sp, style.fontSize, 0.5.sp) else null)

@Composable
fun RollTxt(text: String, style: TextStyle, modifier: Modifier = Modifier, align: Alignment = Alignment.CenterStart) = AnimatedContent(
    text, modifier,
    transitionSpec = {
        (fadeIn(tween(260)) + slideInVertically(spring(0.7f, 380f)) { it / 2 }) togetherWith (fadeOut(tween(160)) + slideOutVertically { -it / 2 })
    },
    contentAlignment = align, label = "roll",
) { Txt(it, style) }

fun Modifier.soft(radius: Dp = 40.dp, blur: Dp = 13.dp, strength: Float = 0.92f,  inner: Color = Color.Transparent): Modifier = drawBehind {
    drawIntoCanvas {
        val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.Black.copy(alpha = strength).toArgb()
            maskFilter = BlurMaskFilter(blur.toPx(), BlurMaskFilter.Blur.NORMAL)
        }
        it.nativeCanvas.drawRoundRect(0f, 0f, size.width, size.height, radius.toPx(), radius.toPx(), paint)
        if (inner.alpha > 0f) {
            val deep = minOf(size.height * 0.6f, 56.dp.toPx())
            paint.color = -1
            paint.shader = android.graphics.LinearGradient(0f, size.height - deep, 0f, size.height, intArrayOf(inner.copy(alpha = 0f).toArgb(), inner.copy(alpha = inner.alpha * 0.22f).toArgb(), inner.toArgb()), floatArrayOf(0f, 0.6f, 1f), android.graphics.Shader.TileMode.CLAMP)
            paint.maskFilter = BlurMaskFilter((blur * 0.45f).toPx(), BlurMaskFilter.Blur.NORMAL)
            it.nativeCanvas.drawRoundRect(0f, 0f, size.width, size.height, radius.toPx(), radius.toPx(), paint)
        }
    }
}

@Composable
fun Chip(label: String, on: Boolean, modifier: Modifier = Modifier, style: TextStyle? = null, height: Dp = 48.dp, side: Dp = 18.dp, onClick: () -> Unit) {
    val c = LocalColours.current
    val ground by animateColorAsState(if (on) c.accent else c.panel, tween(260), label = "ground")
    val ink by animateColorAsState(if (on) c.onAccent else c.ink, tween(260), label = "ink")
    val radius by animateDpAsState(if (on) 16.dp else height / 2, spring(0.6f, 400f), label = "radius")
    val hold = rememberHold()
    Box(
        modifier.press(0.97f, light = hold, onClick = onClick).height(height).ground(ground, radius, hold, c.accent)
            .semantics { role = Role.RadioButton; selected = on }.padding(horizontal = side),
        contentAlignment = Alignment.Center,
    ) { Txt(label, (style ?: Flex.text(16, 600, ink)).copy(color = ink), align = TextAlign.Center, least = 9) }
}

@Composable
fun <T> Chips(all: List<T>, on: T, name: @Composable (T) -> String, modifier: Modifier = Modifier, pick: (T) -> Unit) = BoxWithConstraints(modifier.fillMaxWidth()) {
    val names = all.map { name(it) }
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val style = Flex.text(16, 600, Color.White)
    val words = remember(names, density) { names.map { with(density) { measurer.measure(it, style, maxLines = 1).size.width.toDp().value } } }
    val even = (maxWidth.value - 8f * (all.size - 1)) / (all.size + 0.25f)
    val tight = words.max() + 22f > even
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        all.forEachIndexed { i, item ->
            val share by animateFloatAsState(if (item != on) 1f else if (tight) 1.06f else 1.25f, bouncy, label = "share")
            Chip(names[i], item == on, Modifier.weight(share * if (tight) words[i] + 24f else 1f), side = 10.dp) { pick(item) }
        }
    }
}

@Composable
fun Tile(label: String, on: Boolean, modifier: Modifier = Modifier, about: String = "", size: Int = 18, onClick: () -> Unit) {
    val c = LocalColours.current
    val ground by animateColorAsState(if (on) c.lit else c.panel, tween(280), label = "ground")
    val ink by animateColorAsState(if (on) c.ink else c.muted, tween(280), label = "ink")
    val radius by animateDpAsState(if (on) 34.dp else 22.dp, spring(0.6f, 380f), label = "radius")
    val knob by animateFloatAsState(if (on) 1f else 0f, spring(0.6f, 420f), label = "knob")
    val hold = rememberHold()
    Row(
        modifier.press(0.98f, light = hold, onClick = onClick).heightIn(min = if (size < 18) 56.dp else 68.dp).ground(ground, radius, hold, c.accent)
            .semantics { role = Role.Switch; selected = on }.padding(horizontal = if (size < 18) 16.dp else 22.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(Modifier.weight(1f).padding(end = 10.dp)) {
            Txt(label, Flex.text(size, if (on) 700 else 500, ink), lines = 2)
            if (about.isNotEmpty()) Txt(about, Flex.text(14, 450, c.muted), lines = 3)
        }
        Canvas(Modifier.size(26.dp)) {
            val r = this.size.minDimension / 2
            drawCircle(ink, r * 0.72f, style = Stroke(2.4.dp.toPx()), alpha = 1f - knob.coerceIn(0f, 1f))
            drawPath(flower(center, r * knob.coerceAtLeast(0f), 0.11f, 8, knob * 90f), c.accent)
        }
    }
}

@Composable
fun Slide(label: String, value: Float, range: ClosedFloatingPointRange<Float>, unit: String = "", modifier: Modifier = Modifier, steps: Int = 100, decimals: Int = 0, reset: Float? = null, onChange: (Float) -> Unit) {
    val c = LocalColours.current
    val view = LocalView.current
    val sheets = LocalSheets.current
    val span = range.endInclusive - range.start
    var width by remember { mutableFloatStateOf(1f) }
    var word by remember { mutableIntStateOf(0) }
    var held by remember { mutableFloatStateOf(0f) }
    var raw by remember { mutableFloatStateOf(0f) }
    val now by rememberUpdatedState(value)
    val change by rememberUpdatedState(onChange)
    fun put(f: Float) {
        val snapped = range.start + (f.coerceIn(0f, 1f) * steps).roundToInt() / steps.toFloat() * span
        if (snapped != now) {
            if ((f * 20).toInt() != (((now - range.start) / span) * 20).toInt()) view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
            change(snapped)
        }
    }
    val fill by animateFloatAsState(((value - range.start) / span).coerceIn(0f, 1f), spring(0.75f, 900f), label = "fill")
    val grip by animateFloatAsState(held, spring(0.5f, 500f), label = "grip")
    val hold = rememberHold()
    Box(
        modifier.fillMaxWidth().height(58.dp).onSizeChanged { width = it.width.toFloat() }.pushes(hold).holds(hold, keeps = true)
            .graphicsLayer { scaleY = 1f + grip * 0.04f; scaleX = 1f + grip * 0.008f }
            .ground(c.panel, 29.dp, hold, c.accent, inside = false).clip(RoundedCornerShape(29.dp))
            .semantics {
                contentDescription = label
                progressBarRangeInfo = ProgressBarRangeInfo(value, range)
                setProgress { put((it - range.start) / span); true }
            }
            .pointerInput(range) {
                detectTapGestures(onLongPress = {
                    view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                    sheets.show(keyboard = true) { NumberPad(label, now, range, unit, decimals) { v -> change(v); sheets.hide() } }
                }) { put(it.x / size.width) }
            }
            .pointerInput(range) {
                detectHorizontalDragGestures(
                    onDragStart = { held = 1f; raw = (now - range.start) / span }, onDragEnd = { held = 0f }, onDragCancel = { held = 0f },
                ) { ch, dx -> ch.consume(); raw = (raw + dx / width).coerceIn(0f, 1f); put(raw) }
            },
    ) {
        Canvas(Modifier.fillMaxWidth().height(58.dp)) {
            val h = size.height
            val end = h * 0.5f + (size.width - h * 0.5f) * fill
            drawRoundRect(c.lit, size = Size(end, h), cornerRadius = CornerRadius(h / 2))
            heldLight(hold, size, h / 2, lerp(c.accent, Color.White, 0.25f), outside = false)
            val w = 5.dp.toPx() + grip * 2.dp.toPx()
            val tall = h * (0.42f + grip * 0.2f)
            drawRoundRect(c.accent, Offset(end - w - 9.dp.toPx(), (h - tall) / 2), Size(w, tall), CornerRadius(w / 2))
        }
        Row(Modifier.fillMaxWidth().height(58.dp).padding(start = 30.dp, end = if (reset != null && kotlin.math.abs(value - reset) > span / steps / 2) 8.dp else 24.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) {
            val one = LocalDensity.current.density
            val end = (29f + (width / one - 29f) * fill)
            val pushed = if (end < 24f + word / one + 26f && end + 12f + word / one < width / one - 100f) end + 12f else 24f
            val x by animateFloatAsState(pushed, spring(0.65f, 700f), label = "label")
            Txt(label, Flex.text(17, 600, c.ink), Modifier.graphicsLayer { translationX = (x - 30f) * density }.onSizeChanged { word = it.width })
            Row(verticalAlignment = Alignment.CenterVertically) {
                Txt(number(value, decimals) + unit, Flex.text(17, 600, c.ink))
                AnimatedVisibility(reset != null && kotlin.math.abs(value - reset) > span / steps / 2, enter = fadeIn(tween(160)) + expandHorizontally(spring(0.8f, 600f)), exit = fadeOut(tween(120)) + shrinkHorizontally(spring(0.9f, 600f))) {
                    val again = stringResource(R.string.reset)
                    Box(Modifier.press(0.8f) { if (reset != null) change(reset) }.size(44.dp).semantics { role = Role.Button; contentDescription = again }, contentAlignment = Alignment.Center) { GlyphIcon(Glyph.RESET, c.accent, 21.dp) }
                }
            }
        }
    }
}

fun flower(centre: Offset, radius: Float, depth: Float, petals: Int, turn: Float): Path = Path().apply {
    val n = petals * 14
    for (i in 0..n) {
        val a = i / n.toFloat() * 2 * PI.toFloat()
        val r = radius * (1 - depth / 2 + depth / 2 * cos(a * petals))
        val t = a + turn * PI.toFloat() / 180f
        val x = centre.x + r * cos(t)
        val y = centre.y + r * sin(t)
        if (i == 0) moveTo(x, y) else lineTo(x, y)
    }
    close()
}

class Flower(val depth: Float, val petals: Int, val turn: Float) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density) =
        Outline.Generic(flower(Offset(size.width / 2, size.height / 2), size.minDimension / 2, depth, petals, turn))
}

@Composable
fun Scrubber(progress: () -> Float, playing: Boolean, modifier: Modifier = Modifier, onSeek: (Float) -> Unit, look: Bar? = null) {
    val b = look ?: Bar()
    val c = LocalColours.current
    val swell by animateFloatAsState(if (playing) 1f else 0f, spring(0.5f, 120f), label = "swell")
    val pulse = LocalPulse.current
    val flow = remember { floatArrayOf(-1f, 0f, 60f, 3f, 40f) }
    var drag by remember { mutableFloatStateOf(-1f) }
    val thumb by animateFloatAsState(if (drag >= 0) 1f else 0f, bouncy, label = "thumb")
    val seek by rememberUpdatedState(onSeek)
    val named = stringResource(R.string.position)
    Canvas(
        modifier.height(maxOf(44f, 24f * b.knob, 12f + 5f * b.thick + 14f * b.tall).dp).graphicsLayer().semantics { contentDescription = named; role = Role.Button }
            .pointerInput(Unit) { detectTapGestures { seek((it.x / size.width).coerceIn(0f, 1f)) } }
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragStart = { drag = (it.x / size.width).coerceIn(0f, 1f) }, onDragEnd = { seek(drag); drag = -1f }, onDragCancel = { drag = -1f },
                ) { ch, dx -> ch.consume(); drag = (drag + dx / size.width).coerceIn(0f, 1f) }
            },
    ) {
        val at = (if (drag >= 0) drag else progress()).coerceIn(0f, 1f)
        val pen = 5.dp.toPx() * b.thick
        val mid = size.height / 2
        val x0 = pen / 2
        val x1 = x0 + (size.width - pen) * at
        val time = pulse.floatValue
        val dt = if (flow[0] < 0f) 0f else (time - flow[0]).coerceIn(0f, 0.2f)
        flow[0] = time
        val follow = Store.look.value.sync
        val pace = if (follow) Tempo.pace else 60f
        val ease = if (flow[1] == 0f) 1f else (dt * 1.2f).coerceAtMost(1f)
        flow[2] += (pace - flow[2]) * ease
        flow[3] += ((if (follow) 1.2f + 6f * ((pace - 60f) / 110f).coerceIn(0f, 1.1f) else 3f) - flow[3]) * ease
        flow[4] += ((if (follow) 34f else 40f) - flow[4]) * ease
        flow[1] = (flow[1] + dt * flow[2] / 60f) % 1f
        val rise = flow[3].dp.toPx() * swell * (1 - thumb * 0.7f) * b.tall
        val long = flow[4].dp.toPx()
        val gap = pen * if (b.knob > 0.05f) 2.4f else 1.8f
        if (x1 + gap < size.width - pen / 2) drawLine(c.ink.copy(alpha = (0.2f * b.rest).coerceAtMost(1f)), Offset(x1 + gap, mid), Offset(size.width - pen / 2, mid), pen, StrokeCap.Round)
        val path = Path()
        var x = x0
        var begun = false
        while (x <= x1) {
            val fade = minOf(1f, (x - x0) / long, (x1 - x) / (long * 0.5f)).coerceAtLeast(0f)
            val y = mid + sin((x / long - flow[1]) * 2 * PI.toFloat()) * rise * fade
            if (begun) path.lineTo(x, y) else { path.moveTo(x, y); begun = true }
            x += 3f
        }
        val w = pen * (1.3f + thumb * 0.6f)
        val h = (20.dp.toPx() + 14.dp.toPx() * thumb) * b.knob
        val line = if (look == null || c.accent == c.second) androidx.compose.ui.graphics.SolidColor(c.accent) else Brush.horizontalGradient(listOf(c.accent, c.second), 0f, size.width)
        if (begun) clipRect(right = if (h > 1f) x1 - w / 2 else size.width) { drawPath(path, line, style = Stroke(pen, cap = StrokeCap.Round, join = StrokeJoin.Round)) }
        if (h > 1f) drawRoundRect(line, Offset(x1 - w / 2, mid - h / 2), Size(w, h), CornerRadius(w / 2))
    }
}

enum class Glyph { SONG, TYPE, BACK, NEXT, GEAR, DOWN, ERASE, DONE, RESET }

@Composable
fun GlyphIcon(glyph: Glyph, color: Color, size: Dp = 24.dp) = Canvas(Modifier.size(size)) { glyph(glyph, color) }

private fun DrawScope.solid(path: Path, color: Color, pen: Float) = drawIntoCanvas {
    it.nativeCanvas.drawPath(path.asAndroidPath(), android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
        this.color = color.toArgb(); style = android.graphics.Paint.Style.FILL_AND_STROKE; strokeWidth = pen; strokeJoin = android.graphics.Paint.Join.ROUND
    })
}

private fun DrawScope.glyph(g: Glyph, color: Color) {
    val u = size.minDimension
    val pen = Stroke(u / 10.5f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    fun line(x1: Float, y1: Float, x2: Float, y2: Float) = drawLine(color, Offset(u * x1, u * y1), Offset(u * x2, u * y2), pen.width, StrokeCap.Round)
    when (g) {
        Glyph.SONG -> { line(0.3f, 0.22f, 0.7f, 0.22f); drawLine(color, Offset(u * 0.2f, u * 0.5f), Offset(u * 0.8f, u * 0.5f), pen.width * 2.1f, StrokeCap.Round); line(0.36f, 0.78f, 0.64f, 0.78f) }
        Glyph.TYPE -> { line(0.2f, 0.22f, 0.8f, 0.22f); line(0.5f, 0.22f, 0.5f, 0.8f); line(0.2f, 0.22f, 0.2f, 0.32f); line(0.8f, 0.22f, 0.8f, 0.32f) }
        Glyph.BACK, Glyph.NEXT -> {
            val m = if (g == Glyph.NEXT) 1f else -1f
            val tri = Path().apply { moveTo(u * (0.5f - m * 0.24f), u * 0.27f); lineTo(u * (0.5f + m * 0.12f), u * 0.5f); lineTo(u * (0.5f - m * 0.24f), u * 0.73f); close() }
            solid(tri, color, pen.width)
            line(0.5f + m * 0.32f, 0.26f, 0.5f + m * 0.32f, 0.74f)
        }
        Glyph.GEAR -> { drawPath(flower(center, u * 0.42f, 0.16f, 8, 0f), color, style = pen); drawCircle(color, u * 0.12f, style = pen) }
        Glyph.RESET -> {
            drawArc(color, -55f, 290f, false, Offset(u * 0.16f, u * 0.16f), Size(u * 0.68f, u * 0.68f), style = pen)
            line(0.695f, 0.22f, 0.92f, 0.2f); line(0.695f, 0.22f, 0.74f, 0.44f)
        }
        Glyph.DOWN -> { line(0.26f, 0.4f, 0.5f, 0.63f); line(0.5f, 0.63f, 0.74f, 0.4f) }
        Glyph.DONE -> { line(0.22f, 0.53f, 0.42f, 0.72f); line(0.42f, 0.72f, 0.79f, 0.3f) }
        Glyph.ERASE -> {
            drawPath(Path().apply { moveTo(u * 0.34f, u * 0.24f); lineTo(u * 0.88f, u * 0.24f); lineTo(u * 0.88f, u * 0.76f); lineTo(u * 0.34f, u * 0.76f); lineTo(u * 0.1f, u * 0.5f); close() }, color, style = pen)
            line(0.48f, 0.4f, 0.68f, 0.6f); line(0.68f, 0.4f, 0.48f, 0.6f)
        }
    }
}

@Composable
internal fun PlayGlyph(t: Float, color: Color, side: Dp, full: Boolean = true) {
    Canvas(Modifier.size(side)) {
        val u = size.minDimension
        fun half(a: List<Offset>, b: List<Offset>) = Path().apply {
            a.indices.forEach { i ->
                val p = Offset(mix(a[i].x, b[i].x, t) * u, mix(a[i].y, b[i].y, t) * u)
                if (i == 0) moveTo(p.x, p.y) else lineTo(p.x, p.y)
            }
            close()
        }
        val one = half(listOf(Offset(.26f, .16f), Offset(.55f, .33f), Offset(.55f, .67f), Offset(.26f, .84f)), listOf(Offset(.22f, .16f), Offset(.36f, .16f), Offset(.36f, .84f), Offset(.22f, .84f)))
        val two = half(listOf(Offset(.55f, .33f), Offset(.84f, .5f), Offset(.84f, .5f), Offset(.55f, .67f)), listOf(Offset(.64f, .16f), Offset(.78f, .16f), Offset(.78f, .84f), Offset(.64f, .84f)))
        if (full) solid(Path().apply { addPath(one); addPath(two) }, color, u * 0.12f)
        else drawPath(Path.combine(androidx.compose.ui.graphics.PathOperation.Union, one, two), color, style = Stroke(u * 0.085f, join = StrokeJoin.Round))
    }
}

@Composable
fun RoundButton(glyph: Glyph, label: String, modifier: Modifier = Modifier, size: Dp = 52.dp, onClick: () -> Unit) {
    val c = LocalColours.current
    val hold = rememberHold()
    Box(
    modifier.press(0.94f, light = hold, onClick = onClick).size(size).ground(c.panel, size / 2, hold, c.accent, bare = true).semantics { role = Role.Button; contentDescription = label }, contentAlignment = Alignment.Center,
) { GlyphIcon(glyph, c.accent) }
}

@Composable
fun Fold(title: String, about: String = "", modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    val c = LocalColours.current
    var open by rememberSaveable { mutableStateOf(false) }
    val state = stringResource(if (open) R.string.expanded else R.string.collapsed)
    val t by animateFloatAsState(if (open) 1f else 0f, spring(0.75f, 420f), label = "fold")
    val hold = rememberHold()
    Column(modifier.fillMaxWidth().pushes().drawBehind { shade(30.dp.toPx()) }.clip(RoundedCornerShape(30.dp)).background(Color.White.copy(alpha = 0.055f))) {
        Row(
            Modifier.fillMaxWidth().press(1f, light = hold, boxed = true) { open = !open }.semantics { role = Role.Button; stateDescription = state }
                .heightIn(min = 68.dp).ground(c.panel, 30.dp, hold, c.accent, bare = true).padding(horizontal = 22.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Txt(title, Flex.text(18, 600, c.ink))
                if (about.isNotEmpty()) AnimatedVisibility(!open) { Txt(about, Flex.text(14, 450, c.muted)) }
            }
            Box(Modifier.graphicsLayer { rotationZ = 180f * t }) { GlyphIcon(Glyph.DOWN, c.muted) }
        }
        AnimatedVisibility(open, enter = expandVertically(spring(0.85f, 420f), Alignment.Top), exit = shrinkVertically(spring(1f, 520f), Alignment.Top)) {
            CompositionLocalProvider(LocalBoxed provides true) { Column(Modifier.graphicsLayer {
                val r = (1f - t).coerceIn(0f, 1f) * 14.dp.toPx()
                alpha = t.coerceIn(0f, 1f)
                renderEffect = if (r > 0.5f) androidx.compose.ui.graphics.BlurEffect(r, r) else null
            }.padding(start = 10.dp, end = 10.dp, bottom = 12.dp), Arrangement.spacedBy(8.dp), content = content) }
        }
    }
}

@Composable
fun Cap(text: String) = Txt(text, Flex.text(14, 600, LocalColours.current.muted), Modifier.padding(start = 14.dp, top = 8.dp))

@Composable
fun Side(scroll: androidx.compose.foundation.ScrollState = rememberScrollState(), content: @Composable () -> Unit) = Row(Modifier.horizontalScroll(scroll).padding(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) { content() }
