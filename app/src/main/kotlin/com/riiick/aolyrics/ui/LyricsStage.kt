package com.riiick.aolyrics.ui

import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.unit.toSize
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import android.graphics.BlurMaskFilter
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import android.os.SystemClock
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.riiick.aolyrics.core.Flow
import com.riiick.aolyrics.core.Letters
import com.riiick.aolyrics.core.Line
import com.riiick.aolyrics.core.LineStyle
import com.riiick.aolyrics.core.Look
import com.riiick.aolyrics.core.Lyrics
import com.riiick.aolyrics.core.Mood
import com.riiick.aolyrics.core.Role
import com.riiick.aolyrics.core.Tint
import com.riiick.aolyrics.core.TintKind
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.roundToInt
import android.graphics.Color as C

private class Pose(val alpha: Float, val blur: Float = 0f, val scale: Float = 1f, val rise: Float = 0f)

private val still = Pose(1f)

private class Laid(val x: FloatArray, val y: FloatArray, val w: FloatArray, val row: IntArray, val height: Float, val scale: Float)

private const val BACK = 0.62f

private const val EDGE = 0.42f

private const val LIFT = 0.075f

private const val SWELL = 0.24f

class Voice(val x: Float, val y: Float, val strength: Float, val held: Float, val word: Int)

private const val HELD = 900L

private class Sweep(private val t: FloatArray, private val x: FloatArray) {
    private val m = FloatArray(t.size).also { m ->
        val d = FloatArray(t.size - 1) { (x[it + 1] - x[it]) / (t[it + 1] - t[it]) }
        for (i in 1 until t.size - 1) m[i] = if (d[i - 1] * d[i] <= 0f) 0f else {
            val a = 2 * (t[i + 1] - t[i]) + (t[i] - t[i - 1])
            val b = (t[i + 1] - t[i]) + 2 * (t[i] - t[i - 1])
            (a + b) / (a / d[i - 1] + b / d[i])
        }
    }

    fun at(time: Float): Float {
        if (time <= t.first()) return x.first()
        if (time >= t.last()) return x.last()
        var i = t.binarySearch(time)
        if (i < 0) i = -i - 2
        val h = t[i + 1] - t[i]
        val u = (time - t[i]) / h
        val v = u * u
        val w = v * u
        return (2 * w - 3 * v + 1) * x[i] + (w - 2 * v + u) * h * m[i] + (3 * v - 2 * w) * x[i + 1] + (w - v) * h * m[i + 1]
    }
}

internal fun mix(a: Float, b: Float, t: Float) = a + (b - a) * t
internal fun mixColor(a: Int, b: Int, t: Float): Int {
    val k = t.coerceIn(0f, 1f)
    return C.argb(
        mix(C.alpha(a).toFloat(), C.alpha(b).toFloat(), k).roundToInt(), mix(C.red(a).toFloat(), C.red(b).toFloat(), k).roundToInt(),
        mix(C.green(a).toFloat(), C.green(b).toFloat(), k).roundToInt(), mix(C.blue(a).toFloat(), C.blue(b).toFloat(), k).roundToInt(),
    )
}

fun Tint.ends(mood: Mood): Pair<Int, Int> = when (kind) {
    TintKind.WHITE -> C.WHITE to C.WHITE
    TintKind.COVER -> mood.a to mood.a
    TintKind.BLEND -> mood.a to mood.b
    TintKind.OWN -> C.HSVToColor(floatArrayOf(from, strength, 1f)) to C.HSVToColor(floatArrayOf(to, strength, 1f))
}

private class Painter(val lines: List<Line>, val look: Look, val width: Float, val px: Float, val gap: Float) {
    private val laid = HashMap<Int, Laid>()
    private val rtl = BooleanArray(lines.size) { i -> lines[i].text.firstOrNull { it.isLetter() }?.let { Character.getDirectionality(it) in 1..2 } ?: false }
    val centres = HashMap<Int, Pair<Float, Float>>()

    fun extents(head: Float): Map<Int, Rect> = centres.filterKeys { abs(it - head) < look.lines / 2 + 0.6f }.mapValues { (i, at) ->
        val place = (i - head).roundToInt().coerceIn(-1, 1)
        val l = lay(i, place)
        val x0 = l.x.min()
        val x1 = l.x.indices.maxOf { l.x[it] + l.w[it] }
        Rect(x0 - px * 4, at.first - at.second / 2, x1 + px * 4, at.first + at.second / 2)
    }

    private fun style(place: Int): LineStyle = when {
        place == 0 -> look.now
        place < 0 -> look.prev
        else -> look.next
    }

