package com.riiick.aolyrics.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.tween
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.riiick.aolyrics.core.Mood
import kotlin.math.PI
import kotlin.math.sin

@Composable
fun LitTxt(text: String, style: TextStyle, mood: Mood, modifier: Modifier = Modifier, align: Alignment = Alignment.CenterStart, each: Boolean = false) {
    if (!each) { Lit(text, style, mood, modifier, align, 0, 1500); return }
    Row(modifier) {
        text.forEachIndexed { i, c -> key(text.length - i) { Lit(c.toString(), style, mood, Modifier, Alignment.Center, (text.length - 1 - i) * 140, 1500) } }
    }
}

@Composable
private fun Lit(text: String, style: TextStyle, mood: Mood, modifier: Modifier, align: Alignment, wait: Int, long: Int) {
    val field = LocalField.current
    val place = remember { arrayOf(Offset.Zero) }
    val was = remember { arrayOf(text) }
    LaunchedEffect(text) {
        if (was[0] != text && text.isNotBlank()) {
            kotlinx.coroutines.delay(wait + 120L)
            field.knock(place[0] - field.origin, 16f, 300f)
        }
        was[0] = text
    }
    val light = remember(mood) { Brush.linearGradient(apart(mood).map { Color(it) }) }
    AnimatedContent(
        text, modifier.onGloballyPositioned { place[0] = it.positionInRoot() + Offset(it.size.width / 2f, it.size.height / 2f) },
        transitionSpec = { EnterTransition.None togetherWith ExitTransition.None using SizeTransform(clip = false) },
        contentAlignment = align, label = "lit",
    ) { now ->
        val p by transition.animateFloat({ if (targetState == EnterExitState.PostExit) tween(420, wait) else tween(long, wait + 120, LinearEasing) }, "come") {
            when (it) { EnterExitState.PreEnter -> 0f; EnterExitState.Visible -> 1f; EnterExitState.PostExit -> 2f }
        }
        val room = 18.dp
        Box {
            if (p > 0.01f && p < 0.99f) BasicText(
                now, Modifier.matchParentSize().graphicsLayer {
                    alpha = sin(p * PI.toFloat()) * 0.95f
                    val r = (5f + 7f * p) * density
                    renderEffect = BlurEffect(r, r, TileMode.Decal)
                    clip = false
                }, style.copy(brush = light, alpha = 1f), maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
            BasicText(
                now, Modifier.graphicsLayer {
                    if (p == 1f) return@graphicsLayer
                    compositingStrategy = CompositingStrategy.Offscreen
                    val gone = (p - 1f).coerceIn(0f, 1f)
                    val fresh = (1f - p / 0.7f).coerceIn(0f, 1f)
                    alpha = (1f - gone) * (1f - gone)
                    val r = (if (gone > 0f) 7f * gone else 4f * fresh) * density
                    if (r > 0.3f) renderEffect = BlurEffect(r, r, TileMode.Decal)
                    translationY = -5f * density * gone + 3f * density * fresh * fresh
                }.drawWithContent {
                    drawContent()
                    if (p < 1f) {
                        val soft = maxOf(size.width * 0.35f, room.toPx())
                        val front = -soft + (size.width + 2 * soft) * p
                        drawRect(Brush.horizontalGradient(listOf(Color.Black, Color.Transparent), front - soft / 2, front + soft / 2), blendMode = BlendMode.DstIn)
                    }
                }, style, maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
