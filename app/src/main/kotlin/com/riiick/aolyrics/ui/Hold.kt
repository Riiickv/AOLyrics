package com.riiick.aolyrics.ui

import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import android.graphics.RuntimeShader
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

class Hold {
    val t = Animatable(0f)
    var at by mutableStateOf(Offset.Zero)
    internal var rect = Rect.Zero
}

@Composable fun rememberHold() = remember { Hold() }

fun Modifier.holds(hold: Hold, keeps: Boolean = false): Modifier = composed {
    val scope = rememberCoroutineScope()
    val field = LocalField.current
    pointerInput(hold) {
        awaitEachGesture {
            val down = awaitFirstDown(false, PointerEventPass.Initial)
            hold.at = down.position
            scope.launch { hold.t.animateTo(1f, tween(340, easing = FastOutSlowInEasing)) }
            var tapped = false
            while (true) {
                val change = awaitPointerEvent(PointerEventPass.Final).changes.firstOrNull { it.id == down.id } ?: break
                if (!change.pressed) { tapped = true; break }
                if (change.isConsumed && !keeps && (change.position - down.position).getDistance() > viewConfiguration.touchSlop) break
                hold.at = change.position
            }
            if (tapped && !hold.rect.isEmpty) field.knock(hold.rect.center, 26f, maxOf(hold.rect.width * 0.5f, 70 * density).coerceAtMost(170 * density))
            scope.launch {
                if (tapped && hold.t.value < 0.55f) hold.t.animateTo(0.55f, tween(90))
                hold.t.animateTo(0f, tween(440, easing = FastOutSlowInEasing))
            }
        }
    }
}

private const val CODE = """
uniform float2 size;
uniform float unit;
uniform float2 at;
uniform float t;
uniform float corner;
uniform float within;
uniform float around;
layout(color) uniform half4 light;
half4 main(float2 p) {
    float2 q = abs(p - size * 0.5) - (size * 0.5 - corner);
    float sd = length(max(q, 0.0)) + min(max(q.x, q.y), 0.0) - corner;
    float2 v = p - at;
    float l = length(v) / unit;
    float near = exp(-l * l / 2300.0);
    float wide = exp(-l * l / 9000.0);
    float in1 = 1.0 - smoothstep(-0.6 * unit, 0.4 * unit, sd);
    float cell = 4.4 * unit;
    float2 bent = p - v * 0.16 * near;
    float2 home = (floor(bent / cell) + 0.5) * cell;
    float2 w = home - at;
    float n = exp(-dot(w, w) / (unit * unit * 1700.0 * (0.35 + 0.65 * t)));
    float size1 = cell * 0.36 * sqrt(n);
    float grain = (1.0 - smoothstep(size1 - 0.4 * unit, size1 + 0.4 * unit, length(bent - home))) * smoothstep(0.02, 0.3, n);
    float inner = 0.2 * near + 0.05 * wide + 0.3 * grain * n + 0.22 * wide * exp(sd / (1.6 * unit));
    float outer = 0.3 * exp(-max(sd, 0.0) / (7.0 * unit)) * (0.2 + 0.8 * wide);
    float a = t * clamp(inner * in1 * within + outer * (1.0 - in1) * around, 0.0, 1.0);
    return half4(light.rgb * half(a), half(a));
}
"""

private val shader by lazy { RuntimeShader(CODE) }
private val brush by lazy { ShaderBrush(shader) }

fun DrawScope.heldLight(hold: Hold, size: Size, round: Float, light: Color, inside: Boolean = true, outside: Boolean = true, at: Offset = hold.at) {
    val t = hold.t.value
    if (t < 0.01f) return
    shader.setFloatUniform("size", size.width, size.height)
    shader.setFloatUniform("unit", density)
    shader.setFloatUniform("at", at.x, at.y)
    shader.setFloatUniform("t", t)
    shader.setFloatUniform("corner", round)
    shader.setFloatUniform("within", if (inside) 1f else 0f)
    shader.setFloatUniform("around", if (outside) 1f else 0f)
    shader.setColorUniform("light", light.toArgb())
    val out = if (outside) 30.dp.toPx() else 0f
    drawRect(brush, Offset(-out, -out), Size(size.width + out * 2, size.height + out * 2))
}

private val dark by lazy { android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply { color = android.graphics.Color.argb(238, 0, 0, 0) } }
private var soft = 0f

fun DrawScope.shade(round: Float) {
    val deep = minOf(9.dp.toPx(), size.minDimension / 5)
    if (soft != deep) { dark.maskFilter = android.graphics.BlurMaskFilter(deep, android.graphics.BlurMaskFilter.Blur.NORMAL); soft = deep }
    val r = (round - deep).coerceAtLeast(1f)
    drawIntoCanvas { it.nativeCanvas.drawRoundRect(deep, deep, size.width - deep, size.height - deep, r, r, dark) }
}

fun Modifier.ground(color: Color, radius: Dp, hold: Hold, accent: Color, bare: Boolean = false, inside: Boolean = true): Modifier = drawBehind {
    val t = hold.t.value
    val full = size.minDimension / 2
    val round = mix(radius.toPx().coerceAtMost(full), minOf(full, 40.dp.toPx()), t)
    val ink = if (bare) color.copy(alpha = color.alpha * t) else color
    if (!bare && color.alpha < 0.9f) shade(round)
    if (ink.alpha > 0f) drawRoundRect(ink, cornerRadius = CornerRadius(round))
    heldLight(hold, size, round, if (color.alpha > 0.9f && color.luminance() > 0.2f) Color.White else lerp(accent, Color.White, 0.25f), inside)
}