    private fun lay(i: Int, place: Int): Laid = laid.getOrPut(i * 4 + place.coerceIn(-1, 1) + 1) {
        val s = style(place)
        val words = lines[i].words
        val paint = Flex.paint(s)
        var space = 0f
        fun measure(scale: Float): FloatArray {
            paint.letterSpacing = s.spacing
            paint.textSize = s.size * px * scale
            space = paint.measureText(" ")
            val w = FloatArray(words.size) { if (words[it].back) 0f else paint.measureText(words[it].text) }
            if (words.any { it.back }) {
                paint.textSize = s.size * px * scale * BACK
                words.indices.forEach { if (words[it].back) w[it] = paint.measureText(words[it].text) }
            }
            return w
        }
        fun room(k: Int) = if (!words[k].gap) 0f else if (words[k].back) space * BACK else space
        var scale = 1f
        var w = measure(1f)
        fun widest(): Float { var run = 0f; var most = 0f; words.indices.forEach { run += w[it]; most = maxOf(most, run); if (words[it].gap) run = 0f }; return most }
        widest().let { if (it > width) { scale = width / it * 0.99f; w = measure(scale) } }
        fun rows(limit: Float): IntArray {
            val row = IntArray(words.size)
            var at = 0f
            var r = 0
            words.indices.forEach { k ->
                var need = 0f
                if (k == 0 || words[k - 1].gap) { var e = k; while (true) { need += w[e]; if (words[e].gap || e == words.lastIndex) break; e++ } }
                val turn = k > 0 && words[k].back != words[k - 1].back
                if (turn || at > 0f && at + need > limit && words[k - 1].gap) { r++; at = 0f }
                row[k] = r
                at += w[k] + room(k)
            }
            return row
        }
        val row = if (place != 0 && !look.flow.byWord) lay(i, 0).row else {
            val least = rows(width).last()
            var lo = widest()
            var hi = width
            repeat(8) { val mid = (lo + hi) / 2; if (rows(mid).last() > least) lo = mid else hi = mid }
            rows(hi)
        }
        val n = row.last() + 1
        fun total(r: Int): Float { var sum = 0f; var tail = 0f; words.indices.forEach { if (row[it] == r) { tail = room(it); sum += w[it] + tail } }; return sum - tail }
        (0 until n).maxOf(::total).let { if (it > width * 1.001f) { scale *= width / it * 0.99f; w = measure(scale) } }

        val size = s.size * px * scale
        val tall = FloatArray(n) { r -> size * 1.16f * if (words[row.indexOf(r)].back) BACK * 1.25f else 1f }
        val height = tall.sum()
        val x = FloatArray(words.size)
        val y = FloatArray(words.size)
        var top = -height / 2
        for (r in 0 until n) {
            val total = total(r)
            var at = if (look.left) 0f else (width - total) / 2
            words.indices.forEach { k ->
                if (row[k] != r) return@forEach
                x[k] = if (rtl[i]) width - at - w[k] else at
                y[k] = top + tall[r] * 0.8f
                at += w[k] + room(k)
            }
            top += tall[r]
        }
        Laid(x, y, w, row, height, scale)
    }

    private val sweeps = HashMap<Int, List<Sweep?>>()

    private fun sweeps(i: Int): List<Sweep?> = sweeps.getOrPut(i) {
        val l = lay(i, 0)
        val words = lines[i].words
        (0..l.row.last()).map { r ->
            val mine = words.indices.filter { l.row[it] == r && words[it].start >= 0 }.sortedBy { words[it].start }
            if (mine.isEmpty()) return@map null
            val edge = look.now.size * px * l.scale * EDGE
            val t = ArrayList<Float>()
            val x = ArrayList<Float>()
            fun knot(time: Long, at: Float) { val v = (time - lines[i].start).toFloat(); t += if (t.isEmpty()) v else maxOf(v, t.last() + 1f); x += if (x.isEmpty()) at else maxOf(at, x.last()) }
            knot(words[mine.first()].start - 140, -edge)
            mine.forEach { k ->
                val from = along(i, l, k)
                val long = words[k].end - words[k].start
                val cut = cut(i, k)
                for (j in cut.sung.text.indices) knot(words[k].start + (cut.sung.begins[j] * long).toLong(), from + l.w[k] * cut.at[j])
                knot(words[k].end, from + l.w[k])
            }
            knot(words[mine.last()].end + 160, x.last() + edge)
            Sweep(t.toFloatArray(), x.toFloatArray())
        }
    }

    private class Cut(val sung: Letters, val at: FloatArray)

    private val cuts = HashMap<Int, Cut>()

