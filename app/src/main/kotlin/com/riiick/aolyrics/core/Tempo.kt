package com.riiick.aolyrics.core

import android.content.Context
import android.content.SharedPreferences
import android.media.AudioManager
import com.riiick.aolyrics.BuildConfig
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.net.URLEncoder
import java.text.Normalizer
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.sin

object Tempo {
    private const val DAY = 86_400_000L
    private val away = CoroutineScope(Dispatchers.IO)
    private lateinit var prefs: SharedPreferences
    private val known = HashMap<String, Float>()
    @Volatile private var asking: String? = null
    private var grid: Grid? = null

    class Grid(val track: Track, val lines: List<Line>, val period: Float, val phase: Float) {
        fun count(at: Long) = kotlin.math.floor((at - phase) / period).toLong()
    }

    val on get() = BuildConfig.SONGBPM.isNotEmpty() && Store.look.value.let { it.tempo && it.sync }

    fun open(context: Context) {
        prefs = context.getSharedPreferences("tempo", Context.MODE_PRIVATE)
        val old = System.currentTimeMillis() - 30 * DAY
        val gone = prefs.all.filter { (_, v) -> (v as? String)?.substringAfter(' ')?.toLongOrNull()?.let { it < old } ?: true }.keys
        if (gone.isNotEmpty()) prefs.edit().apply { gone.forEach { remove(it) } }.apply()
        val audio = context.getSystemService(AudioManager::class.java)
        away.launch {
            combine(Player.track, Player.found, Player.beat.map { it.playing }.distinctUntilChanged(), Store.look.map { it.tempo && it.sync }.distinctUntilChanged()) { t, f, p, _ -> Triple(t, f, p) }.collectLatest { (t, f, p) ->
                settle(t, f)
                if (!p) return@collectLatest
                delay(2_000)
                if (!audio.isMusicActive) settle(t, f, true)
            }
        }
    }

    @Volatile var pace = 100f; private set
    @Volatile private var sure = false
    private var drum = Drum()
    private var drumming: Track? = null

    private fun settle(track: Track?, found: Found, ask: Boolean = false) {
        val asked = if (track != null && on) bpm(track, ask) else null
        sure = asked != null
        if (drumming != null && drumming == track && drum.bpm > 0f && asked == null) return
        val lines = (found as? Found.Synced)?.lines.orEmpty()
        pace = asked ?: steady(lines) ?: sung(lines) ?: 100f
    }

    fun hear(hit: Float, ms: Long) {
        val track = Player.track.value
        if (track != drumming) { drumming = track; drum = Drum() }
        drum.feed(hit, ms)
        if (!sure && drum.bpm > 0f) pace = drum.bpm
    }

    internal class Drum {
        var bpm = 0f; private set
        private val hits = FloatArray(512)
        private var bin = -1L
        private var from = -1L
        private var looked = 0L
        private val votes = FloatArray(131)

        fun feed(hit: Float, ms: Long) {
            val now = ms / 20
            if (bin < 0 || now - bin > 25) { hits.fill(0f); from = now; bin = now; looked = now }
            while (bin < now) { bin++; hits[(bin % 512).toInt()] = if (bin == now) 0f else hits[((bin - 1) % 512).toInt()] }
            val i = (now % 512).toInt()
            hits[i] = maxOf(hits[i], hit)
            if (now - from < 300 || now - looked < 50) return
            looked = now
            val n = minOf(512L, now - from).toInt()
            val x = FloatArray(n) { hits[((now - n + 1 + it) % 512).toInt()] }
            val mean = x.average().toFloat()
            for (k in x.indices) x[k] -= mean
            val r = FloatArray(minOf(210, n / 2)) { lag -> var s = 0f; for (k in lag until n) s += x[k] * x[k - lag]; s / (n - lag) }
            if (r[0] < 1e-5f) return
            fun at(lag: Float): Float { val k = lag.toInt(); return if (k + 1 >= r.size) 0f else r[k] + (r[k + 1] - r[k]) * (lag - k) }
            for (b in votes.indices) {
                val lag = 3_000f / (60 + b)
                val far = ln((60 + b) / 120f) / ln(2f)
                votes[b] = votes[b] * 0.93f + (at(lag) + 0.7f * at(2 * lag) + 0.5f * at(3 * lag) + 0.4f * at(4 * lag)) / r[0] * exp(-0.5f * far * far)
            }
            val best = votes.indices.maxBy { votes[it] }
            if (votes[best] > 0.25f) bpm = 60f + best
        }
    }

