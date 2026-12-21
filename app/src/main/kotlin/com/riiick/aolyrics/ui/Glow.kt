package com.riiick.aolyrics.ui

import android.graphics.RuntimeShader
import android.os.SystemClock
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.toSize
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.riiick.aolyrics.core.Ear
import com.riiick.aolyrics.core.Mood
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

val LocalPulse = compositionLocalOf { mutableFloatStateOf(40f) }

@Composable
fun Pulse(on: Boolean, fast: Boolean = false) {
    val pulse = LocalPulse.current
    val pace = LocalPace.current
    LaunchedEffect(on, fast, pulse, pace) {
        var last = SystemClock.uptimeMillis()
        while (on) {
            if (!fast) delay(20)
            pace.next()
            val now = SystemClock.uptimeMillis()
            pulse.floatValue += (now - last).coerceAtMost(100) / 1000f
            last = now
        }
    }
}

@Composable
fun Hearing(on: Boolean) {
    val context = LocalContext.current
    val owner = LocalLifecycleOwner.current
    LaunchedEffect(on, owner) { if (on && Ear.allowed(context)) owner.repeatOnLifecycle(Lifecycle.State.STARTED) { Ear.listen() } }
}

@Composable
fun Thumping(on: Boolean) {
    val context = LocalContext.current.applicationContext
    val owner = LocalLifecycleOwner.current
    LaunchedEffect(on, owner) { if (on) owner.repeatOnLifecycle(Lifecycle.State.RESUMED) { com.riiick.aolyrics.core.Thump.play(context) } }
}

private const val CODE = """
uniform float2 size;
uniform float cell;
uniform float unit;
uniform float edge;
uniform float pool;
uniform float aura;
uniform float power;
uniform float faint;
uniform float beat;
uniform float flow;
uniform float3 amp;
uniform float3 voice;
uniform float3 broad;
uniform float foot;
uniform float bend;
uniform float head;
uniform float halo;
uniform float4 haloAt;
uniform float raise;
uniform float2 headAt;
uniform float2 spot[3];
uniform float2 base[3];
layout(color) uniform half4 a;
layout(color) uniform half4 b;
layout(color) uniform half4 c;

float hash(float2 p) { return fract(52.9829189 * fract(dot(p, float2(0.06711056, 0.00583715)))); }

float fall(float d, float near, float far, float deep) {
    float x = max(d, 0.0) / near;
    float y = clamp(d / far, 0.0, 1.0);
    float end = 1.0 - y * y;
    float z = max(d, 0.0) / deep;
    return 0.5 * end * end * end / pow(1.0 + x * x, 1.15) + 0.6 * exp(-2.0 * z * z);
}

float3 light(float2 p) {

    float2 q = p / unit;
    float swell = 1.0 + 0.22 * sin(q.x * 0.009 + q.y * 0.008 - flow * 0.55 + 1.2 * sin(q.y * 0.005 - q.x * 0.006 + flow * 0.23));
    float3 l;
    float2 at = voice.x + voice.y > 1.0 ? voice.xy : float2(size.x * 0.5, size.y * 0.45);
    for (int i = 0; i < 3; i++) {

        float near = unit * (11.0 + 6.0 * broad[i]) * (1.0 + 0.7 * beat);
        float far = size.x * (0.28 - 0.06 * faint);
        float deep = size.x * 0.10 * (1.0 - 0.22 * faint) * broad[i] * (1.0 + 0.30 * beat);
        float rim = fall(p.x, near, far, deep) + fall(size.x - p.x, near, far, deep) + fall(p.y, near, far, deep) + fall(foot - p.y, near, far, deep);
        float2 v = (p - spot[i]) / (size.x * 0.52 * broad[i]);
        float g = amp[i] * exp(-2.0 * dot(v, v));
        float2 w = float2((p.x - base[i].x) / (size.x * 0.40), (p.y - foot - 12.0 * unit) / base[i].y);
        l[i] = edge * 0.62 * swell * rim * (0.002 * (1.0 - faint) + g) + pool * 0.70 * exp(-2.0 * dot(w, w));
        float2 r = (p - at - unit * 46.0 * float2(sin(flow * 0.31 + float(i) * 2.1), cos(flow * 0.27 + float(i) * 1.7))) / (float2(size.x * 0.34, unit * 120.0) * broad[i]);
        l[i] += aura * 0.34 * amp[i] * exp(-2.0 * dot(r, r));
    }
    l *= power * 0.8;
    float2 hq = max(max(haloAt.xy - p, p - haloAt.zw), 0.0);
    l += halo * 0.5 * (1.0 + 0.8 * beat) * float3(0.5, 0.32, 0.18) * exp(-dot(hq, hq) / (unit * unit * 6000.0 * (1.0 + 0.6 * beat)));

    float back = raise * 0.75 * exp(-max(foot - p.y, 0.0) / (unit * (13.0 + 8.0 * beat)));
    float u = p.x / size.x;
    l += back * back * float3(0.15 + 0.85 * (1.0 - u), 0.15 + 0.85 * u, 0.2) * power;

    float2 o = (p - voice.xy) / float2(size.x * 0.36, unit * 92.0);
    float2 m = smoothstep(float2(0.0), float2(foot < size.x ? 54.0 * unit : 0.01), min(p, float2(size.x - p.x, foot - p.y)));
    l += m.x * m.y * voice.z * voice.z * 0.08 * (1.0 - 0.4 * faint) * exp(-2.0 * dot(o, o)) * float3(1.0, 0.5 * clamp(-o.x, 0.0, 1.0), 0.5 * clamp(o.x, 0.0, 1.0));
    float2 t = (p - headAt) / (size.x * float2(0.55, 0.12));
    l += head * head * 0.09 * exp(-2.2 * dot(t, t)) * float3(0.75, 0.35, 0.0);
    return l;
}

float3 tone(float3 l) {
    float3 sum = pow(float3(a.rgb), float3(2.2)) * l.x + pow(float3(b.rgb), float3(2.2)) * l.y + pow(float3(c.rgb), float3(2.2)) * l.z;
    return pow(1.0 - exp(-1.25 * sum), float3(mix(1.0, 0.76, faint) / 2.2));
}

half4 main(float2 at) {
    float2 p = at * max(cell, 1.0);
    if (p.y > foot + cell) return half4(0.0, 0.0, 0.0, 1.0);
    float3 l = light(p);
    if (cell > 0.0) {

        float3 col = tone(l) + (hash(at) - 0.5) * 0.009 * smoothstep(0.0, 0.0006, l.x + l.y + l.z);
        return half4(half3(clamp(col, 0.0, 1.0)), 1.0);
    }

    float2 box = float2(size.x, foot);
    float2 d = abs(p - box * 0.5) - (box * 0.5 - bend);
    float inside = abs(bend - length(max(d, 0.0)) - min(max(d.x, d.y), 0.0)) / (1.3 * unit);
    float more = 0.9 * exp(-inside) * (1.0 - smoothstep(4.0, 6.0, inside));
    return half4(half3(clamp(tone(l * (1.0 + more)) - tone(l), 0.0, 1.0)), 1.0);
}
"""

