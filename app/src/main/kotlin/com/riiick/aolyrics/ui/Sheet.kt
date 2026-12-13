package com.riiick.aolyrics.ui

import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.findRootCoordinates
import androidx.compose.runtime.DisposableEffect
import android.view.HapticFeedbackConstants
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import java.util.Locale
import kotlin.math.pow
import kotlin.math.roundToInt

private val MELT = 24.dp

class Sheets {
    internal var content by mutableStateOf<(@Composable () -> Unit)?>(null)
    var up by mutableStateOf(false)
        internal set
    internal var keys by mutableStateOf(false)
    fun show(keyboard: Boolean = false, what: @Composable () -> Unit) { keys = keyboard; content = what; up = true }
    fun hide() { up = false }
}

val LocalSheets = staticCompositionLocalOf { Sheets() }

@Composable
fun BoxScope.SheetHost() {
    val sheets = LocalSheets.current
    val c = LocalColours.current
    val field = LocalField.current
    val density = LocalDensity.current.density
    BackHandler(sheets.up) { sheets.hide() }
    AnimatedVisibility(sheets.up, Modifier.fillMaxSize(), enter = fadeIn(tween(200)), exit = fadeOut(tween(260))) {
        Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = if (sheets.keys) 0f else 0.55f)).pointerInput(Unit) { detectTapGestures { sheets.hide() } })
    }
    AnimatedVisibility(
        sheets.up, Modifier.align(Alignment.BottomCenter),
        enter = slideInVertically(spring(if (sheets.keys) 0.9f else 0.82f, if (sheets.keys) 520f else 380f)) { it }, exit = slideOutVertically(tween(if (sheets.keys) 190 else 240)) { it },
    ) {
        DisposableEffect(Unit) { onDispose { field.lift = 0f } }
        var pull by remember { mutableFloatStateOf(0f) }
        val y by animateFloatAsState(pull, spring(0.8f, 600f), label = "pull")
        val top = 40.dp
        val rim = RoundedCornerShape(topStart = top, topEnd = top)
        Column(
            Modifier.graphicsLayer { translationY = y }.fillMaxWidth()
                .then(if (sheets.keys) Modifier.onGloballyPositioned { field.lift = (it.findRootCoordinates().size.height - it.positionInRoot().y - MELT.value * 0.7f * density).coerceAtLeast(0f) }.pushes(reach = 90.dp, gain = 1.6f).drawBehind {
                    val fade = MELT.toPx()
                    drawRect(Brush.verticalGradient(0f to Color.Transparent, 0.55f to Color.Black.copy(alpha = 0.7f), 1f to Color.Black, startY = 0f, endY = fade), size = Size(size.width, fade))
                    drawRect(Color.Black, Offset(0f, fade - 1f), Size(size.width, size.height * 2))
                } else Modifier.clip(rim).background(lerp(Color(0xFF131313), c.accent, 0.06f)))
                .pointerInput(Unit) { detectTapGestures { } }
                .pointerInput(Unit) {
                    detectVerticalDragGestures(onDragEnd = { if (pull > 90.dp.toPx()) sheets.hide(); pull = 0f }, onDragCancel = { pull = 0f }) { ch, dy -> ch.consume(); pull = (pull + dy).coerceAtLeast(0f) }
                }.navigationBarsPadding().padding(bottom = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (!sheets.keys) Box(Modifier.padding(top = 12.dp, bottom = 14.dp).size(36.dp, 4.dp).clip(RoundedCornerShape(2.dp)).background(Color.White.copy(alpha = 0.25f)))
            sheets.content?.invoke()
        }
    }
}

fun number(v: Float, decimals: Int): String {
    val p = 10.0.pow(decimals)
    val r = (v * p).roundToInt() / p
    return if (r == r.toLong().toDouble()) "${r.toLong()}" else String.format(Locale.ROOT, "%.${decimals}f", r).trimEnd('0')
}
