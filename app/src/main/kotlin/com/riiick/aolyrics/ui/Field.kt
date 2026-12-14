package com.riiick.aolyrics.ui

import androidx.compose.ui.platform.LocalDensity
import androidx.compose.runtime.DisposableEffect
import android.graphics.Bitmap
import android.graphics.BlendMode
import android.graphics.BlurMaskFilter
import android.graphics.Paint
import android.graphics.Color as C
import android.graphics.BitmapShader
import android.graphics.Shader
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.layout.findRootCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.exp
import kotlin.math.roundToInt
import kotlin.math.sqrt
import kotlin.random.Random

class Field {
    private var n = 0
    private var columns = 0
    private var rows = 0
    private var size = Size.Zero
    private var unit = 1f
    private var dx = FloatArray(0)
    private var dy = FloatArray(0)
    private var vx = FloatArray(0)
    private var vy = FloatArray(0)
    private var px = FloatArray(0)
    private var py = FloatArray(0)
    private var give = FloatArray(0)
    private var turnCos = FloatArray(0)
    private var turnSin = FloatArray(0)
    private var pull = FloatArray(0)
    private var drag = FloatArray(0)
    private var phase = FloatArray(0)
    private var bulk = FloatArray(0)
    private var keen = FloatArray(0)
    private var offX = FloatArray(0)
    private var offY = FloatArray(0)

    private class Block(var rect: Rect, var round: Float,  val text: Boolean = false) { var power = 0f; var here = true }
    private val blocks = LinkedHashMap<Any, Block>()

    fun block(key: Any, rect: Rect, round: Float, text: Boolean = false) { blocks.getOrPut(key) { Block(rect, round, text) }.let { it.rect = rect; it.round = round; it.here = true } }
    fun free(key: Any) { blocks[key]?.here = false }
    var alone: Any? = null
    fun clear(lines: Rect, bottom: Float) { room = lines.translate(-origin); floor = bottom - origin.y; cleared = true }
    fun unclear() { cleared = false }
    private var room = Rect.Zero
    private var floor = 0f
    private var cleared = false
    private var clearing = 0f
    private var half = 0f
    private var tallest = 0f
    private var middle = 0f

    private var seen = 0f
    private var since = 0f

    private class Ring(val x: Float, val y: Float, val force: Float, val end: Float, val spin: Float) { var r = 0f }
    private val rings = ArrayList<Ring>()
    private val wake = Channel<Unit>(Channel.CONFLATED)

    var tick by mutableIntStateOf(0)
        private set
    var lift by mutableFloatStateOf(0f)
    var head by mutableFloatStateOf(0f)
    var headAt by mutableStateOf(Offset.Zero)
    var halo by mutableFloatStateOf(0f)
    var haloAt = Rect.Zero

    fun fit(to: Size, density: Float) {
        if (to == size || to.width < 1f || to.height < 1f) return
        size = to
        unit = density
        columns = (to.width / (CELL * density)).roundToInt() + 3
        rows = (to.height / (CELL * 0.5f * density)).roundToInt() / 2 * 2 + 8
        n = columns * rows
        val lot = Random(7)
        fun each(f: () -> Float) = FloatArray(n) { f() }
        fun spread(a: Float, b: Float) = a + (b - a) * lot.nextFloat()
        dx = FloatArray(n); dy = FloatArray(n); vx = FloatArray(n); vy = FloatArray(n)
        px = FloatArray(n) { -9_999f }; py = FloatArray(n) { -9_999f }
        give = each { spread(0.25f, 1.5f) }
        val turn = each { spread(-0.85f, 0.85f) }
        turnCos = FloatArray(n) { cos(turn[it]) }; turnSin = FloatArray(n) { sin(turn[it]) }
        val quick = each { spread(2.6f, 6.5f) }
        pull = FloatArray(n) { quick[it] * quick[it] }
        drag = FloatArray(n) { 2f * quick[it] * spread(0.8f, 1.15f) }
        phase = each { spread(0f, 6.283f) }
        bulk = each { spread(0.82f, 1.15f) }
        keen = each { lot.nextFloat().let { it * it } }
        offX = each { spread(-0.05f, 0.05f) * CELL }; offY = each { spread(-0.05f, 0.05f) * CELL }
        spots = FloatArray(n * 6); tints = IntArray(n * 3)
        lots = arrayOf(give, phase, bulk, keen, offX, offY, dx, dy, px, py)
        marks = FloatArray(n * 6) { if (it % 6 == 2 || it % 6 == 5) MARK * 2 else 0f }
    }