    private fun cut(i: Int, k: Int): Cut = cuts.getOrPut(i * 512 + k) {
        val word = lines[i].words[k]
        val long = word.end - word.start
        val sung = if (rtl[i] || !look.sung) Letters(listOf(word.text), floatArrayOf(0f, 1f), floatArrayOf(1f)) else Letters.of(word.text, long)
        val paint = Flex.paint(look.now)
        paint.letterSpacing = look.now.spacing
        paint.textSize = 100f
        val all = paint.measureText(word.text).coerceAtLeast(1f)
        var n = 0
        val at = FloatArray(sung.text.size + 1) { j -> if (j == 0) 0f else { n += sung.text[j - 1].length; if (j == sung.text.size) 1f else paint.measureText(word.text, 0, n) / all } }
        Cut(sung, at)
    }

    fun voice(i: Int, position: Long): Voice? {
        val line = lines.getOrNull(i) ?: return null
        val centre = centres[i]?.first ?: return null
        if (line.rest) return null
        val k = line.words.indices.filter { line.words[it].start in 0..position }.maxByOrNull { line.words[it].start } ?: return null
        val word = line.words[k]
        if (position > word.end + 120) return null
        val l = lay(i, 0)
        val x = (sweeps(i)[l.row[k]] ?: return null).at((position - line.start).toFloat()).coerceIn(along(i, l, k), along(i, l, k) + l.w[k])
        val held = Letters.held(word.end - word.start)
        val grown = ((position - word.start) / 700f).coerceIn(0f, 1f)
        return Voice(if (rtl[i]) width - x else x, centre + l.y[k] - look.now.size * px * l.scale * 0.34f, 0.5f + 0.5f * held * grown, held, i * 512 + k)
    }

    private fun along(i: Int, l: Laid, k: Int): Float = if (rtl[i]) width - l.x[k] - l.w[k] else l.x[k]

    private fun height(i: Int, head: Float): Float {
        val p = i - head
        val a = floor(p).toInt()
        return mix(lay(i, a).height, lay(i, a + 1).height, p - a)
    }

    private fun shown(place: Float, open: Float): Float {
        val reach = look.lines / 2
        val d = abs(place)
        val shut = when {
            d <= 1f -> if (reach >= 1) 1f else (1f - d * 1.6f).coerceAtLeast(0f)
            reach >= 2 && d <= 2f -> mix(1f, 0.5f, d - 1f)
            reach >= 2 -> (0.5f * (3f - d)).coerceAtLeast(0f)
            else -> (2f - d).coerceAtLeast(0f)
        }
        return mix(shut, (1.1f - d * 0.09f).coerceIn(0.2f, 1f), open)
    }

    fun draw(canvas: android.graphics.Canvas, height: Float, mood: Mood, head: (Float, Int) -> Float, open: Float, position: Long, pose: (Float) -> Pose) {
        val mid = head(0f, 0)
        val focus = floor(mid).toInt().coerceIn(0, lines.lastIndex)
        centres.clear()
        val steps = HashMap<Float, Arrangement>()
        val lo = walk(focus, -1, height, mid, open)
        val hi = walk(focus, 1, height, mid, open)
        for (i in lo..hi) {
            val words = lines[i].words
            words.indices.forEach { k ->
                val home = lay(i, 0)
                val across = ((home.x[k] + home.w[k] / 2) / width * 10).roundToInt() / 10f
                val h = head(across, i * 7 + k)
                val page = steps.getOrPut(h) { Arrangement(h, height / 2) }
                word(canvas, i, k, h, page.centre(i), mood, open, position, pose(across))
            }
            val page = steps.getOrPut(mid) { Arrangement(mid, height / 2) }
            centres[i] = page.centre(i) to height(i, mid)
        }
    }

    private fun walk(from: Int, step: Int, height: Float, head: Float, open: Float): Int {
        var i = from
        var used = 0f
        val most = if (open > 0f) 12 else look.lines / 2 + 2
        while (i + step in lines.indices && abs(i + step - from) <= most && used < height / 2 + gap) {
            i += step
            used += height(i, head) + gap
        }
        return i
    }

    private inner class Arrangement(val head: Float, val middle: Float) {
        private val known = HashMap<Int, Float>()
        private val base = floor(head).toInt().coerceIn(0, lines.lastIndex)

        fun centre(i: Int): Float = known.getOrPut(i) {
            when {
                i == base -> {
                    val f = head - base
                    if (base < lines.lastIndex) middle - f * (height(base, head) / 2 + gap + height(base + 1, head) / 2)
                    else middle - f * height(base, head)
                }
                i > base -> centre(i - 1) + height(i - 1, head) / 2 + gap + height(i, head) / 2
                else -> centre(i + 1) - height(i + 1, head) / 2 - gap - height(i, head) / 2
            }
        }
    }

