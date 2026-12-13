package com.riiick.aolyrics.core

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioDeviceInfo
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTimestamp
import android.media.AudioTrack
import android.os.Process
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.VibratorManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

class Rhythm {
    val kick = FloatArray(SIZE)
    val snap = FloatArray(SIZE)
    val bass = FloatArray(SIZE)
    @Volatile var last = -1L; private set
    private var first = 0L
    @Volatile var period = 0; private set
    @Volatile var sure = 0f; private set

    fun slot(step: Long) = (step % SIZE).toInt()

    fun put(ms: Long, kick: Float, snap: Float, bass: Float) {
        val step = ms / STEP
        if (last < 0 || step - last > 100 || step < last) { clear(); first = step; last = step - 1 }
        for (s in last + 1..step) { val i = slot(s); this.kick[i] = 0f; this.snap[i] = 0f; this.bass[i] = bass }
        val i = slot(step)
        this.kick[i] = maxOf(this.kick[i], kick); this.snap[i] = maxOf(this.snap[i], snap); this.bass[i] = bass
        last = step
    }

    fun clear() { kick.fill(0f); snap.fill(0f); bass.fill(0f); last = -1; period = 0; sure = 0f }

    fun find() {
        val have = last - first + 1
        if (have < SPAN + SHORT) { sure = 0f; return }
        val n = minOf(have, SIZE.toLong()).toInt()
        val raw = FloatArray(n) { k -> val i = slot(last - n + 1 + k); kick[i] + 0.6f * snap[i] }
        val e = FloatArray(n) { k -> var s = 0f; for (d in -3..3) if (k + d in 0 until n) s += raw[k + d] * (1f - kotlin.math.abs(d) / 4f); s }
        var own = 0f
        for (k in n - SPAN until n) own += e[k] * e[k]
        var best = 0f
        var at = 0
        for (lag in SHORT..minOf(LONG, n - SPAN)) {
            var both = 0f
            var other = 0f
            for (k in n - SPAN until n) { both += e[k] * e[k - lag]; other += e[k - lag] * e[k - lag] }
            val r = if (own < 0.5f || other < 0.5f) 0f else both / sqrt(own * other)
            if (r > best + 0.02f) { best = r; at = lag }
        }
        period = at
        sure = best
    }

    fun ahead(of: FloatArray, step: Long): Float {
        if (period == 0) return 0f
        var s = step
        while (s > last) s -= period
        return if (s < first || last - s >= SIZE) 0f else of[slot(s)]
    }

    companion object {
        const val STEP = 10L
        private const val SIZE = 1200
        private const val SPAN = 400
        private const val SHORT = 30
        private const val LONG = 500
    }
}

class Strikes(private val rest: Float, private val least: Float) {
    private var mean = 0f
    private var biggest = 0f
    private var since = 9f
    fun feed(v: Float, dt: Float): Float {
        val jump = (v - mean).coerceAtLeast(0f)
        mean += (v - mean) * (1 - exp(-dt / 0.06f))
        biggest = maxOf(jump, biggest * exp(-dt / 20f), 1e-4f)
        since += dt
        val x = jump / biggest
        if (x < least || since < rest) return 0f
        since = 0f
        return x.pow(0.7f)
    }
}

class Cracks {
    private val mean = FloatArray(3)
    private val biggest = FloatArray(3) { 1e-4f }
    private var since = 9f
    fun feed(body: Float, mid: Float, top: Float, dt: Float): Float {
        var x = 1f
        for (b in 0..2) {
            val v = when (b) { 0 -> body; 1 -> mid; else -> top }
            val jump = (v - mean[b]).coerceAtLeast(0f)
            mean[b] += (v - mean[b]) * (1 - exp(-dt / 0.06f))
            biggest[b] = maxOf(jump, biggest[b] * exp(-dt / 20f), 1e-4f)
            x *= jump / biggest[b]
        }
        x = x.pow(1f / 3)
        since += dt
        if (x < 0.4f || since < 0.11f) return 0f
        since = 0f
        return x.pow(0.7f)
    }
}

object Thump {
    @Volatile var on = false; private set
    private val rhythm = Rhythm()
    private var kicks = Strikes(0.11f, 0.38f)
    private var snaps = Cracks()
    private var top = 1e-4f
    private var deep = 1e-4f
    @Volatile private var heardAt = 0L
    @Volatile private var again = 0L
    private var looked = 0L
    private var talks = false

    fun touched() { if (on) again = SystemClock.elapsedRealtime() + 130 }

    fun fresh() { kicks = Strikes(0.11f, 0.38f); snaps = Cracks(); deep = 1e-4f }

