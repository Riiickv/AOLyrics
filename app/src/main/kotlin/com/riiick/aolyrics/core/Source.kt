package com.riiick.aolyrics.core

import com.riiick.aolyrics.BuildConfig
import android.content.Context
import android.icu.text.Transliterator
import android.net.Uri
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.security.MessageDigest
import kotlin.math.abs

sealed interface Found {
    data object Loading : Found
    data object None : Found
    data object Offline : Found
    data class Synced(val lines: List<Line>) : Found
}

class Source(context: Context) {
    private val dir = File(context.cacheDir, "lyrics").apply { mkdirs() }
    private val away = CoroutineScope(Dispatchers.IO)

    suspend fun find(track: Track, latin: Boolean, guess: Boolean): Found = withContext(Dispatchers.IO) {
        val file = File(dir, hash("${track.title}|${track.artist}|${track.duration / 2000}|$latin|3"))
        runCatching { if (file.exists()) return@withContext read(JSONObject(file.readText().also { file.setLastModified(System.currentTimeMillis()) }), track, latin, guess) ?: Found.None }
        val record = try {
            pick(track, latin, file)
        } catch (e: Exception) {
            return@withContext Found.Offline
        } ?: return@withContext Found.None
        val found = read(record, track, latin, guess) ?: return@withContext Found.None
        runCatching { file.writeText(record.toString()); trim() }
        found
    }

    private suspend fun pick(track: Track, latin: Boolean, file: File): JSONObject? {
        val plus: Deferred<JSONObject?>? = if (BuildConfig.LRCLIB_ONLY) null else away.async { runCatching { Plus.get(track) }.getOrNull() }
        val lrc = away.async { runCatching { fetch(track, latin) } }
        var word = plus?.let { withTimeoutOrNull(4_000) { it.await() } }
        if (word != null && good(word, track, latin)) return word
        val f = lrc.await()
        if (word == null && plus != null) {
            if (f.getOrNull() == null) word = plus.await()
            else away.launch { plus.await()?.takeIf { good(it, track, latin) }?.let { runCatching { file.writeText(it.toString()) } } }
        }
        if (word != null && good(word, track, latin)) return word
        val kept = word?.takeIf { latin && good(it, track, false) }
        val g = f.getOrElse { if (kept == null) throw it else null }
        return if (kept != null && (g == null || !isLatin(g.optString("syncedLyrics")))) kept else g
    }

    private fun good(o: JSONObject, track: Track, latin: Boolean): Boolean {
        if (o.optString("type") != "Word") return false
        val lines = Lyrics.parsePlus(o, track.duration)
        if (lines.none { it.timed && !it.rest }) return false
        val text = lines.joinToString(" ") { it.text }
        if (track.duration <= 0) return true
        val length = o.optJSONObject("processingTime")?.optJSONObject("selectedSongMetadata")?.optDouble("duration", 0.0) ?: 0.0
        return if (length > 0) abs(length * 1000 - track.duration) <= 3_500 else lines.last().start < track.duration
    }

    private fun first(artist: String) = artist.removeSuffix(" - Topic").split(", ", " & ", " feat", " ft.").first().trim()

    private fun fetch(track: Track, latin: Boolean): JSONObject? {
        val seconds = track.duration / 1000
        val title = clean(track.title)
        val artist = first(track.artist)

        val exact = get(
            "get", "track_name" to track.title, "artist_name" to track.artist,
            *(if (seconds in 1..3600) arrayOf("duration" to "$seconds") else emptyArray()),
        )?.let(::JSONObject)?.takeIf(::synced)
        if (exact != null && (!latin || isLatin(exact.optString("syncedLyrics")))) return exact

        val all = get("search", "track_name" to title, "artist_name" to artist)?.let(::JSONArray) ?: JSONArray()
        val near = (0 until all.length()).map { all.getJSONObject(it) }
            .filter { synced(it) && (seconds <= 0 || abs(it.optDouble("duration") - seconds) <= 4) }
            .sortedWith(
                compareByDescending<JSONObject> { latin && isLatin(it.optString("syncedLyrics")) }
                    .thenByDescending { it.optBoolean("hasWordSync") }
                    .thenBy { abs(it.optDouble("duration") - seconds) },
            )
        val best = near.firstOrNull() ?: return exact
        return if (exact != null && !isLatin(best.optString("syncedLyrics"))) exact else best
    }

    private fun synced(o: JSONObject) = o.optString("syncedLyrics").let { it.isNotBlank() && it != "null" }

    private fun read(o: JSONObject, track: Track, latin: Boolean, guess: Boolean): Found? {
        val full = o.optString("lyricsfile")
        val lines = (if (o.has("lyrics")) Lyrics.parsePlus(o, track.duration) else null) ?: (if (full.contains("lines:")) runCatching { late(Lyrics.parseLyricsfile(full)) }.getOrNull() else null)
            ?.takeIf { it.isNotEmpty() }
            ?: Lyrics.parseLrc(o.optString("syncedLyrics"), track.duration)
        if (lines.isEmpty()) return null
        val timed = if (guess) Lyrics.guess(lines) else lines
        return Found.Synced(if (latin) romanise(timed) else timed)
    }

    private fun late(lines: List<Line>) = lines.map { l -> if (l.rest || !l.timed) l else l.copy(words = l.words.map { it.copy(start = it.start + EARLY, end = it.end + EARLY) }) }

    private fun get(path: String, vararg query: Pair<String, String>): String? {
        val uri = Uri.parse("https://lrclib.net/api/$path").buildUpon()
        query.forEach { (k, v) -> uri.appendQueryParameter(k, v) }
        return Web.text(uri.build().toString())
    }

    private fun trim() {
        val old = System.currentTimeMillis() - 30 * 86_400_000L
        val files = dir.listFiles()?.sortedByDescending { it.lastModified() } ?: return
        files.forEachIndexed { i, it -> if (i >= 400 || it.lastModified() < old) it.delete() }
    }

    private fun hash(s: String) = MessageDigest.getInstance("SHA-1").digest(s.lowercase().toByteArray()).joinToString("") { "%02x".format(it) }

    companion object {
        private const val EARLY = 250L
        private val extras = Regex("""\s*[(\[][^)\]]*(official|video|audio|lyric|visuali[sz]er|remaster|explicit|feat|ft\.|with )[^)\]]*[)\]]""", RegexOption.IGNORE_CASE)
        private val tail = Regex("""\s+-\s+.*(remaster|version|edit|mix|live).*$""", RegexOption.IGNORE_CASE)

        fun clean(title: String) = title.replace(extras, "").replace(tail, "").trim().ifEmpty { title }

        fun isLatin(text: String): Boolean {
            val letters = text.filter { it.isLetter() }
            return letters.isEmpty() || letters.count { it.code < 0x250 || it.code in 0x1E00..0x1EFF } >= letters.length * 0.8
        }

        private fun romanise(lines: List<Line>): List<Line> {
            val all = lines.joinToString("") { it.text }
            if (isLatin(all)) return lines
            if (Kana.japanese(all)) return runCatching { lines.map { l -> if (l.rest) l else l.copy(words = Kana.line(l.words)) } }.getOrElse { lines }
            val t = runCatching { Transliterator.getInstance("Any-Latin") }.getOrNull() ?: return lines
            return lines.map { l -> if (l.rest) l else l.copy(words = l.words.map { it.copy(text = t.transliterate(it.text), native = it.text) }) }
        }
    }
}