    fun sweep(r: Rect, left: Float, top: Float, right: Float, bottom: Float, dt: Float, gain: Float = 1f, reach: Float = 22f) {
        if (n == 0 || r.isEmpty) return
        val far = reach * unit
        if (r.bottom + far < 0f || r.top - far > size.height || r.right + far < 0f || r.left - far > size.width) return
        val time = dt.coerceIn(0.004f, 0.05f)
        val take = 1f - exp(-time * 26f)
        fun speed(p: Float) = (p / unit / time * 0.28f * gain).let { it / (1f + abs(it) / TOP) }
        val l = speed(left); val t = speed(top); val rr = speed(right); val b = speed(bottom)
        val x0 = r.left - far; val x1 = r.right + far; val y0 = r.top - far; val y1 = r.bottom + far
        for (i in 0 until n) {
            val y = py[i]
            if (y < y0 || y > y1) continue
            val x = px[i]
            if (x < x0 || x > x1) continue
            val sx = if (x - r.left < r.right - x) r.left - x else x - r.right
            val sy = if (y - r.top < r.bottom - y) r.top - y else y - r.bottom
            val out = if (sx > 0f && sy > 0f) sqrt(sx * sx + sy * sy) else maxOf(sx, sy)
            val near = 1f - abs(out) / far
            if (near <= 0f) continue
            val tx = ((x - r.left) / r.width).coerceIn(0f, 1f)
            val ty = ((y - r.top) / r.height).coerceIn(0f, 1f)
            var gx = l + (rr - l) * tx
            var gy = t + (b - t) * ty
            val fast = sqrt(gx * gx + gy * gy)
            if (fast < 1f) continue
            if (sx > sy) gx += (if (x < r.left + r.width / 2) -0.45f else 0.45f) * fast else gy += (if (y < r.top + r.height / 2) -0.25f else 0.25f) * fast
            val k = near * near * take
            val g = give[i]
            vx[i] += ((gx * turnCos[i] - gy * turnSin[i]) * g - vx[i]) * k
            vy[i] += ((gx * turnSin[i] + gy * turnCos[i]) * g - vy[i]) * k
        }
        wake.trySend(Unit)
    }

    fun knock(at: Offset, force: Float, wide: Float, spin: Float = 0f) {
        if (n == 0 || rings.size >= 16) return
        rings += Ring(at.x, at.y, force, wide * 2f, spin)
        wake.trySend(Unit)
    }

    suspend fun run(pace: Pace) {
        while (true) {
            wake.receive()
            var last = withFrameNanos { it }
            while (true) {
                val now = pace.next()
                val more = step(((now - last) / 1e9f).coerceAtMost(0.05f))
                last = now
                tick++
                if (!more) break
            }
        }
    }

    private fun step(dt: Float): Boolean {
        val band = 20f * unit
        rings.forEach { ring ->
            ring.r += 430f * unit * dt
            val f = ring.force * (1f - ring.r / ring.end).coerceAtLeast(0f) * dt / 0.05f
            val most = ring.r + band
            for (i in 0 until n) {
                val oy = py[i] - ring.y
                if (abs(oy) > most) continue
                val ox = px[i] - ring.x
                if (abs(ox) > most) continue
                val d = sqrt(ox * ox + oy * oy)
                val near = 1f - abs(d - ring.r) / band
                if (near <= 0f || d < 1f) continue
                val k = f * near * give[i] / d
                vx[i] += (ox * turnCos[i] - oy * turnSin[i] - oy * ring.spin) * k
                vy[i] += (ox * turnSin[i] + oy * turnCos[i] + ox * ring.spin) * k
            }
        }
        rings.removeAll { it.r >= it.end }
        var moving = rings.isNotEmpty()
        val steps = if (dt > 0.02f) 3 else 1
        val h = dt / steps
        for (i in 0 until n) {
            if (dx[i] == 0f && dy[i] == 0f && vx[i] == 0f && vy[i] == 0f) continue
            repeat(steps) {
                val k = pull[i] * (1f + (dx[i] * dx[i] + dy[i] * dy[i]) / 260f)
                vx[i] += (-k * dx[i] - drag[i] * vx[i]) * h
                vy[i] += (-k * dy[i] - drag[i] * vy[i]) * h
                dx[i] += vx[i] * h
                dy[i] += vy[i] * h
            }
            if (abs(dx[i]) + abs(dy[i]) + (abs(vx[i]) + abs(vy[i])) * 0.1f < 0.08f) { dx[i] = 0f; dy[i] = 0f; vx[i] = 0f; vy[i] = 0f } else moving = true
        }
        return moving
    }

