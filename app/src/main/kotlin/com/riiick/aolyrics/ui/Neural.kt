package com.riiick.aolyrics.ui

import androidx.compose.ui.res.stringResource
import com.riiick.aolyrics.R
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.riiick.aolyrics.core.Bar
import com.riiick.aolyrics.core.Ear
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.drawscope.DrawScope
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

@Composable
fun LightButton(label: String, modifier: Modifier, ground: Color? = null, onHold: (() -> Unit)? = null, onClick: () -> Unit, content: @Composable (held: () -> Float) -> Unit) {
    val c = LocalColours.current
    val hold = rememberHold()
    Box(
        modifier.press(0.97f, light = hold, onHold = onHold, onClick = onClick).semantics { role = Role.Button; contentDescription = label }
            .ground(ground ?: c.panel, 60.dp, hold, c.accent, bare = ground == null),
        contentAlignment = Alignment.Center,
    ) { content { hold.t.value } }
}

@Composable
fun LightBar(progress: () -> Float, playing: Boolean, lock: Boolean, modifier: Modifier, onSeek: (Float) -> Unit, look: Bar? = null, dust: Boolean = false) {
    val b = look ?: Bar()
    val c = LocalColours.current
    val pulse = LocalPulse.current
    var drag by remember { mutableFloatStateOf(-1f) }
    val held by animateFloatAsState(if (drag >= 0) 1f else 0f, spring(0.8f, 500f), label = "held")
    val awake by animateFloatAsState(if (playing) 1f else 0.35f, tween(600), label = "awake")
    val seek by rememberUpdatedState(onSeek)
    val named = stringResource(R.string.position)
    Canvas(
        modifier.height(if (dust) maxOf(46f, 40f * b.tall).dp else 40.dp).graphicsLayer().semantics { contentDescription = named }
            .pointerInput(Unit) { detectTapGestures { seek((it.x / size.width).coerceIn(0f, 1f)) } }
            .pointerInput(Unit) {
                detectHorizontalDragGestures(onDragStart = { drag = (it.x / size.width).coerceIn(0f, 1f) }, onDragEnd = { seek(drag); drag = -1f }, onDragCancel = { drag = -1f }) { ch, dx ->
                    ch.consume(); drag = (drag + dx / size.width).coerceIn(0f, 1f)
                }
            },
    ) {
        pulse.floatValue
        val pen = (2.5f + 1.5f * held).dp.toPx() * b.thick
        val mid = size.height / 2
        val x = pen + (size.width - 2 * pen) * (if (drag >= 0) drag else progress()).coerceIn(0f, 1f)
        val beat = if (Ear.hears) Ear.low else 0.3f
        val dim = if (lock) 0.6f else 1f
        val dot = (4.2f + 2.4f * held).dp.toPx() * b.knob
        val round = Path().apply { if (dot > 1f) addOval(Rect(Offset(x, mid), dot - 0.5f)) }
        clipPath(round, ClipOp.Difference) { drawLine(c.ink.copy(alpha = (0.16f * dim * b.rest).coerceAtMost(1f)), Offset(x, mid), Offset(size.width - pen / 2, mid), pen, StrokeCap.Round) }
        val line = if (look == null && !dust || c.accent == c.second) androidx.compose.ui.graphics.SolidColor(c.accent) else Brush.horizontalGradient(listOf(c.accent, c.second), 0f, size.width)
        val tip = if (look == null && !dust) c.accent else androidx.compose.ui.graphics.lerp(c.accent, c.second, (x / size.width).coerceIn(0f, 1f))
        for (i in 4 downTo 1) drawLine(line, Offset(pen / 2, mid), Offset(x, mid), pen + i * (3f + 2.5f * beat).dp.toPx(), StrokeCap.Round, alpha = (0.09f * awake * dim * b.glow).coerceAtMost(1f))
        clipPath(round, ClipOp.Difference) { drawLine(line, Offset(pen / 2, mid), Offset(x, mid), pen, StrokeCap.Round, alpha = dim) }
        if (dust) dust(x, mid, pulse.floatValue, awake, held, beat, dim, b, c.accent, c.second)
        val r = (13f + 9f * beat + 9f * held).dp.toPx()
        drawCircle(Brush.radialGradient(listOf(tip.copy(alpha = (0.6f * awake * dim * b.glow).coerceAtMost(1f)), tip.copy(alpha = (0.22f * awake * dim * b.glow).coerceAtMost(1f)), Color.Transparent), Offset(x, mid), r), r, Offset(x, mid))
        if (dot > 1f) drawCircle(tip, dot, Offset(x, mid), alpha = if (lock) 0.75f else 1f)
    }
}

private val grain = Random(7).let { r -> FloatArray(4 * 420) { r.nextFloat() } }

