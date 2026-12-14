package com.riiick.aolyrics.ui

import androidx.compose.ui.graphics.nativeCanvas

import androidx.compose.ui.graphics.drawscope.drawIntoCanvas

import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.findRootCoordinates
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.toArgb
import android.view.HapticFeedbackConstants
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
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
    internal var middle by mutableStateOf(false)
    fun show(keyboard: Boolean = false, what: @Composable () -> Unit) { keys = keyboard; middle = false; content = what; up = true }
    fun dialog(what: @Composable () -> Unit) { keys = false; middle = true; content = what; up = true }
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
    val asking = sheets.up && sheets.middle
    val halo = remember { androidx.compose.animation.core.Animatable(0f) }
    LaunchedEffect(asking) {
        if (asking) {
            halo.animateTo(1f, tween(380, easing = androidx.compose.animation.core.FastOutSlowInEasing)) { field.halo = value }
            halo.animateTo(0.45f, tween(900)) { field.halo = value }
        } else halo.animateTo(0f, tween(320)) { field.halo = value }
    }
    AnimatedVisibility(sheets.up, Modifier.fillMaxSize(), enter = fadeIn(tween(200)), exit = fadeOut(tween(260))) {
        Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = if (sheets.keys || sheets.middle) 0f else 0.3f)).pointerInput(Unit) { detectTapGestures { sheets.hide() } })
    }
    AnimatedVisibility(
        sheets.up && sheets.middle, Modifier.align(Alignment.Center),
        enter = fadeIn(tween(220)) + scaleIn(spring(0.72f, 420f), 0.86f), exit = fadeOut(tween(200)) + scaleOut(tween(200), 0.94f),
    ) {
        val round = 36.dp
        val card = lerp(Color(0xFF0C0D10), c.accent, 0.05f).toArgb()
        Column(
            Modifier.padding(horizontal = 26.dp).fillMaxWidth().onGloballyPositioned { field.haloAt = Rect(it.positionInRoot(), Size(it.size.width.toFloat(), it.size.height.toFloat())) }.pushes(round = round, reach = 90.dp, gain = 1.6f, alone = true).drawBehind {
                drawIntoCanvas { canvas ->
                    val shade = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply { color = android.graphics.Color.argb(230, 0, 0, 0); maskFilter = android.graphics.BlurMaskFilter(26.dp.toPx(), android.graphics.BlurMaskFilter.Blur.NORMAL) }
                    val out = 8.dp.toPx()
                    canvas.nativeCanvas.drawRoundRect(-out, -out, size.width + out, size.height + out, round.toPx() + out, round.toPx() + out, shade)
                    val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply { color = card; maskFilter = android.graphics.BlurMaskFilter(10.dp.toPx(), android.graphics.BlurMaskFilter.Blur.NORMAL) }
                    canvas.nativeCanvas.drawRoundRect(0f, 0f, size.width, size.height, round.toPx(), round.toPx(), paint)
                }
            }.pointerInput(Unit) { detectTapGestures { } }.padding(top = 26.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) { sheets.content?.invoke() }
    }
    AnimatedVisibility(
        sheets.up && !sheets.middle, Modifier.align(Alignment.BottomCenter),
        enter = slideInVertically(spring(if (sheets.keys) 0.9f else 0.82f, if (sheets.keys) 520f else 380f)) { it }, exit = slideOutVertically(tween(if (sheets.keys) 190 else 240)) { it },
    ) {
        DisposableEffect(Unit) { onDispose { field.lift = 0f } }
        var pull by remember { mutableFloatStateOf(0f) }
        val y by animateFloatAsState(pull, spring(0.8f, 600f), label = "pull")
        val top = 40.dp
        val rim = RoundedCornerShape(topStart = top, topEnd = top)
        val corner = LocalView.current.rootWindowInsets?.getRoundedCorner(android.view.RoundedCorner.POSITION_BOTTOM_LEFT)?.radius?.toFloat()?.takeIf { it > 0f } ?: (46 * density)
        Column(
            Modifier.graphicsLayer { translationY = y }.fillMaxWidth()
                .then(Modifier.onGloballyPositioned { field.lift = (it.findRootCoordinates().size.height - it.positionInRoot().y - corner).coerceAtLeast(0f) }.pushes(round = top, reach = 90.dp, gain = 1.6f).drawBehind {
                    drawIntoCanvas { canvas ->
                        val edge = 16.dp.toPx()
                        val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply { color = android.graphics.Color.BLACK; maskFilter = android.graphics.BlurMaskFilter(edge, android.graphics.BlurMaskFilter.Blur.NORMAL) }
                        canvas.nativeCanvas.drawRoundRect(-edge * 2, edge * 0.4f, size.width + edge * 2, size.height + 300.dp.toPx(), top.toPx(), top.toPx(), paint)
                    }
                })
                .pointerInput(Unit) { detectTapGestures { } }
                .pointerInput(Unit) {
                    detectVerticalDragGestures(onDragEnd = { if (pull > 90.dp.toPx()) sheets.hide(); pull = 0f }, onDragCancel = { pull = 0f }) { ch, dy -> ch.consume(); pull = (pull + dy).coerceAtLeast(0f) }
                }.navigationBarsPadding().padding(bottom = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (!sheets.keys) Box(Modifier.padding(top = 12.dp, bottom = 14.dp).size(36.dp, 4.dp).clip(RoundedCornerShape(2.dp)).background(Color.White.copy(alpha = 0.25f))) else Box(Modifier.height(14.dp))
            sheets.content?.invoke()
        }
    }
}

fun number(v: Float, decimals: Int): String {
    val p = 10.0.pow(decimals)
    val r = (v * p).roundToInt() / p
    return if (r == r.toLong().toDouble()) "${r.toLong()}" else String.format(Locale.ROOT, "%.${decimals}f", r).trimEnd('0')
}