    private fun word(canvas: android.graphics.Canvas, i: Int, k: Int, head: Float, centre: Float, mood: Mood, open: Float, position: Long, pose: Pose) {
        val place = i - head
        val a = floor(place).toInt()
        val t = place - a
        val from = style(a)
        val to = style(a + 1)
        val alpha = mix(from.alpha, to.alpha, t) * shown(place, open) * pose.alpha
        if (alpha < 0.01f) return
        val la = lay(i, a)
        val lb = lay(i, a + 1)
        val q = (t * 20).roundToInt() / 20f
        val paint = Flex.paint(
            mix(from.size, to.size, q), mix(from.weight, to.weight, q), mix(from.width, to.width, q), mix(from.round, to.round, q), mix(from.slant, to.slant, q),
        )
        paint.textSize = mix(from.size * la.scale, to.size * lb.scale, t) * px
        paint.letterSpacing = mix(from.spacing, to.spacing, t)
        val close = (1f - abs(place)).coerceIn(0f, 1f)
        val x = mix(la.x[k], lb.x[k], t) + if (look.sung && look.fill && close > 0f && !lines[i].rest) aside(i, k, lay(i, 0), position, close) else 0f
        val w = mix(la.w[k], lb.w[k], t).coerceAtLeast(1f)
        val y = centre + mix(la.y[k], lb.y[k], t)

        val (a0, a1) = from.tint.ends(mood)
        val (b0, b1) = to.tint.ends(mood)
        val left = mixColor(a0, b0, t)
        val right = mixColor(a1, b1, t)
        val c0 = mixColor(left, right, x / width)
        val c1 = mixColor(left, right, (x + w) / width)

        val word = lines[i].words[k]
        if (word.back) paint.textSize *= BACK
        val near = close
        val fills = word.start >= 0 && (look.fill || lines[i].rest) && place > -0.98f && near > 0f
        var lit = 1f
        paint.alpha = 255
        val home = lay(i, 0)
        val half = look.now.size * px * home.scale * EDGE / home.w[k].coerceAtLeast(1f)
        val at = if (!fills) 9f else (sweeps(i)[home.row[k]]!!.at((position - lines[i].start).toFloat()) - along(i, home, k)) / home.w[k].coerceAtLeast(1f)
        val dim = mix(1f, 0.32f, near)
        fun shade(c: Int, u: Float): Int {
            val on = ((at - u) / (2 * half) + 0.5f).coerceIn(0f, 1f)
            return C.argb((255 * mix(dim, 1f, on)).roundToInt(), C.red(c), C.green(c), C.blue(c))
        }
        if (at - half >= 1f || at + half <= 0f) {
            lit = if (at + half <= 0f) dim else 1f
            if (c0 == c1) { paint.shader = null; paint.color = c0 } else paint.shader = LinearGradient(x, 0f, x + w, 0f, c0, c1, Shader.TileMode.CLAMP)
        } else {
            val e0 = (at - half).coerceIn(0f, 0.998f)
            val e1 = (at + half).coerceIn(e0 + 0.001f, 0.999f)
            fun col(u: Float) = shade(mixColor(c0, c1, if (rtl[i]) 1f - u else u), u)
            paint.shader = LinearGradient(
                if (rtl[i]) x + w else x, 0f, if (rtl[i]) x else x + w, 0f,
                intArrayOf(col(0f), col(e0), col(e1), col(1f)), floatArrayOf(0f, e0, e1, 1f), Shader.TileMode.CLAMP,
            )
        }
        if (fills && look.sung && !lines[i].rest && position > word.start - 200) {
            sing(canvas, i, k, paint, x, y, w, alpha, near, lit, position, pose, centre, mood)
            return
        }
        if (fills && look.held && !lines[i].rest && word.end - word.start >= HELD) glow(canvas, word, paint, x, y, alpha * near, position)
        if (alpha * lit < 1f) paint.alpha = (255 * alpha * lit).roundToInt()
        paint.textAlign = Paint.Align.LEFT
        if (pose === still) { canvas.drawText(word.text, x, y, paint); return }
        paint.maskFilter = if (pose.blur > 0.4f) BlurMaskFilter(pose.blur, BlurMaskFilter.Blur.NORMAL) else null
        canvas.save()
        canvas.scale(pose.scale, pose.scale, if (look.left) 0f else width / 2, centre)
        canvas.drawText(word.text, x, y + pose.rise, paint)
        canvas.restore()
        paint.maskFilter = null
    }

    private val none = FloatArray(64)