    fun hear(low: Float, body: Float, mid: Float, high: Float, loud: Float, dt: Float) {
        top = maxOf(loud, top * exp(-dt / 20f), 1e-4f)
        deep = maxOf(low, deep * exp(-dt / 6f), 1e-4f)
        val force = (loud / top).pow(0.6f)
        val now = SystemClock.elapsedRealtime()
        val k = force * kicks.feed(low, dt)
        val s = force * snaps.feed(body, mid, high, dt)
        rhythm.put(now - 15, k, s, force * (low / deep).pow(1.5f))
        if (now - looked > 500) { looked = now; rhythm.find() }
        if (talks && k + s > 0) android.util.Log.d("AOLyrics", "struck %d k %.2f s %.2f repeat %d sure %.2f".format(now, k, s, rhythm.period * Rhythm.STEP, rhythm.sure))
        heardAt = now
    }

    private class Motor(val rate: Int) {
        private var turn = 0.0
        private var kick = 0f; private var kickAge = 9f; private var fade = 0.04f
        private var snap = 0f; private var snapAge = 9f
        fun kick(s: Float, length: Float) { kick = s; kickAge = 0f; fade = 0.028f + 0.042f * length }
        fun snap(s: Float) { snap = s; snapAge = 0f }
        val still get() = kickAge > 0.15f && snapAge > 0.05f
        fun fill(out: FloatArray, force: Float) {
            val dt = 1f / rate
            if (kickAge > 0.25f && snapAge > 0.05f) { out.fill(0f); kickAge += dt * out.size / 2; snapAge += dt * out.size / 2; return }
            val hold = force.coerceIn(0f, 1f).pow(1.5f)
            val first = force.coerceIn(0f, 1f).pow(1.7f)
            for (i in 0 until out.size / 2) {
                turn += PEAK / rate
                if (turn > 1) turn -= 1.0
                var a = 0f
                var push = 0f
                if (kickAge < 0.25f) {
                    a = ((0.03f + 0.17f * kick) * kick * exp(-kickAge / fade) - 0.02f).coerceAtLeast(0f)
                    if (kickAge < 0.011f) push = kick * kick
                }
                if (snapAge < 0.024f) push = if (snapAge < 0.011f) maxOf(push, 0.75f * snap) else if (kickAge > 0.03f) -0.5f * snap else push
                val v = a * hold + push * first
                kickAge += dt; snapAge += dt
                out[2 * i + 1] = (v * sin(2 * PI * turn)).toFloat().coerceIn(-1f, 1f)
            }
        }
    }

    suspend fun play(context: Context) = withContext(Dispatchers.IO) {
        rhythm.clear()
        fresh()
        heardAt = 0
        talks = android.util.Log.isLoggable("AOLyrics", android.util.Log.DEBUG)
        on = true
        val track = if (AudioManager.isHapticPlaybackSupported()) runCatching { open(context) }.getOrNull() else null
        try { if (track != null) drive(context, track) else taps(context) } finally { on = false }
    }