private fun DrawScope.dust(x: Float, mid: Float, time: Float, awake: Float, held: Float, beat: Float, dim: Float, b: Bar, from: Color, to: Color) {
    val u = 1.dp.toPx()
    val up = ((awake - 0.35f) / 0.65f).coerceIn(0f, 1f)
    fun tone(px: Float) = lerp(from, to, (px / size.width).coerceIn(0f, 1f))
    fun speck(px: Float, py: Float, r: Float, alpha: Float, white: Float = 0f) {
        if (px > 0f && px < size.width && alpha > 0.02f) drawCircle(lerp(tone(px), Color.White, white), r * u * b.thick.coerceIn(0.6f, 2f), Offset(px, py), alpha = (alpha * dim).coerceIn(0f, 1f))
    }
    val calm = 60 * u
    for (i in 0 until 110) {
        val a = grain[4 * i]; val v = grain[4 * i + 1] + grain[4 * i + 2] - 1; val s = grain[4 * i + 3]
        val px = (a * 1.0f + time * (0.006f + 0.014f * s)).mod(1f) * size.width
        if (px > x) continue
        val wave = 0.5f + 0.5f * sin(px / calm * 2 * PI.toFloat() - time * 1.7f)
        val tall = (2f + (3.6f * wave + 2.6f * beat) * up) * b.tall
        speck(px, mid + v * tall * u, 0.5f + 0.4f * s, (0.4f + 0.4f * wave) * (px / (10 * u)).coerceAtMost(1f))
    }
    for (i in 110 until 390) {
        val a = grain[4 * i]; val v = grain[4 * i + 1] + grain[4 * i + 2] - 1; val s = grain[4 * i + 3]
        val q = (a + time * (0.05f + 0.08f * s)).mod(1f)
        val d = -92f + 150f * q
        val near = exp(-(d / if (d < 0) 44f else 26f).let { it * it })
        val tall = (1.6f + near * (4f + (7.5f + 6f * beat) * up + 5f * held)) * b.tall
        val sway = sin(time * (1.1f + 1.4f * s) + a * 40f) * near * (0.6f + up) * b.tall
        speck(x + d * u, mid + (v * tall + sway) * u, 0.6f + 0.8f * s * (0.4f + 0.6f * near), (0.25f + 0.75f * near) * (1f - 0.45f * abs(v)) * sin(PI.toFloat() * q) * (0.75f + 0.25f * sin(time * (3f + 4f * s) + i)), 0.35f * near * s)
    }
    for (i in 390 until 420) {
        val a = grain[4 * i]; val s = grain[4 * i + 3]
        val age = (a + time * (0.35f + 0.4f * s)).mod(1f)
        val turn = (grain[4 * i + 1] - 0.5f) * 2.1f
        val far = (6f + age * (22f + 26f * s) * (0.6f + 0.6f * beat))
        speck(x + cos(turn) * far * u, mid + sin(turn) * far * 0.6f * b.tall * u, 0.9f * (1f - 0.6f * age), (1f - age) * (1f - age) * up * (0.35f + 0.65f * beat), 0.5f)
    }
}

@Composable
fun ThinIcon(glyph: Glyph, color: Color, side: Dp) = Canvas(Modifier.size(side)) {
    val u = size.minDimension
    val pen = Stroke(u * 0.072f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    fun line(x1: Float, y1: Float, x2: Float, y2: Float) = drawLine(color, Offset(u * x1, u * y1), Offset(u * x2, u * y2), pen.width, StrokeCap.Round)
    when (glyph) {
        Glyph.BACK, Glyph.NEXT -> {
            val m = if (glyph == Glyph.NEXT) 1f else -1f
            drawPath(Path().apply { moveTo(u * (0.5f - m * 0.28f), u * 0.24f); lineTo(u * (0.5f + m * 0.14f), u * 0.5f); lineTo(u * (0.5f - m * 0.28f), u * 0.76f); close() }, color, style = pen)
            line(0.5f + m * 0.32f, 0.24f, 0.5f + m * 0.32f, 0.76f)
        }
        Glyph.ERASE -> {
            drawPath(Path().apply { moveTo(u * 0.34f, u * 0.24f); lineTo(u * 0.88f, u * 0.24f); lineTo(u * 0.88f, u * 0.76f); lineTo(u * 0.34f, u * 0.76f); lineTo(u * 0.1f, u * 0.5f); close() }, color, style = pen)
            line(0.49f, 0.41f, 0.67f, 0.59f); line(0.67f, 0.41f, 0.49f, 0.59f)
        }
        else -> { line(0.2f, 0.53f, 0.41f, 0.73f); line(0.41f, 0.73f, 0.8f, 0.29f) }
    }
}
