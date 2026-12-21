package com.riiick.aolyrics.ui

import com.riiick.aolyrics.R
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.Canvas
import android.view.HapticFeedbackConstants
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

@Composable
fun NumberPad(label: String, value: Float, range: ClosedFloatingPointRange<Float>, unit: String, decimals: Int, done: (Float) -> Unit) {
    val c = LocalColours.current
    val view = LocalView.current
    val start = remember { number(value, maxOf(decimals, 2)) }
    var typed by remember { mutableStateOf(start) }
    var fresh by remember { mutableStateOf(true) }
    val typedValue = typed.toFloatOrNull()
    val wrong = !fresh && typedValue != null && (typedValue > range.endInclusive || typedValue < minOf(range.start, 0f))
    fun key(k: Char) {
        val minus = typed.startsWith("-")
        typed = when {
            k == '-' -> if (minus) typed.drop(1) else "-$typed"
            k == '<' -> if (fresh) "" else typed.dropLast(1)
            k == '.' && '.' in typed && !fresh -> typed
            fresh -> if (k == '.') "0." else "$k"
            typed.length >= 7 -> typed
            else -> typed + k
        }
        if (k != '-') fresh = false
    }
    fun confirm() {
        if (typedValue == null || typedValue in range) { done(typedValue ?: value); return }
        view.performHapticFeedback(HapticFeedbackConstants.REJECT)
        typed = number(typedValue.coerceIn(range), maxOf(decimals, 2))
        fresh = true
    }
    val red = Color(0xFFFF8A80)
    Column(Modifier.padding(horizontal = 12.dp).padding(top = 26.dp), Arrangement.spacedBy(8.dp)) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp).padding(bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Txt(label, Flex.text(22, 340, c.ink))
                Txt("${number(range.start, decimals)} – ${number(range.endInclusive, decimals)}", Flex.text(14, 450, if (wrong) red else c.muted))
            }
            val ink by animateColorAsState(if (wrong) red else if (fresh || typed.isEmpty()) c.ink.copy(alpha = 0.5f) else c.ink, tween(160), label = "ink")
            val shown = typed.ifEmpty { "0" }
            repeat(8) { i ->
                AnimatedContent(
                    shown.getOrNull(i),
                    transitionSpec = { (fadeIn(tween(140)) + scaleIn(tween(180), 0.75f)) togetherWith fadeOut(tween(90)) using SizeTransform(clip = false) { _, _ -> tween(160) } },
                    label = "digit",
                ) { d -> if (d != null) Txt(if (d == '-') "−" else "$d", Flex.text(50, 300, ink)) }
            }
            if (unit.isNotEmpty()) Txt(unit, Flex.text(24, 320, c.muted), Modifier.padding(start = 3.dp, top = 10.dp))
        }
        listOf("123", "456", "789", ".0<").forEach { row ->
            Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) {
                row.forEach { k -> Key(k, onHold = if (k == '<') ({ typed = ""; fresh = false }) else null) { key(k) } }
            }
        }
        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) {
            if (range.start < 0) Key('-') { key('-') }
            Key('=', 2f) { confirm() }
        }
    }
}

@Composable
private fun RowScope.Key(k: Char, share: Float = 1f, onHold: (() -> Unit)? = null, onClick: () -> Unit) {
    val c = LocalColours.current
    val enter = k == '='
    val name = when (k) { '<' -> stringResource(R.string.delete); '-' -> stringResource(R.string.minus); '.' -> stringResource(R.string.decimal); '=' -> stringResource(R.string.done); else -> "$k" }
    LightButton(name, Modifier.weight(share).height(58.dp), if (enter) c.accent else c.panel, onHold, onClick) { held ->
        val ink = if (enter) c.onAccent else c.ink
        Box(Modifier.graphicsLayer { val s = 1f + 0.16f * held(); scaleX = s; scaleY = s }) {
            when (k) {
                '<' -> ThinIcon(Glyph.ERASE, ink, 27.dp)
                '=' -> ThinIcon(Glyph.DONE, ink, 28.dp)
                else -> Txt(if (k == '-') "−" else "$k", Flex.text(28, 380, ink), align = TextAlign.Center)
            }
        }
    }
}
