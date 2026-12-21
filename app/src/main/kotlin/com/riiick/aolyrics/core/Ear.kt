package com.riiick.aolyrics.core

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.media.audiofx.Visualizer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.sqrt

object Ear {
    @Volatile var low = 0f; private set
    @Volatile var high = 0f; private set
    @Volatile var hears = false; private set

    fun allowed(context: Context) = context.checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED

    internal class Band {
        private var floor = 0f
        private var peak = 1e-4f
        private var mean = 0f
        private var biggest = 0.02f
        var out = 0f
        var hit = 0f
        fun feed(v: Float, dt: Float, fall: Float) {
            fun k(seconds: Float) = 1 - exp(-dt / seconds)
            peak = maxOf(v, peak - (peak - floor) * k(3f))
            floor += (v - floor) * k(0.8f)
            val level = ((v - floor) / (peak - floor + 1e-4f)).coerceIn(0f, 1f)
            val jump = (v - mean).coerceAtLeast(0f)
            mean += (v - mean) * k(if (v > mean) 0.12f else 0.07f)
            biggest = maxOf(jump, biggest - biggest * k(4f), 0.004f)
            hit = (jump / biggest).coerceAtMost(1f)
            val x = maxOf((jump / biggest).coerceAtMost(1f).pow(1.3f), 0.45f * level.pow(1.6f))
            out = if (x > out) out + (x - out) * k(0.012f) else out * exp(-dt / fall)
        }
    }

    fun sung(lines: List<Line>, from: Long, to: Long): Float {
        var hit = 0f
        for (i in maxOf(0, Lyrics.indexAt(lines, from) - 1)..Lyrics.indexAt(lines, to)) {
            val line = lines[i]
            if (line.rest) continue
            if (line.start > from && line.start <= to) hit = 1f
            line.words.forEachIndexed { n, w ->
                if (w.start > from && w.start <= to) hit = maxOf(hit, if (n == 0) 1f else (0.35f + (w.end - w.start) / 900f).coerceIn(0.35f, 0.85f))
            }
        }
        return hit
    }

    suspend fun listen() { while (true) { attend(); delay(300) } }

