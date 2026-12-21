package com.riiick.aolyrics.ui

import com.riiick.aolyrics.core.Role
import com.riiick.aolyrics.core.Look
import com.riiick.aolyrics.R
import androidx.compose.ui.unit.dp
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.Alignment
import androidx.compose.runtime.key
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Arrangement
import android.graphics.Bitmap
import android.graphics.Paint
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.riiick.aolyrics.core.Mood
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

private class Swarm(private val tall: Float, private val place: Float?) {
    private val lot = Random(System.nanoTime())
    private var size = Size.Zero
    private var unit = 1f
    private var slots = 0
    private var many = 0
    private var dot = 3f
    private var fromX = FloatArray(0)
    private var fromY = FloatArray(0)
    private var goalX = FloatArray(0)
    private var goalY = FloatArray(0)
    private var restX = FloatArray(0)
    private var restY = FloatArray(0)
    private var most = FloatArray(0)
    private var late = FloatArray(0)
    private var phase = FloatArray(0)
    private var bulk = FloatArray(0)
    private var turn = IntArray(0)
    private var since = FloatArray(0)
    private var middle = FloatArray(0)
    private var points = Array(STEPS) { FloatArray(0) }
    private val counts = IntArray(STEPS)
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { strokeCap = Paint.Cap.ROUND }

    fun fit(to: Size, density: Float) {
        if (to == size || to.width < 1f || to.height < 1f) return
        size = to
        unit = density
        val pitch = tall * 0.86f * unit
        slots = ((to.width - 12f * unit) / pitch).toInt().coerceAtLeast(1)
        val start = (to.width - slots * pitch) * (place ?: 0f)
        middle = FloatArray(slots) { start + (it + 0.5f) * pitch }
        many = slots * EACH
        dot = (tall / 16f).coerceIn(2.2f, 3f)
        fromX = FloatArray(many); fromY = FloatArray(many); goalX = FloatArray(many); goalY = FloatArray(many); restX = FloatArray(many); restY = FloatArray(many); most = FloatArray(many)
        late = FloatArray(many) { lot.nextFloat() * 0.1f }
        phase = FloatArray(many) { lot.nextFloat() * 6.283f }
        bulk = FloatArray(many) { 0.75f + 0.4f * lot.nextFloat() }
        points = Array(STEPS) { FloatArray(many * 2) }
        turn = IntArray(slots) { -1 }
        since = FloatArray(slots) { (it * 0.382f + lot.nextFloat() * 0.12f) % 1f }
        for (i in 0 until many) drift(i)
    }

    private fun drift(i: Int) {
        restX[i] = (middle[i / EACH] + (lot.nextFloat() + lot.nextFloat() - 1f) * tall * 1.25f * unit).coerceIn(2f * unit, size.width - 2f * unit)
        restY[i] = size.height * (0.5f + (lot.nextFloat() + lot.nextFloat() - 1f) * 0.6f)
    }

    private fun shape(slot: Int) {
        val said = LETTERS[lot.nextInt(LETTERS.length)].toString()
        val pen = Flex.paint(36f, 100f, 100f, 100f, 0f).apply { shader = null; color = -1; letterSpacing = 0f; textSize = minOf(tall * unit * 1.5f, size.height * 1.12f) }
        val w = pen.measureText(said).toInt().coerceAtLeast(1)
        val h = size.height.toInt().coerceAtLeast(1)
        val map = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        android.graphics.Canvas(map).drawText(said, 0f, h / 2f + pen.textSize * 0.35f, pen)
        val cells = IntArray(w * h)
        map.getPixels(cells, 0, w, 0, 0, w, h)
        map.recycle()
        val ink = ArrayList<Int>()
        for (k in cells.indices) if (cells[k] ushr 24 > 120) ink += k
        val tookX = FloatArray(EACH)
        val tookY = FloatArray(EACH)
        for (k in 0 until EACH) {
            val i = slot * EACH + k
            fromX[i] = restX[i]; fromY[i] = restY[i]
            drift(i)
            most[i] = if (lot.nextFloat() < 0.2f) 0.3f + 0.3f * lot.nextFloat() else 0.77f + 0.13f * lot.nextFloat()
            var far = -1f
            repeat(if (ink.isEmpty()) 0 else 14) {
                val at = ink[lot.nextInt(ink.size)]
                val x = (at % w).toFloat()
                val y = (at / w).toFloat()
                var near = Float.MAX_VALUE
                for (o in 0 until k) { val ox = tookX[o] - x; val oy = tookY[o] - y; near = minOf(near, ox * ox + oy * oy) }
                if (near > far) { far = near; tookX[k] = x; tookY[k] = y }
            }
            goalX[i] = middle[slot] - w / 2f + tookX[k]
            goalY[i] = tookY[k]
        }
    }

    private fun swell(t: Float): Float { val k = t.coerceIn(0f, 1f); val s = sin(PI.toFloat() * k); return s * s * (0.6f + 0.4f * s) }
    private fun ease(t: Float): Float { val k = t.coerceIn(0f, 1f); return k * k * (3 - 2 * k) }