    private var spots = FloatArray(0)
    private var marks = FloatArray(0)
    private var tints = IntArray(0)
    private val paint by lazy {
        val dot = Bitmap.createBitmap(MARK.toInt(), MARK.toInt(), Bitmap.Config.ARGB_8888)
        android.graphics.Canvas(dot).drawCircle(MARK / 2, MARK / 2, MARK / 2 - 3f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = -1; maskFilter = BlurMaskFilter(2f, BlurMaskFilter.Blur.NORMAL) })
        Paint(Paint.FILTER_BITMAP_FLAG).apply { shader = BitmapShader(dot, Shader.TileMode.DECAL, Shader.TileMode.DECAL); blendMode = BlendMode.SRC_OVER }
    }
    private val across = Array(8) { FloatArray(0) }
    private val down = Array(8) { FloatArray(0) }

    class Lights {
    val amp = FloatArray(3) { 1f }
    val wide = FloatArray(3) { 1f }
    var bend = 0f
        val spot = FloatArray(6)
        val base = FloatArray(6)
        var voice = 0f; var edge = 0f; var pool = 0f; var power = 0f; var beat = 0f; var high = 0f; var foot = 0f; var head = 0f; var raise = 0f; var dots = 0f; var aura = 0f
        var tint = 0
    }

    var origin = Offset.Zero
    var voiceAt = Offset.Zero; private set
    var voice = 0f; private set
    private var saidAt = Offset.Zero
    private var said = 0f
    private var unsaid = 9f

    fun say(at: Offset, strength: Float) { saidAt = at - origin; said = strength; unsaid = 0f }

    var flow = 40f; private set
    private var pace = REST

    fun run(time: Float, low: Float, high: Float) {
        val dt = (time - seen).coerceIn(0f, 0.1f)
        seen = time
        since = dt
        clearing = (clearing + (if (cleared) dt else -dt) / 0.5f).coerceIn(0f, 1f)
        if (cleared) {
            val k = if (half == 0f) 1f else 1f - exp(-dt / 0.45f)
            half += (room.width / 2 - half) * k
            tallest += (room.height / 2 - tallest) * k
            middle += (room.center.y - middle) * k
        }
        unsaid += dt
        val want = if (unsaid > 0.2f) 0f else said
        if (voice < 0.02f) voiceAt = saidAt
        voiceAt += (saidAt - voiceAt) * (1f - exp(-dt / 0.1f))
        voice += (want - voice) * (1f - exp(-dt / (if (want > voice) 0.14f else 0.4f)))
        pace += (REST + 7f * low + 3f * high - pace) * (1f - exp(-dt / 0.09f))
        flow += dt * pace
    }

    fun draw(canvas: android.graphics.Canvas, time: Float, g: Lights) {
        if (n == 0 || g.dots < 0.01f) return
        val w = size.width
        val dt = since
        val one = alone
        val it = blocks.entries.iterator()
        while (it.hasNext()) { val (key, b) = it.next(); val on = b.here && (one == null || key === one); b.power = (b.power + (if (on) dt else -dt) / 0.35f).coerceIn(0f, 1f); if (!b.here && b.power == 0f) it.remove() }
        val all = blocks.values.filter { b -> b.power > 0f && !b.rect.isEmpty && b.rect.bottom > 0f && b.rect.top < g.foot && b.rect.right > 0f && b.rect.left < w }
        var walls = 0
        var texts = 0
        for (b in all) {
            val out = if (b.text) textAt else wallAt
            val at = (if (b.text) texts else walls) * 6
            if (at + 6 > out.size) continue
            out[at] = b.rect.left; out[at + 1] = b.rect.top; out[at + 2] = b.rect.right; out[at + 3] = b.rect.bottom; out[at + 4] = b.round; out[at + 5] = b.power
            if (b.text) texts++ else walls++
        }
        val need = half + 14f * unit
        val slim = need.coerceIn(w * 0.2f, w / 2 - 92f * unit)
        fun soft(v: Int) = (v + (255 - v) * 0.62f).toInt()
        val pale = (soft(C.red(g.tint)) shl 16) or (soft(C.green(g.tint)) shl 8) or soft(C.blue(g.tint))
        var k = 0
        fun add(vararg v: Float) { v.copyInto(numbers, k); k += v.size }
        add(w, size.height, unit, time, flow)
        add(g.foot, g.bend, g.beat, g.high, g.edge, g.pool, g.power, g.raise, g.head, g.voice, g.dots.coerceAtMost(1.6f))
        add(clearing, if (g.pool > 0.2f) floor else Float.MAX_VALUE, middle, tallest + 120f * unit, need, slim, room.center.x)
        add(voiceAt.x, voiceAt.y, headAt.x, headAt.y)
        add(*g.spot); add(*g.amp); add(*g.wide); add(*g.base); add(g.aura)
        add(halo, haloAt.left - origin.x, haloAt.top - origin.y, haloAt.right - origin.x, haloAt.bottom - origin.y)
        val count = Weave.weave(numbers, wallAt, walls, textAt, texts, columns, rows, pale, lots, spots, tints)
        if (count > 0) canvas.drawVertices(android.graphics.Canvas.VertexMode.TRIANGLES, count * 6, spots, 0, marks, 0, tints, 0, null, 0, 0, paint)
    }

    private val numbers = FloatArray(64)
    private val wallAt = FloatArray(64 * 6)
    private val textAt = FloatArray(32 * 6)
    private var lots = emptyArray<FloatArray>()

    private companion object {
        const val CELL = 8f
        const val REST = 2.2f
        const val TOP = 190f
        const val MARK = 32f

    }
}