    private fun grown(i: Int, k: Int, position: Long, near: Float): FloatArray {
        val word = lines[i].words[k]
        val long = (word.end - word.start).toFloat().coerceAtLeast(1f)
        val held = Letters.held(long.toLong())
        val cut = cut(i, k)
        val n = cut.sung.text.size
        val fall = 320f + 260f * held
        if (held == 0f || position < word.start || position > word.end + fall) return if (n <= 64) none else FloatArray(n)
        val rest = 1f - ((position - word.end) / fall).coerceIn(0f, 1f)
        val gone = rest * rest * (3 - 2 * rest)
        return FloatArray(n) { j ->
            val t = ((position - word.start - cut.sung.begins[j] * long) / (long * 0.45f).coerceIn(180f, 700f)).coerceIn(0f, 1f)
            held * cut.sung.weight[j] * (1f - (1f - t) * (1f - t)) * gone * near
        }
    }

    private fun aside(i: Int, k: Int, l: Laid, position: Long, near: Float): Float {
        var before = 0f
        var all = 0f
        for (m in lines[i].words.indices) {
            val word = lines[i].words[m]
            if (l.row[m] != l.row[k] || word.start < 0 || position < word.start || position > word.end + 600) continue
            val g = grown(i, m, position, near)
            if (g === none) continue
            val cut = cut(i, m)
            var more = 0f
            for (j in cut.sung.text.indices) more += l.w[m] * (cut.at[j + 1] - cut.at[j]) * g[j] * SWELL
            all += more
            if (m < k) before += more else if (m == k) before += more / 2
        }
        val way = if (look.left) before else before - all / 2
        return if (rtl[i]) -way else way
    }

    private val lights = HashMap<Mood, IntArray>()

    private class Halo(letter: String, paint: Paint, part: Float) {
        private val size = paint.textSize
        private val blur = size * part
        private val step = (size * 0.24f / 5f).coerceIn(1f, 4f)
        private val room = blur * 1.75f + 2f
        private val box = android.graphics.Rect().also { paint.getTextBounds(letter, 0, letter.length, it) }
        private val left = box.left - room
        private val top = box.top - room
        private val image = android.graphics.Bitmap.createBitmap(
            floor((box.width() + 2 * room) / step).toInt() + 1, floor((box.height() + 2 * room) / step).toInt() + 1, android.graphics.Bitmap.Config.ALPHA_8,
        ).also {
            val canvas = android.graphics.Canvas(it)
            canvas.scale(1f / step, 1f / step)
            canvas.translate(-left, -top)
            paint.maskFilter = BlurMaskFilter(blur, BlurMaskFilter.Blur.NORMAL)
            canvas.drawText(letter, 0f, 0f, paint)
        }
        private val spot = android.graphics.RectF()

        fun draw(canvas: android.graphics.Canvas, x: Float, y: Float, now: Float, paint: Paint) {
            val s = now / size
            spot.set(x + left * s, y + top * s, x + (left + image.width * step) * s, y + (top + image.height * step) * s)
            canvas.drawBitmap(image, null, spot, paint)
        }
    }

    private val halos = HashMap<String, Halo>()

    private fun halo(letter: String, wide: Boolean): Halo {
        if (halos.size > 240) halos.clear()
        val now = look.now
        return halos.getOrPut(if (wide) "$letter " else letter) { Halo(letter, Paint(Flex.paint(now.size, now.weight, now.width, now.round, now.slant)).apply {
            textSize = now.size * px; shader = null; color = -1; blendMode = null; textAlign = Paint.Align.LEFT
        }, if (wide) 0.75f else 0.24f) }
    }

