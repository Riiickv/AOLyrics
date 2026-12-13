package com.riiick.aolyrics.ui

import androidx.compose.ui.unit.dp
import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp

private const val CODE = """
uniform shader content;
uniform float2 size;
uniform float2 way;
uniform float top;
uniform float gone;
uniform float bottom;
uniform float radius;
uniform float fade;
half4 main(float2 p) {
    float k = clamp(max(top > 0.0 ? 1.0 - (p.y - gone) / (top - gone) : 0.0, bottom > 0.0 ? 1.0 - (size.y - p.y) / bottom : 0.0), 0.0, 1.0);
    if (k <= 0.0) return content.eval(p);
    float r = radius * k;
    half4 sum = half4(0.0);
    float all = 0.0;
    for (int i = -6; i <= 6; i++) {
        float t = float(i) / 6.0;
        float w = exp(-3.0 * t * t);
        sum += content.eval(p + way * t * r) * half(w);
        all += w;
    }
    half4 c = sum / half(all);
    return c * half(1.0 - fade * smoothstep(0.35, 1.0, k));
}
"""

fun Modifier.meltEdges(top: Dp, bottom: Dp,  gone: Dp = 0.dp): Modifier = composed {
    val across = remember { RuntimeShader(CODE) }
    val down = remember { RuntimeShader(CODE) }
    graphicsLayer {
        if (size.width < 1f || size.height < 1f) return@graphicsLayer
        listOf(across, down).forEachIndexed { i, s ->
            s.setFloatUniform("size", size.width, size.height)
            s.setFloatUniform("way", if (i == 0) 1f else 0f, if (i == 0) 0f else 1f)
            s.setFloatUniform("top", top.toPx())
            s.setFloatUniform("gone", gone.toPx())
            s.setFloatUniform("bottom", bottom.toPx())
            s.setFloatUniform("radius", 16f * density)
            s.setFloatUniform("fade", i.toFloat())
        }
        renderEffect = RenderEffect.createChainEffect(RenderEffect.createRuntimeShaderEffect(down, "content"), RenderEffect.createRuntimeShaderEffect(across, "content")).asComposeRenderEffect()
        clip = true
    }
}
