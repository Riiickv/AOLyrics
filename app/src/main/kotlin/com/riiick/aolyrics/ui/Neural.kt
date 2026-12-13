package com.riiick.aolyrics.ui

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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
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
import com.riiick.aolyrics.core.Ear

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
fun LightBar(progress: () -> Float, playing: Boolean, lock: Boolean, modifier: Modifier, onSeek: (Float) -> Unit) {
    val c = LocalColours.current
    val pulse = LocalPulse.current
    var drag by remember { mutableFloatStateOf(-1f) }
    val held by animateFloatAsState(if (drag >= 0) 1f else 0f, spring(0.8f, 500f), label = "held")
    val awake by animateFloatAsState(if (playing) 1f else 0.35f, tween(600), label = "awake")
    val seek by rememberUpdatedState(onSeek)
    Canvas(
        modifier.height(40.dp).graphicsLayer().semantics { contentDescription = "Position" }
            .pointerInput(Unit) { detectTapGestures { seek((it.x / size.width).coerceIn(0f, 1f)) } }
            .pointerInput(Unit) {
                detectHorizontalDragGestures(onDragStart = { drag = (it.x / size.width).coerceIn(0f, 1f) }, onDragEnd = { seek(drag); drag = -1f }, onDragCancel = { drag = -1f }) { ch, dx ->
                    ch.consume(); drag = (drag + dx / size.width).coerceIn(0f, 1f)
                }
            },
    ) {
        pulse.floatValue
        val pen = (2.5f + 1.5f * held).dp.toPx()
        val mid = size.height / 2
        val x = pen + (size.width - 2 * pen) * (if (drag >= 0) drag else progress()).coerceIn(0f, 1f)
        val beat = if (Ear.hears) Ear.low else 0.3f
        val dim = if (lock) 0.6f else 1f
        drawLine(c.ink.copy(alpha = 0.16f * dim), Offset(x, mid), Offset(size.width - pen / 2, mid), pen, StrokeCap.Round)
        val line = c.accent
        for (i in 4 downTo 1) drawLine(line, Offset(pen / 2, mid), Offset(x, mid), pen + i * (3f + 2.5f * beat).dp.toPx(), StrokeCap.Round, alpha = 0.09f * awake * dim)
        drawLine(line, Offset(pen / 2, mid), Offset(x, mid), pen, StrokeCap.Round, alpha = dim)
        val r = (13f + 9f * beat + 9f * held).dp.toPx()
        drawCircle(Brush.radialGradient(listOf(c.accent.copy(alpha = 0.6f * awake * dim), c.accent.copy(alpha = 0.22f * awake * dim), Color.Transparent), Offset(x, mid), r), r, Offset(x, mid))
        drawCircle(c.accent, (4.2f + 2.4f * held).dp.toPx(), Offset(x, mid), alpha = if (lock) 0.75f else 1f)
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
        Glyph.LOCK -> {
            drawRoundRect(color, Offset(u * 0.22f, u * 0.44f), Size(u * 0.56f, u * 0.4f), CornerRadius(u * 0.11f), style = pen)
            drawPath(Path().apply { moveTo(u * 0.34f, u * 0.44f); lineTo(u * 0.34f, u * 0.32f); cubicTo(u * 0.34f, u * 0.11f, u * 0.66f, u * 0.11f, u * 0.66f, u * 0.32f); lineTo(u * 0.66f, u * 0.44f) }, color, style = pen)
        }
        Glyph.ERASE -> {
            drawPath(Path().apply { moveTo(u * 0.34f, u * 0.24f); lineTo(u * 0.88f, u * 0.24f); lineTo(u * 0.88f, u * 0.76f); lineTo(u * 0.34f, u * 0.76f); lineTo(u * 0.1f, u * 0.5f); close() }, color, style = pen)
            line(0.49f, 0.41f, 0.67f, 0.59f); line(0.67f, 0.41f, 0.49f, 0.59f)
        }
        else -> { line(0.2f, 0.53f, 0.41f, 0.73f); line(0.41f, 0.73f, 0.8f, 0.29f) }
    }
}