    private fun sing(canvas: android.graphics.Canvas, i: Int, k: Int, paint: Paint, x: Float, y: Float, w: Float, alpha: Float, near: Float, lit: Float, position: Long, pose: Pose, centre: Float, mood: Mood) {
        val word = lines[i].words[k]
        val cut = cut(i, k)
        val n = cut.sung.text.size
        val long = (word.end - word.start).toFloat().coerceAtLeast(1f)
        val size = paint.textSize
        val held = Letters.held(long.toLong())
        val grow = grown(i, k, position, near)
        var wider = 0f
        for (j in 0 until n) wider += w * (cut.at[j + 1] - cut.at[j]) * grow[j] * SWELL
        val keep = (255 * (alpha * lit).coerceAtMost(1f)).roundToInt()
        paint.textAlign = Paint.Align.LEFT
        canvas.save()
        if (pose !== still) { canvas.translate(0f, pose.rise); canvas.scale(pose.scale, pose.scale, if (look.left) 0f else width / 2, centre) }
        val soft = if (pose.blur > 0.4f) BlurMaskFilter(pose.blur, BlurMaskFilter.Blur.NORMAL) else null
        val ink = paint.shader
        val colour = paint.color
        val now = (position - word.start).toFloat()
        fun flare(j: Int): Float {
            val since = now - cut.sung.begins[j] * long
            val pass = if (!look.voice || since < -90f) 0f else if (since < 60f) (since + 90f) / 150f else kotlin.math.exp(-(since - 60f) / 420f)
            return maxOf(if (look.held && held > 0.04f) grow[j] else 0f, 0.9f * pass * near)
        }
        val glows = look.voice && now < long + 1_800f || look.held && held > 0.04f
        for (pass in (if (glows) 0 else 1)..1) {
            var push = -wider / 2
            for (j in 0 until n) {
                val from = x + w * cut.at[j]
                val wide = w * (cut.at[j + 1] - cut.at[j])
                val more = wide * grow[j] * SWELL
                val up = ((position - word.start - cut.sung.begins[j] * long + 60f) / 620f).coerceIn(0f, 1f)
                val rise = size * near * (LIFT * (1f - (1f - up) * (1f - up) * (1f - up)) + 0.05f * grow[j])
                val flare = if (pass == 0) flare(j) else 0f
                if (pass == 1 || flare > 0.04f) {
                    canvas.save()
                    canvas.translate(push + more / 2, -rise)
                    val s = 1f + SWELL * grow[j]
                    canvas.scale(s, s, from + wide / 2, y - size * 0.1f)
                    if (pass == 0) {
                        val three = lights.getOrPut(mood) { apart(mood) }
                        val turn = ((j + 0.5f) / n + (position - word.start) / 2_400f) % 1f * 3f
                        val c = mixColor(three[turn.toInt() % 3], three[(turn.toInt() + 1) % 3], turn - floor(turn))
                        paint.shader = null
                        paint.color = c
                        paint.alpha = (255 * flare * alpha).roundToInt().coerceAtMost(255)
                        paint.blendMode = android.graphics.BlendMode.SCREEN
                    } else {
                        paint.blendMode = null
                        paint.shader = ink
                        paint.color = colour
                        paint.alpha = keep
                        paint.maskFilter = soft
                    }
                    if (pass == 0) {
                        halo(cut.sung.text[j], false).draw(canvas, from, y, size, paint)
                        val wider = halo(cut.sung.text[j], true)
                        wider.draw(canvas, from, y, size, paint)
                        wider.draw(canvas, from, y, size, paint)
                    } else {
                        canvas.drawText(cut.sung.text[j], from, y, paint)
                        if (glows && soft == null) {
                            val hot = flare(j)
                            if (hot > 0.04f) {
                                paint.shader = null
                                paint.color = -1
                                paint.alpha = (165 * hot * alpha * lit).roundToInt().coerceIn(0, 255)
                                canvas.drawText(cut.sung.text[j], from, y, paint)
                            }
                        }
                    }
                    canvas.restore()
                }
                push += more
            }
        }
        canvas.restore()
        paint.maskFilter = null
        paint.blendMode = null
    }

    private fun glow(canvas: android.graphics.Canvas, word: com.riiick.aolyrics.core.Word, paint: Paint, x: Float, y: Float, alpha: Float, position: Long) {
        val long = (word.end - word.start).toFloat()
        val up = ((position - word.start) / minOf(long, 1_600f)).coerceIn(0f, 1f)
        val down = 1f - ((position - word.end) / 500f).coerceIn(0f, 1f)
        val g = up * up * (3 - 2 * up) * down * (long / 2_200f).coerceIn(0.5f, 1f)
        if (g < 0.02f) return
        paint.maskFilter = BlurMaskFilter(paint.textSize * 0.2f, BlurMaskFilter.Blur.NORMAL)
        paint.alpha = (200 * g * alpha).roundToInt()
        canvas.drawText(word.text, x, y, paint)
        paint.maskFilter = null
        paint.alpha = 255
    }
}

private class Move(val from: Float, val to: Float, val start: Long)

private const val TURN = 0.4f

private const val STAGGER = 0.5f

private fun ease(t: Float): Float {
    val x = t.coerceIn(0f, 1f)
    return if (x < 0.5f) 4 * x * x * x else 1 - (-2 * x + 2).let { it * it * it } / 2
}

private fun spring(t: Float, swing: Float): Float = when {
    t <= 0f -> 0f
    t >= 1.6f -> 1f
    else -> 1f - exp(-5.2f * t) * cos(swing * PI.toFloat() * t)
}