val LocalMelt = compositionLocalOf { 0.dp to 0.dp }

val LocalBoxed = compositionLocalOf { false }

val LocalField = compositionLocalOf { Field() }

@Composable
fun FieldClock(field: Field) { val pace = LocalPace.current; LaunchedEffect(field, pace) { field.run(pace) } }

fun Modifier.pushes(hold: Hold? = null, round: Dp = 30.dp, reach: Dp = 22.dp, gain: Float = 1f, boxed: Boolean = false,  text: Boolean = false, alone: Boolean = false): Modifier = composed {
    val field = LocalField.current
    val within = boxed || LocalBoxed.current
    val melt = with(LocalDensity.current) { LocalMelt.current.let { it.first.toPx() to it.second.toPx() } }
    val key = remember { Any() }
    val corner = with(LocalDensity.current) { round.toPx() }
    DisposableEffect(key) { if (alone) field.alone = key; onDispose { if (field.alone === key) field.alone = null; field.free(key) } }
    val last = remember { arrayOf<Rect?>(null) }
    val time = remember { longArrayOf(0L) }
    onGloballyPositioned {
        val r = Rect(it.positionInRoot(), it.size.toSize())
        hold?.rect = r
        if (within) return@onGloballyPositioned
        if (r.bottom > melt.first && r.top < it.findRootCoordinates().size.height - melt.second) field.block(key, r, corner, text) else field.free(key)
        if (text) return@onGloballyPositioned
        val o = last[0]
        last[0] = r
        val now = System.nanoTime()
        val dt = (now - time[0]) / 1e9f
        time[0] = now
        if (o == null || o == r) return@onGloballyPositioned
        val jump = maxOf(abs(r.left - o.left), abs(r.top - o.top), maxOf(abs(r.right - o.right), abs(r.bottom - o.bottom)))
        if (jump > 0.2f && jump < 900f) field.sweep(r, r.left - o.left, r.top - o.top, r.right - o.right, r.bottom - o.bottom, dt, gain, reach.value)
    }
}
