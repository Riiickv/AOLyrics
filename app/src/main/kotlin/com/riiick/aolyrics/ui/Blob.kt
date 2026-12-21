package com.riiick.aolyrics.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.graphics.shapes.Morph
import androidx.graphics.shapes.RoundedPolygon
import kotlinx.coroutines.launch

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
    halo: Float = 0f, turn: () -> Float = { 0f }, swell: () -> Float = { 0f },  mix: () -> Float = { 0f }, lean: Float = 0f, wide: Float = 1f, onClick: () -> Unit, content: @Composable () -> Unit,
) {
    val source = remember { MutableInteractionSource() }
    val t = touch(source)
    val morph = remember(rest, held) { Morph(rest, held) }
    Box(
        modifier.press(1f, source, onClick = onClick).size(size * wide, size).semantics { role = Role.Button; contentDescription = label }.drawBehind {
            val s = this.size.height
            val glow = halo * (0.55f + 0.9f * swell()) + 0.5f * t.value
            if (glow > 0.01f) {
                val r = s * (0.78f + 0.3f * swell())
                drawCircle(Brush.radialGradient(0f to from.copy(alpha = (0.55f * glow).coerceAtMost(0.8f)), 0.55f to to.copy(alpha = (0.22f * glow).coerceAtMost(0.5f)), 1f to Color.Transparent, center = center, radius = r), r)
            }
            val side = s * (1f + 0.08f * t.value + 0.09f * swell())
            val path = morph.toPath((mix() * (1f - t.value) + (1f - mix()) * t.value).coerceIn(0f, 1f))
            path.transform(Matrix().apply { translate(center.x, center.y); rotateZ(turn() + t.value * 30f); scale(side, side); translate(-0.5f, -0.5f) })
            if (wide != 1f) path.transform(Matrix().apply { translate(center.x, 0f); scale(wide, 1f); translate(-center.x, 0f) })
            drawPath(path, Brush.linearGradient(listOf(from, to), Offset(0f, 0f), Offset(s * wide, s)))
        },
        contentAlignment = Alignment.Center,
    ) { Box(Modifier.graphicsLayer { translationX = lean * t.value * 7.dp.toPx() }) { content() } }
}