    fun draw(canvas: android.graphics.Canvas, time: Float, tints: IntArray, level: Float): Offset {
        counts.fill(0)
        var sum = 0f
        var where = 0f
        for (s in 0 until slots) {
            val run = time / LONG + since[s]
            val now = run.toInt()
            if (now != turn[s]) { turn[s] = now; shape(s) }
            val u = run - now
            val lit = swell(u).let { it * it * it }
            sum += lit
            where += lit * middle[s]
            for (i in s * EACH until (s + 1) * EACH) {
                val held = swell((u - late[i]) / 0.9f) * most[i]
                val loose = 1f - 0.8f * held
                val slow = ease(u)
                val x = mix(mix(fromX[i], restX[i], slow), goalX[i], held) + (sin(time * 0.34f * bulk[i] + phase[i]) * 5f + sin(time * 0.19f + phase[i] * 2.3f) * 4f) * unit * loose
                val y = mix(mix(fromY[i], restY[i], slow), goalY[i], held) + (sin(time * 0.3f * bulk[i] + phase[i] * 1.7f) * 4f + sin(time * 0.17f + phase[i] * 3.1f) * 3f) * unit * loose
                val end = ease(x / (16f * unit)) * ease((size.width - x) / (16f * unit))
                val shown = (0.24f + 0.66f * held + 0.08f * sin(time * 0.5f + phase[i] * 3f)) * end * level
                if (shown < 0.03f) continue
                val step = (shown * STEPS).toInt().coerceIn(0, STEPS - 1)
                val k = counts[step]++
                points[step][k * 2] = x
                points[step][k * 2 + 1] = y
            }
        }
        paint.shader = android.graphics.LinearGradient(0f, 0f, size.width, 0f, tints, null, android.graphics.Shader.TileMode.CLAMP)
        for (s in 0 until STEPS) {
            paint.alpha = (255 * (s + 0.7f) / STEPS).toInt()
            paint.strokeWidth = unit * dot * (0.8f + 0.25f * s / STEPS)
            canvas.drawPoints(points[s], 0, counts[s] * 2, paint)
        }
        return Offset(if (sum > 0f) where / sum else size.width / 2, sum.coerceAtMost(1f))
    }

    companion object {
        const val STEPS = 8
        const val EACH = 34
        const val LONG = 13f
        const val LETTERS = "CSUOLVTNJMZAPRDG"
    }
}

@Composable
fun Almost(mood: Mood, name: String?, modifier: Modifier = Modifier, tall: Float = 48f, place: Float? = null, level: Float = 1f) {
    val swarm = remember(tall, place) { Swarm(tall, place) }
    val pace = LocalPace.current
    val owner = LocalLifecycleOwner.current
    var time by remember { mutableFloatStateOf(Random.nextFloat() * 40f) }
    LaunchedEffect(pace) {
        var last = 0L
        while (true) {
            owner.seen()
            val now = pace.next()
            if (last > 0L) time += ((now - last) / 1e9f).coerceAtMost(0.05f)
            last = now
        }
    }
    val tones = remember(mood) { apart(mood) }
    val tints = remember(tones) { IntArray(3) { lerp(Color(tones[it]), Color.White, 0.45f).toArgb() } }
    Canvas(if (name == null) modifier else modifier.semantics { contentDescription = name }) {
        swarm.fit(size, density)
        var light = Offset.Zero
        val at = time
        drawIntoCanvas { light = swarm.draw(it.nativeCanvas, at, tints, level) }
        val glow = light.y * level
        val far = minOf(size.height * 1.5f, 96f * density)
        val mid = Offset(light.x, size.height / 2)
        scale(1.7f, 1f, mid) {
            drawCircle(Brush.radialGradient(0f to Color(tones[0]).copy(alpha = 0.26f * glow), 0.45f to Color(tones[1]).copy(alpha = 0.1f * glow), 1f to Color.Transparent, center = mid, radius = far), far, mid, blendMode = BlendMode.Screen)
        }
    }
}

@Composable
fun AlmostLines(look: Look, mood: Mood, modifier: Modifier = Modifier) {
    val name = stringResource(R.string.nothing_playing)
    val middle = look.lines / 2
    Column(modifier, Arrangement.spacedBy(6.dp, Alignment.CenterVertically)) {
        repeat(look.lines) { i ->
            val style = look.style(if (i < middle) Role.PREV else if (i > middle) Role.NEXT else Role.NOW)
            val tall = style.size.coerceIn(26f, 52f) * 1.1f
            val level = style.alpha.coerceAtLeast(0.55f) * if (kotlin.math.abs(i - middle) > 1) 0.7f else 1f
            key(i) { Almost(mood, name.takeIf { i == middle }, Modifier.fillMaxWidth().height((tall * 1.35f).dp), tall, if (look.left) 0f else 0.5f, level) }
        }
    }
}