    private fun open(context: Context): AudioTrack {
        val t = AudioTrack.Builder()
            .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).setHapticChannelsMuted(false).build())
            .setAudioFormat(AudioFormat.Builder().setEncoding(AudioFormat.ENCODING_PCM_FLOAT).setSampleRate(RATE).setChannelMask(AudioFormat.CHANNEL_OUT_MONO or HAPTIC).build())
            .setBufferSizeInBytes(8 * RATE / 50).setTransferMode(AudioTrack.MODE_STREAM).build()
        check(t.state == AudioTrack.STATE_INITIALIZED && t.channelCount == 2)
        context.getSystemService(AudioManager::class.java).getDevices(AudioManager.GET_DEVICES_OUTPUTS).firstOrNull { it.type == AudioDeviceInfo.TYPE_BUILTIN_SPEAKER }?.let { t.setPreferredDevice(it) }
        t.setBufferSizeInFrames(ROOM)
        t.play()
        return t
    }

    private fun calm(motor: Motor, felt: Long, knows: Boolean) = motor.still && (!knows || (0L..15L).all { val step = felt / Rhythm.STEP + it; rhythm.ahead(rhythm.kick, step) + rhythm.ahead(rhythm.snap, step) < 0.05f })

    private suspend fun drive(context: Context, first: AudioTrack) = withContext(Dispatchers.IO) {
        val before = Process.getThreadPriority(Process.myTid())
        runCatching { Process.setThreadPriority(Process.THREAD_PRIORITY_URGENT_AUDIO) }
        var track = first
        val motor = Motor(RATE)
        val block = FloatArray(2 * RATE / 200)
        val stamp = AudioTimestamp()
        var wrote = 0L
        var late = 80f
        var blocks = 0L
        var seen = -1L
        var sent = -1L
        val struck = LongArray(8)
        var hits = 0
        var knows = false
        var starved = 0
        var taken = SystemClock.elapsedRealtime()
        try {
            while (isActive) {
                val now = SystemClock.elapsedRealtime()
                if (blocks % 20 == 0L && track.getTimestamp(stamp) && stamp.framePosition > 0) {
                    val due = (stamp.nanoTime - System.nanoTime()) / 1e6f + (wrote - stamp.framePosition) * 1000f / RATE + RISE
                    if (due in 10f..400f) late += (due - late) * 0.2f
                }
                if (blocks % 100 == 0L && heardAt > 0) {
                    knows = rhythm.sure > if (knows) 0.5f else 0.6f
                    if (talks) android.util.Log.d("AOLyrics", "haptics on %s late %.0f repeat %d ms sure %.2f hits %d under %d".format("${track.routedDevice?.type} room ${track.bufferSizeInFrames}", late, rhythm.period * Rhythm.STEP, rhythm.sure, hits, track.underrunCount))
                }
                blocks++
                if (blocks % 200 == 0L && track.underrunCount > starved) { starved = track.underrunCount; track.setBufferSizeInFrames(track.bufferSizeInFrames + RATE / 100) }
                if (again == 0L && now > taken + HOLD && (now > taken + 2 * HOLD || calm(motor, now + late.toLong(), knows))) again = now
                if (again in 1..now) {
                    again = 0
                    taken = now
                    runCatching { open(context) }.getOrNull()?.let { new ->
                        val old = track
                        track = new
                        wrote = 0
                        starved = 0
                        runCatching { old.pause(); old.flush() }
                        old.release()
                    }
                }
                val look = Store.look.value
                val hears = heardAt > 0 && now - heardAt < 1_000
                fun strike(step: Long, k: Float, s: Float, under: Float) {
                    if (k > 0.05f) { motor.kick(k, under); struck[hits++ % struck.size] = step }
                    if (s > 0.05f) { motor.snap(s); if (k <= 0.05f) struck[hits++ % struck.size] = step }
                }
                val newest = rhythm.last
                if (hears && knows) {
                    val to = (now + late.toLong()) / Rhythm.STEP
                    if (sent < 0 || to - sent > 50) sent = to - 1
                    for (step in sent + 1..to) strike(step, rhythm.ahead(rhythm.kick, step), rhythm.ahead(rhythm.snap, step), rhythm.ahead(rhythm.bass, step))
                    sent = maxOf(sent, to)
                }
                if (hears && newest >= 0) {
                    if (seen < 0 || newest - seen > 50) seen = newest - 1
                    for (step in seen + 1..newest) {
                        val i = rhythm.slot(step)
                        val k = rhythm.kick[i]
                        val s = rhythm.snap[i]
                        if (!knows) strike(step, k, s, rhythm.bass[i])
                        else if (maxOf(k, s) > 0.75f && struck.none { kotlin.math.abs(it - step) < 11 }) strike(step, k, s, rhythm.bass[i])
                    }
                    seen = newest
                    if (!knows) sent = -1
                }
                motor.fill(block, look.thump)
                wrote += block.size / 2
                if (track.write(block, 0, block.size, AudioTrack.WRITE_BLOCKING) < 0) break
            }
        } finally {
            runCatching { track.pause(); track.flush() }
            track.release()
            runCatching { Process.setThreadPriority(before) } }
    }

    private suspend fun taps(context: Context) {
        val v = context.getSystemService(VibratorManager::class.java).defaultVibrator
        var seen = -1L
        while (true) {
            delay(8)
            val newest = rhythm.last
            if (newest < 0) continue
            if (seen < 0 || newest - seen > 50) seen = newest - 1
            for (step in seen + 1..newest) {
                val i = rhythm.slot(step)
                val k = maxOf(rhythm.kick[i], 0.6f * rhythm.snap[i]) * Store.look.value.thump
                if (k > 0.1f) v.vibrate(VibrationEffect.createOneShot((14 + 40 * rhythm.kick[i]).toLong(), (40 + 215 * k).toInt().coerceIn(1, 255)))
            }
            seen = newest
        }
    }

    private const val RATE = 48_000
    private const val ROOM = RATE / 25
    private const val HOLD = 5_000L
    private const val HAPTIC = 0x20000000
    private const val PEAK = 138.0
    private const val RISE = 14f
}