    internal fun steady(lines: List<Line>): Float? {
        val t = lines.filter { !it.rest }.map { it.start / 1000.0 }
        if (t.size < 12) return null
        fun pull(bpm: Double): Double { val w = 2 * PI * bpm / 60; val x = t.sumOf { cos(w * it) }; val y = t.sumOf { sin(w * it) }; return (x * x + y * y) / t.size }
        val all = DoubleArray(1201) { val b = 60 + it * 0.1; pull(b) + 0.5 * pull(b / 2) + 0.25 * pull(b / 4) }
        val best = all.indices.maxBy { all[it] }
        val next = all.indices.filter { abs(it - best) > 15 }.maxOf { all[it] }
        if (all[best] < 8 || all[best] / next < 1.25) return null
        return (60 + best * 0.1f).let { if (it < 80f) it * 2 else it }
    }

    private fun sung(lines: List<Line>): Float? {
        val real = lines.filter { !it.rest }
        if (real.size < 4) return null
        val seconds = real.zipWithNext { a, b -> (b.start - a.start).coerceIn(300L, 6_000L) }.sum() / 1000f
        return (60 + 22 * real.dropLast(1).sumOf { it.words.size } / seconds).coerceIn(75f, 150f)
    }

    fun grid(track: Track?, lines: List<Line>): Grid? {
        if (track == null || !on || !::prefs.isInitialized) return null
        grid?.let { if (it.track == track && it.lines === lines) return it }
        val bpm = bpm(track) ?: return null
        val period = 60_000f / bpm
        return Grid(track, lines, period, phase(lines, period)).also { grid = it }
    }

    private fun bpm(track: Track, ask: Boolean = true): Float? {
        val id = "${Source.clean(track.title)}|${first(track.artist)}".lowercase()
        known[id]?.let { return it.takeIf { it > 0f } }
        prefs.getString(id, null)?.let { s ->
            val v = s.substringBefore(' ').toFloatOrNull() ?: 0f
            known[id] = v
            prefs.edit().putString(id, "$v ${System.currentTimeMillis()}").apply()
            return v.takeIf { it > 0f }
        }
        if (!ask || asking == id) return null
        asking = id
        away.launch {
            val v = runCatching { ask(track) }.getOrNull()
            known[id] = v ?: 0f
            if (v != null) prefs.edit().putString(id, "$v ${System.currentTimeMillis()}").apply()
            asking = null
            if (v != null && v > 0f) settle(Player.track.value, Player.found.value)
        }
        return null
    }

    private fun ask(track: Track): Float? {
        val title = Source.clean(track.title)
        val artist = first(track.artist)
        val lookup = URLEncoder.encode("song:$title artist:$artist", "UTF-8")
        val body = Web.text("https://api.getsong.co/search/?api_key=${BuildConfig.SONGBPM}&type=both&lookup=$lookup") ?: return null
        val list = JSONObject(body).optJSONArray("search") ?: return 0f
        for (i in 0 until list.length()) {
            val o = list.getJSONObject(i)
            val name = o.optJSONObject("artist")?.optString("name").orEmpty()
            if (plain(name) != plain(artist) || plain(o.optString("title")) != plain(title)) continue
            val bpm = o.optString("tempo").toFloatOrNull() ?: continue
            if (bpm in 40f..250f) return bpm
        }
        return 0f
    }

    internal fun phase(lines: List<Line>, period: Float): Float {
        var x = 0.0
        var y = 0.0
        for (line in lines) {
            if (line.rest) continue
            val starts = line.words.map { it.start }.filter { it >= 0 }.ifEmpty { listOf(line.start) }
            starts.forEachIndexed { n, t ->
                val a = 2 * PI * (t % period) / period
                val w = if (n == 0) 1.0 else 0.5
                x += w * cos(a)
                y += w * sin(a)
            }
        }
        if (x == 0.0 && y == 0.0) return 0f
        val a = atan2(y, x).let { if (it < 0) it + 2 * PI else it }
        return (a / (2 * PI) * period).toFloat()
    }

    private fun first(artist: String) = artist.removeSuffix(" - Topic").split(", ", " & ", " feat", " ft.").first().trim()

    private fun plain(s: String) = Normalizer.normalize(s.lowercase(), Normalizer.Form.NFD).replace(Regex("[^\\p{L}\\p{N}]"), "")
}