@Composable
fun LyricsStage(
    lines: List<Line>,
    look: Look,
    mood: Mood,
    modifier: Modifier = Modifier,
    playing: Boolean = true,
    follow: Boolean = true,
    position: () -> Long,
    onSeek: ((Long) -> Unit)? = null,
    onRole: ((Role) -> Unit)? = null,
    onTap: () -> Unit = {},
    onTwice: (() -> Unit)? = null,
    tapSeeks: Boolean = true,
    calm: Boolean = false,
) {
    if (lines.isEmpty()) return
    val density = LocalDensity.current
    var frame by remember { mutableLongStateOf(0L) }
    var move by remember(lines) { mutableStateOf(Move(0f, 0f, 0L)) }
    var browse by remember(lines) { mutableStateOf<Float?>(null) }
    var touched by remember { mutableLongStateOf(0L) }
    val open by animateFloatAsState(if (browse != null) 1f else 0f, tween(420), label = "open")
    val settings by rememberUpdatedState(look)
    val clock by rememberUpdatedState(position)
    val tap by rememberUpdatedState(onTap)
    val twice by rememberUpdatedState(onTwice)
    val holder = remember { arrayOfNulls<Painter>(1) }
    val field = LocalField.current
    val spot = remember { arrayOf(Rect.Zero) }
    val was = remember(lines) { floatArrayOf(Float.NaN) }
    val then = remember(lines) { longArrayOf(0L) }
    val struck = remember(lines) { intArrayOf(-1) }
    val boxed = LocalBoxed.current
    val self = remember(lines) { Any() }
    DisposableEffect(self) { onDispose { if (!boxed) field.unclear() } }

    fun progress(now: Long, across: Float, word: Int): Float {
        val m = move
        val t = (now - m.start).toFloat() / settings.flowMs
        return when (settings.flow) {
            Flow.MELT -> ease(t)
            Flow.RIPPLE -> spring(t - across.coerceIn(0f, 1f) * STAGGER, 0.9f)
            Flow.BOUNCE -> spring(t, 1.5f)
            Flow.SCATTER -> spring(t - ((word * 2654435761L ushr 8) % 7) / 6f * STAGGER, 0.9f)
            Flow.CUT -> 1f
            Flow.FADE, Flow.FOCUS, Flow.ZOOM, Flow.RISE -> if (t < TURN) 0f else 1f
        }
    }
    fun head(now: Long, across: Float = 0f, word: Int = 0): Float = browse ?: move.let { mix(it.from, it.to, progress(now, across, word)) }
    fun pose(now: Long, across: Float): Pose {
        val flow = settings.flow
        val t = (now - move.start).toFloat() / settings.flowMs
        if (!flow.swaps || browse != null || move.from == move.to || t >= 1.6f) return still
        val out = (t / TURN).coerceIn(0f, 1f)
        val into = ((t - TURN) / (1f - TURN)).coerceIn(0f, 1f)
        val leaving = t < TURN
        val soft = if (leaving) 1f - out * out else 1f - (1f - into) * (1f - into)
        val unit = density.density
        return when (flow) {
            Flow.FOCUS -> Pose(soft, blur = (1f - soft) * 16f * unit)
            Flow.ZOOM -> Pose(soft, scale = if (leaving) 1f + 0.12f * out * out else 0.78f + 0.22f * spring((t - TURN) * 1.4f, 1.4f))
            Flow.RISE -> if (leaving) Pose(soft, rise = -10f * unit * out * out) else {
                Pose(soft, rise = 26f * unit * (1f - into) * (1f - into) * (1f - into))
            }
            else -> Pose(soft)
        }
    }
    fun tail() = when (settings.flow) {
        Flow.CUT -> 0f
        Flow.RIPPLE, Flow.SCATTER -> 2.1f
        Flow.BOUNCE, Flow.ZOOM, Flow.RISE -> 1.65f
        else -> 1.05f
    }

    val picked = remember { arrayOf(look.flow) }
    LaunchedEffect(look.flow) {
        if (picked[0] == look.flow) return@LaunchedEffect
        picked[0] = look.flow
        val to = move.to
        if (lines.size > 1 && browse == null) move = Move(if (to >= 1f) to - 1f else to + 1f, to, SystemClock.uptimeMillis())
    }
    val pace = LocalPace.current
    val owner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    LaunchedEffect(lines, playing, follow, look.offset, look.flow, look.flowMs, pace) {
        var first = move.start == 0L
        var drawn = Long.MIN_VALUE
        var moved = true
        while (true) {
            owner.seen()
            val now = SystemClock.uptimeMillis()
            val at = clock() + settings.offset
            val here = if (follow) Lyrics.indexAt(lines, at).coerceAtLeast(0) else 0
            val sung = lines[here].words.maxOfOrNull { it.end } ?: 0
            val next = lines.getOrNull(here + 1)?.start ?: at
            val want = if (follow && settings.flow != Flow.CUT) (settings.flowMs * 0.45f).toLong().coerceAtMost(420) else 0
            val lead = if (sung > 0 && settings.fill) minOf(want, maxOf(next - sung, 60)) else want
            val index = if (follow) Lyrics.indexAt(lines, at + lead).coerceAtLeast(0) else 0
            if (browse != null && now - touched > 3_500) { move = Move(browse!!, index.toFloat(), now); browse = null }
            if (browse == null && index.toFloat() != move.to) {
                val from0 = head(now, 0f)
                val from = if (abs(from0 - index) > 2.5f) index + (if (from0 < index) -1.5f else 1.5f) else from0
                move = if (first) Move(index.toFloat(), index.toFloat(), now - 60_000) else Move(from, index.toFloat(), now)
            }
            first = false
            val moving = now - move.start < settings.flowMs * tail() || browse != null || open > 0f
            val line = lines[index]
            val filling = playing && follow && line.timed && (settings.fill || line.rest) && at > line.start - 500 && at < maxOf(line.end, line.words.maxOf { it.end }) + 600
            val place = head(now)
            val went = place - was[0]
            was[0] = place
            val gone = (now - then[0]) / 1000f
            then[0] = now
            if (follow && abs(went) in 0.001f..1.2f) {
                val dy = -went * (settings.next.size * 1.2f + 40f) * density.density
                field.sweep(spot[0].translate(-field.origin), 0f, dy, 0f, dy, gone, gain = 0.5f, reach = 56f)
            }
            if (moving || moved || at != drawn) frame = now
            moved = moving
            drawn = at
            if (follow && playing && settings.voice && settings.fill && browse == null) holder[0]?.takeIf { it.lines === lines }?.voice(index, at)?.let { v ->
                val where = Offset(v.x, v.y) + spot[0].topLeft
                field.say(where, v.strength)
                if (v.word != struck[0]) {
                    struck[0] = v.word
                    if (!boxed) field.knock(where - field.origin, 12f + 30f * v.held, (70f + 60f * v.held) * density.density)
                }
            }
            if (moving) withFrameNanos { }
            else if (filling) {
                pace.next()
            }
            else if (playing && follow) {
                val then = lines.getOrNull(index + 1)?.start ?: (at + 1_000)
                delay((then - at - lead).coerceIn(16, 500))
            } else delay(250)
        }
    }

    Canvas(
        modifier
            .onGloballyPositioned { spot[0] = Rect(it.positionInRoot(), it.size.toSize()) }
            .graphicsLayer()
            .semantics { contentDescription = lines[move.to.roundToInt().coerceIn(0, lines.lastIndex)].text }
            .pointerInput(lines, onTwice != null, tapSeeks) {
                detectTapGestures(onDoubleTap = twice?.let { act -> { _ -> act() } }) { p ->
                    val painter = holder[0]
                    val hit = painter?.centres?.entries?.firstOrNull { abs(p.y - it.value.first) <= it.value.second / 2 + painter.gap / 2 }?.key
                    val role = hit?.let { (it - move.to.roundToInt()).let { d -> if (d < 0) Role.PREV else if (d > 0) Role.NEXT else Role.NOW } }
                    when {
                        onRole != null && role != null -> onRole(role)
                        hit != null && onSeek != null && follow && (browse != null || tapSeeks && role != Role.NOW) -> {
                            move = Move(head(SystemClock.uptimeMillis(), 0f), hit.toFloat(), SystemClock.uptimeMillis())
                            browse = null
                            onSeek(lines[hit].start - settings.offset)
                        }
                        else -> tap()
                    }
                }
            }
            .then(
                if (onSeek == null || !follow) Modifier else Modifier.pointerInput(lines) {
                    detectVerticalDragGestures(
                        onDragStart = { touched = SystemClock.uptimeMillis(); browse = head(SystemClock.uptimeMillis(), 0f) },
                    ) { change, dy ->
                        change.consume()
                        touched = SystemClock.uptimeMillis()
                        val step = (settings.next.size * 1.2f + 18f) * density.density
                        browse = ((browse ?: move.to) - dy / step).coerceIn(-0.4f, lines.lastIndex + 0.4f)
                        frame = touched
                    }
                },
            ),
    ) {
        val now = frame
        val painter = holder[0]?.takeIf { it.lines === lines && it.look == look && it.width == size.width }
            ?: Painter(lines, look, size.width, density.density * density.fontScale, density.density * 14).also { holder[0] = it }
        val at = clock() + look.offset
        drawIntoCanvas { painter.draw(it.nativeCanvas, size.height, mood, { across, word -> head(now, across, word) }, open, at) { across -> pose(now, across) } }
if (!boxed && follow) {
            val all = painter.extents(head(now)).values
            if (all.isNotEmpty()) field.clear(Rect(all.minOf { it.left }, all.minOf { it.top }, all.maxOf { it.right }, all.maxOf { it.bottom }).translate(spot[0].topLeft), spot[0].bottom)
        }
    }
}