    private suspend fun attend() = withContext(Dispatchers.Default) {
        val v = runCatching { Visualizer(0) }.getOrNull()
        var quiet = 0f
        var sungTo = Long.MAX_VALUE
        var beats = 0
        try {
            if (v != null) {
                v.enabled = false
                v.captureSize = Visualizer.getCaptureSizeRange()[1]
                v.scalingMode = Visualizer.SCALING_MODE_NORMALIZED
                v.measurementMode = Visualizer.MEASUREMENT_MODE_PEAK_RMS
                v.enabled = true
            }
            val fft = ByteArray(v?.captureSize ?: 2)
            val meter = Visualizer.MeasurementPeakRms()
            val wave = ByteArray(v?.captureSize ?: 2)
            val spectrum = Spectrum(wave.size)
            val energy = FloatArray(wave.size / 2)
            val before = FloatArray(4)
            var looks = 0
            var asPlayed = false
            val hz = if (v == null) 0f else v.samplingRate / 1000f / v.captureSize
            val lowBand = Band()
            val highBand = Band()
            var last = System.nanoTime()
            val talks = android.util.Log.isLoggable("AOLyrics", android.util.Log.DEBUG)
            var turn = 0
            var refused = 0
            while (isActive && refused < 25) {
                delay(if (Thump.on) 10 else 20)
                if (v != null) {
                    val m = v.getMeasurementPeakRms(meter)
                    if (m != Visualizer.SUCCESS) { refused++; if (talks) android.util.Log.d("AOLyrics", "meter $m"); continue }
                    val want = Thump.on && meter.mPeak > (if (asPlayed) -2_900 else -2_600)
                    if (want != asPlayed) { asPlayed = want; Thump.fresh(); v.scalingMode = if (want) Visualizer.SCALING_MODE_AS_PLAYED else Visualizer.SCALING_MODE_NORMALIZED }
                    val r = if (Thump.on) v.getWaveForm(wave) else v.getFft(fft)
                    if (r != Visualizer.SUCCESS) { refused++; if (talks) android.util.Log.d("AOLyrics", "sound $r as played $asPlayed peak ${meter.mPeak}"); continue }
                    refused = 0
                    if (Thump.on) spectrum.of(wave, energy) else for (k in 1 until energy.size) { val a = fft[2 * k].toInt(); val b = fft[2 * k + 1].toInt(); energy[k] = (a * a + b * b).toFloat() }
                }
                val now = System.nanoTime()
                val dt = ((now - last) / 1e9f).coerceAtMost(0.2f)
                last = now
                var lows = 0f
                var highs = 0f
                var mids = 0f
                var tops = 0f
                var all = 1f
                var deep = 0f
                var body = 0f
                for (k in 1 until energy.size) {
                    val e = energy[k]
                    val f = k * hz
                    all += e
                    if (f < 130f) deep += e else if (f in 170f..900f) body += e
                    if (f in 1_200f..5_000f) mids += e else if (f in 7_000f..16_000f) tops += e
                    if (f < 100f) lows += e else if (f < 200f) lows += 0.7f * e else if (f in 800f..2_500f) highs += 0.3f * e else if (f in 2_500f..16_000f) highs += e
                }
                val loud = if (v == null || meter.mRms <= -9_000) 0f else 10f.pow(meter.mRms / 2_000f)
                quiet = if (loud > 0f) 0f else quiet + dt
                if (loud > 0f) hears = true
                if (quiet > 1f) {
                    val at = Player.position() + Store.look.value.offset
                    val lines = (Player.found.value as? Found.Synced)?.lines.orEmpty()
                    val step = at > sungTo && at - sungTo < 1_000
                    val hit = if (step) sung(lines, sungTo, at) else 0f
                    val grid = Tempo.grid(Player.track.value, lines)
                    if (grid != null) {
                        val n = grid.count(at)
                        val beat = if (step && n != grid.count(sungTo)) (if (Math.floorMod(n, 4L) == 0L) 1f else 0.7f) else 0f
                        low = maxOf(low * exp(-dt / 0.42f), beat * 0.9f)
                        high = maxOf(high * exp(-dt / 0.32f), hit * 0.8f)
                    } else {
                        if (hit > 0f) beats++
                        low = maxOf(low * exp(-dt / 0.42f), if (hit == 1f || beats % 2 == 0) hit * 0.9f else 0f)
                        high = maxOf(high * exp(-dt / 0.32f), if (hit < 1f && beats % 2 == 1) hit * 0.9f else 0f)
                    }
                    sungTo = at
                    hears = lines.isNotEmpty() || grid != null
                    if (talks && ++turn % 5 == 0) android.util.Log.d("AOLyrics", "low %.2f high %.2f words".format(low, high))
                    continue
                }
                if (Thump.on && loud > 0f) {
                    val scale = if (asPlayed) 1f else 2_000f * loud / sqrt(all)
                    before[looks++ % 4] = deep
                    Thump.hear(sqrt(if (asPlayed) deep else before.max()) * scale, sqrt(body) * scale, sqrt(mids) * scale, sqrt(tops) * scale, loud, dt)
                }
                val fall = 0.45f - 0.27f * Store.look.value.react
                lowBand.feed(sqrt(lows / all) * loud, dt, fall)
                highBand.feed(sqrt(highs / all) * loud, dt, fall)
                if (loud > 0f) Tempo.hear(lowBand.hit + 0.4f * highBand.hit, android.os.SystemClock.uptimeMillis())
                low = lowBand.out
                high = highBand.out
                if (talks && ++turn % 5 == 0) android.util.Log.d("AOLyrics", "low %.2f high %.2f loud %.3f pace %.0f".format(low, high, loud, Tempo.pace))
            }
        } catch (e: RuntimeException) {
            android.util.Log.w("AOLyrics", "stopped listening", e)
        } finally {
            runCatching { v?.enabled = false }
            v?.release()
            low = 0f
            high = 0f
            hears = false
        }
    }
}

internal class Spectrum(private val n: Int) {
    private val fade = FloatArray(n) { (0.5 - 0.5 * kotlin.math.cos(2 * Math.PI * it / n)).toFloat() }
    private val cos = FloatArray(n / 2) { kotlin.math.cos(2 * Math.PI * it / n).toFloat() }
    private val sin = FloatArray(n / 2) { kotlin.math.sin(2 * Math.PI * it / n).toFloat() }
    private val re = FloatArray(n)
    private val im = FloatArray(n)
    private val bits = Integer.numberOfTrailingZeros(n)

    fun of(wave: ByteArray, energy: FloatArray) {
        for (i in 0 until n) { re[Integer.reverse(i) ushr (32 - bits)] = ((wave[i].toInt() and 255) - 128) * fade[i]; im[i] = 0f }
        var half = 1
        while (half < n) {
            val step = n / (2 * half)
            for (from in 0 until n step 2 * half) for (k in 0 until half) {
                val a = from + k
                val b = a + half
                val x = re[b] * cos[k * step] + im[b] * sin[k * step]
                val y = im[b] * cos[k * step] - re[b] * sin[k * step]
                re[b] = re[a] - x; im[b] = im[a] - y
                re[a] += x; im[a] += y
            }
            half *= 2
        }
        for (k in energy.indices) energy[k] = re[k] * re[k] + im[k] * im[k]
    }
}