internal fun apart(mood: Mood): IntArray {
    val hsv = listOf(mood.a, mood.b, mood.c).map { c -> FloatArray(3).also { android.graphics.Color.colorToHSV(c, it) } }
    if (hsv[0][1] > 0.12f) {
        fun gap(x: Float, y: Float) = ((x - y + 540f) % 360f) - 180f
        for ((i, way) in listOf(1 to 1f, 2 to -1f)) {
            val d = gap(hsv[i][0], hsv[0][0])
            if (abs(d) < 38f || hsv[i][1] < 0.12f) hsv[i][0] = (hsv[0][0] + way * 46f + 360f) % 360f
            hsv[i][1] = hsv[i][1].coerceAtLeast(0.62f)
            hsv[i][2] = hsv[i][2].coerceAtLeast(0.9f)
        }
    }
    return IntArray(3) { android.graphics.Color.HSVToColor(hsv[it]) }
}

private fun along(way: Float, w: Float, h: Float, out: FloatArray, i: Int) {
    var d = (way - kotlin.math.floor(way)) * 2 * (w + h)
    var x = 0f
    var y = 0f
    if (d < w) x = d
    else if (d < w + h) { x = w; y = d - w }
    else if (d < 2 * w + h) { x = 2 * w + h - d; y = h }
    else { d -= 2 * w + h; y = h - d }
    out[i * 2] = x
    out[i * 2 + 1] = y
}

