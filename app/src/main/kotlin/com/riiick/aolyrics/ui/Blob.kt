package com.riiick.aolyrics.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.graphics.shapes.Morph
import androidx.graphics.shapes.RoundedPolygon
import com.riiick.aolyrics.core.Ear
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.sin

@Composable
fun touch(source: InteractionSource): Animatable<Float, AnimationVector1D> {
    val t = remember { Animatable(0f) }
    LaunchedEffect(source) {
        source.interactions.collect {
            when (it) {
                is PressInteraction.Press -> launch { t.animateTo(1f, spring(0.7f, 1_500f)) }
                is PressInteraction.Release, is PressInteraction.Cancel -> launch { t.animateTo(1f, tween(60)); t.animateTo(0f, spring(0.6f, 340f)) }
            }
        }
    }
    return t
}

@Composable
fun Blob(
    label: String, rest: RoundedPolygon, held: RoundedPolygon, size: Dp, from: Color, to: Color, modifier: Modifier = Modifier,
    halo: Float = 0f, turn: () -> Float = { 0f }, swell: () -> Float = { 0f },  mix: () -> Float = { 0f }, lean: Float = 0f, onClick: () -> Unit, content: @Composable () -> Unit,
) {
    val source = remember { MutableInteractionSource() }
    val t = touch(source)
    val morph = remember(rest, held) { Morph(rest, held) }
    Box(
        modifier.press(1f, source, onClick = onClick).size(size).semantics { role = Role.Button; contentDescription = label }.drawBehind {
            val s = this.size.minDimension
            val glow = halo * (0.55f + 0.9f * swell()) + 0.5f * t.value
            if (glow > 0.01f) {
                val r = s * (0.78f + 0.3f * swell())
                drawCircle(Brush.radialGradient(0f to from.copy(alpha = (0.55f * glow).coerceAtMost(0.8f)), 0.55f to to.copy(alpha = (0.22f * glow).coerceAtMost(0.5f)), 1f to Color.Transparent, center = center, radius = r), r)
            }
            val side = s * (1f + 0.08f * t.value + 0.09f * swell())
            val path = morph.toPath((mix() * (1f - t.value) + (1f - mix()) * t.value).coerceIn(0f, 1f))
            path.transform(Matrix().apply { translate(center.x, center.y); rotateZ(turn() + t.value * 30f); scale(side, side); translate(-0.5f, -0.5f) })
            drawPath(path, Brush.linearGradient(listOf(from, to), Offset(0f, 0f), Offset(s, s)))
        },
        contentAlignment = Alignment.Center,
    ) { Box(Modifier.graphicsLayer { translationX = lean * t.value * 7.dp.toPx() }) { content() } }
}

@Composable
fun DotBar(progress: () -> Float, playing: Boolean, lock: Boolean, modifier: Modifier, onSeek: (Float) -> Unit) {
    val c = LocalColours.current
    val pulse = LocalPulse.current
    val awake by animateFloatAsState(if (playing) 1f else 0f, spring(1f, 60f), label = "awake")
    var drag by remember { mutableFloatStateOf(-1f) }
    val held by animateFloatAsState(if (drag >= 0) 1f else 0f, spring(0.7f, 500f), label = "held")
    val seek by rememberUpdatedState(onSeek)
    Canvas(
        modifier.height(46.dp).graphicsLayer().semantics { contentDescription = "Position" }
            .pointerInput(Unit) { detectTapGestures { seek((it.x / size.width).coerceIn(0f, 1f)) } }
            .pointerInput(Unit) {
                detectHorizontalDragGestures(onDragStart = { drag = (it.x / size.width).coerceIn(0f, 1f) }, onDragEnd = { seek(drag); drag = -1f }, onDragCancel = { drag = -1f }) { ch, dx ->
                    ch.consume(); drag = (drag + dx / size.width).coerceIn(0f, 1f)
                }
            },
    ) {
        val at = (if (drag >= 0) drag else progress()).coerceIn(0f, 1f) * size.width
        val cell = 6.6.dp.toPx()
        val n = (size.width / cell).toInt().coerceAtLeast(2)
        val step = size.width / n
        val mid = size.height / 2
        val time = pulse.floatValue
        val beat = if (Ear.hears) Ear.low else 0.35f
        val dim = if (lock) 0.6f else 1f
        for (i in 0 until n) {
            val x = (i + 0.5f) * step
            val past = ((at - x) / step + 0.5f).coerceIn(0f, 1f)
            val near = exp(-((x - at) / (step * 4.5f)).let { it * it })
            val wave = 0.5f + 0.5f * sin(i * 0.42f - time * 2.4f) * sin(i * 0.17f + time * 1.1f)
            val tall = past * (0.35f + awake * (0.5f + 1.3f * wave * (0.45f + 0.9f * beat))) + near * (0.9f + 1.2f * held + 0.7f * awake * beat)
            val lit = lerp(c.accent, c.second, x / size.width)
            for (row in -2..2) {
                val r = (tall + 0.55f - abs(row) * 0.85f).coerceIn(0f, 1f)
                if (row != 0 && r < 0.05f) continue
                val size1 = if (row == 0) 1.1.dp.toPx() + (past * 0.9f + near * 1.1f) * 1.dp.toPx() else r * 2.2.dp.toPx()
                val light = maxOf(past, near)
                drawCircle(if (light > 0.02f) lerp(Color(0xFF4A4A4A), lit, light) else Color(0xFF4A4A4A), size1, Offset(x, mid + row * step), alpha = dim * if (row == 0) 1f else 0.35f + 0.65f * r)
            }
        }
    }
}