@Composable
fun Glow(mood: Mood, playing: Boolean, modifier: Modifier = Modifier, edge: Float = 1f, pool: Float = 1f, dots: Float = 1f, aura: Float = 0f, level: Float = 1f, react: Float = 0f,  lit: Boolean = true,  faint: Float = 0f, hush: Float = 0f) {
    val insets = androidx.compose.ui.platform.LocalView.current.rootWindowInsets
    val bend = insets?.getRoundedCorner(android.view.RoundedCorner.POSITION_BOTTOM_LEFT)?.radius?.toFloat()?.takeIf { it > 0f }?.let { it * LocalDensity.current.density / LocalContext.current.resources.displayMetrics.density } ?: with(LocalDensity.current) { 46.dp.toPx() }
    val shader = remember { RuntimeShader(CODE) }
    val brush = remember { ShaderBrush(shader) }
    val three = remember(mood) { apart(mood) }
    val a by animateColorAsState(Color(three[0]), tween(1400), label = "a")
    val b by animateColorAsState(Color(three[1]), tween(1400), label = "b")
    val c by animateColorAsState(Color(three[2]), tween(1400), label = "c")
    val power by animateFloatAsState(if (playing) level else 0f, tween(1200), label = "power")
    val e by animateFloatAsState(edge, tween(700), label = "edge")
    val p by animateFloatAsState(pool, tween(700), label = "pool")
    val d by animateFloatAsState(dots, tween(700), label = "dots")
    val au by animateFloatAsState(aura, tween(700), label = "aura")
    val pulse = LocalPulse.current
    val field = LocalField.current
    val head by animateFloatAsState(if (lit) field.head else 0f, tween(160), label = "head")
    val lights = remember { Field.Lights() }
    val spot = lights.spot
    val base = lights.base
    val pit = remember { FloatArray(1) }
    val unit = remember { FloatArray(1) }
    val whole = remember { arrayOf(androidx.compose.ui.geometry.Size.Zero) }
    val owner = LocalLifecycleOwner.current
    LaunchedEffect(playing, react > 0f, pool > 0.2f) {
        var last = 0f
        while (playing && react > 0f) {
            delay(32)
            owner.seen()
            val low = Ear.low
            val up = low - last
            last = low
            val box = field.haloAt
            if (Ear.hears && up > 0.18f && field.halo > 0.05f && !box.isEmpty) for (i in 0..3) {
                val a = (i * 1.5708f + last * 7f)
                field.knock(Offset(box.center.x + box.width * 0.55f * kotlin.math.cos(a), box.center.y + box.height * 0.6f * kotlin.math.sin(a)) - field.origin, 34f * up * react, 140f * unit[0], if (i % 2 == 0) 0.8f else -0.8f)
            }
            if (Ear.hears && up > 0.18f && base[1] > 0f && field.halo < 0.05f) for (i in 0..2) field.knock(if (pool > 0.2f) Offset(base[i * 2], pit[0]) else Offset(spot[i * 2], spot[i * 2 + 1]), (if (i == 0) 46f else 28f) * up * react, 120f * unit[0])
        }
    }
    val line = remember { RuntimeShader(CODE) }
    val pen = remember { ShaderBrush(line) }
    val seen = remember { FloatArray(3) }
    fun prepare(size: androidx.compose.ui.geometry.Size, density: Float): Boolean {
        field.fit(size, density)
        val tick = field.tick
        val lift = field.lift
        val keep = 1f - hush
        val raised = if (lit) (lift / (120 * density)).coerceIn(0f, 1f) * keep else 0f
        val time = pulse.floatValue
        val strength = power * keep
        val title = head * keep
        val shine = mix(e, maxOf(e, 1f), raised)
        val well = p * (1f - 0.4f * raised)
        val many = d
        if (size.width < 1f) return false
        val tint = intArrayOf(a.toArgb(), b.toArgb(), c.toArgb())
        if (strength < 0.005f && title < 0.005f && raised < 0.005f && field.halo < 0.005f) return false
        val k = if (Ear.hears) react else 0f
        val foot = size.height - lift
        if (seen[0] != time || seen[1] != tick.toFloat()) {
            val low = k * Ear.low
            val high = k * Ear.high
            field.run(time, low, high)
            lights.beat = low
            lights.high = high
        }
        seen[0] = time
        seen[1] = tick.toFloat()
        val low = lights.beat
        val high = lights.high
        val strong = maxOf(strength * (1f - 0.5f * k + 1.1f * low), raised * 0.55f)
        pit[0] = foot
        unit[0] = density
        val flow = field.flow
        for (i in 0..2) {
            val swell = when (i) { 0 -> low; 1 -> high; else -> (low + high) / 2 }
            val way = flow * (when (i) { 0 -> 0.0125f; 1 -> -0.0155f; else -> 0.0185f }) + i * 0.37f + 0.07f * sin(flow * (0.19f + 0.05f * i) + i * 2.3f)
            along(way, size.width, foot, spot, i)
            lights.amp[i] = (0.72f + 0.42f * sin(flow * (0.31f + 0.07f * i) + i * 2.1f)) * (1f + 0.7f * swell)
            lights.wide[i] = (1f + 0.34f * sin(flow * (0.23f + 0.06f * i) + i * 1.3f)) * (1f + 0.35f * swell)
            base[i * 2] = size.width * (0.5f + 0.5f * sin(flow * (0.15f + 0.04f * i) + i * 2.1f))
            base[i * 2 + 1] = size.width * (0.24f + 0.09f * sin(flow * (0.27f + 0.05f * i) + i * 1.7f) + 0.26f * swell) * (0.75f + 0.35f * minOf(strength, 1.2f))
        }
        lights.voice = field.voice * strength.coerceAtMost(1f)
        lights.edge = shine; lights.pool = well; lights.power = strong
        lights.bend = bend; lights.foot = foot; lights.head = title; lights.raise = raised; lights.dots = many; lights.aura = au
        lights.tint = tint[0]
        for (s in arrayOf(shader, line)) {
            s.setFloatUniform("flow", flow)
            s.setFloatUniform("voice", field.voiceAt.x, field.voiceAt.y, lights.voice)
            s.setFloatUniform("amp", lights.amp)
            s.setFloatUniform("broad", lights.wide)
            s.setFloatUniform("size", size.width, size.height)
            s.setFloatUniform("unit", density)
            s.setFloatUniform("beat", low)
            s.setFloatUniform("foot", foot)
            s.setFloatUniform("bend", bend)
            s.setFloatUniform("head", title)
            s.setFloatUniform("raise", raised)
            s.setFloatUniform("headAt", field.headAt.x, field.headAt.y)
            s.setFloatUniform("spot", spot)
            s.setFloatUniform("base", base)
            s.setFloatUniform("edge", shine)
            s.setFloatUniform("pool", well)
            s.setFloatUniform("aura", au)
            s.setFloatUniform("halo", field.halo)
            s.setFloatUniform("haloAt", field.haloAt.left - field.origin.x, field.haloAt.top - field.origin.y, field.haloAt.right - field.origin.x, field.haloAt.bottom - field.origin.y)
            s.setFloatUniform("power", strong)
            s.setFloatUniform("faint", faint)
            s.setColorUniform("a", tint[0])
            s.setColorUniform("b", tint[1])
            s.setColorUniform("c", tint[2])
        }
        return true
    }
    val coarse = with(LocalDensity.current) { (density * 1.34f).toInt().coerceIn(2, 4) }
    Box(modifier.fillMaxSize()) {
        Canvas(
            Modifier.layout { measurable, limits ->
                val w = limits.maxWidth
                val h = limits.maxHeight
                val small = measurable.measure(androidx.compose.ui.unit.Constraints.fixed((w + coarse - 1) / coarse, (h + coarse - 1) / coarse))
                layout(w, h) { small.place(0, 0) }
            }.graphicsLayer {
                scaleX = coarse.toFloat()
                scaleY = coarse.toFloat()
                transformOrigin = TransformOrigin(0f, 0f)
                compositingStrategy = CompositingStrategy.Offscreen
                blendMode = BlendMode.Screen
            },
        ) {
            if (!prepare(whole[0], density)) return@Canvas
            shader.setFloatUniform("cell", coarse.toFloat())
            drawRect(brush)
        }
        Canvas(Modifier.fillMaxSize().onSizeChanged { whole[0] = it.toSize() }.graphicsLayer()) {
            whole[0] = size
            if (!prepare(size, density)) return@Canvas
            line.setFloatUniform("cell", 0f)
            val thin = 6f * 1.3f * density
            val foot = lights.foot
            val turn = maxOf(bend, thin).coerceAtMost(minOf(size.width, foot) / 2)
            fun piece(x: Float, y: Float, w: Float, h: Float) { if (w > 0f && h > 0f) drawRect(pen, Offset(x, y), androidx.compose.ui.geometry.Size(w, h), blendMode = BlendMode.Plus) }
            for (x in floatArrayOf(0f, size.width - turn)) for (y in floatArrayOf(0f, foot - turn)) piece(x, y, turn, turn)
            for (x in floatArrayOf(0f, size.width - thin)) piece(x, turn, thin, foot - 2 * turn)
            for (y in floatArrayOf(0f, foot - thin)) piece(turn, y, size.width - 2 * turn, thin)
            drawIntoCanvas { field.draw(it.nativeCanvas, pulse.floatValue, lights) }
        }
    }
}
