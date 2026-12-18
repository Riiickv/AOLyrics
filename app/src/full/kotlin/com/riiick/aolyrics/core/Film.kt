package com.riiick.aolyrics.core

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.net.URI

class Film(context: Context) {
    private val dir = File(context.cacheDir, "film").apply { mkdirs() }

    suspend fun find(track: Track): File? = withContext(Dispatchers.IO) {
        val key = Integer.toHexString("${track.title}|${track.artist}".lowercase().hashCode())
        val file = File(dir, "$key.mp4")
        val none = File(dir, "$key.none")
        if (file.exists()) return@withContext file.also { it.setLastModified(System.currentTimeMillis()) }
        if (System.currentTimeMillis() - none.lastModified() < 7 * 86_400_000L) return@withContext null
        runCatching {
            val url = search(track)
            if (url == null) { none.delete(); none.createNewFile(); return@runCatching null }
            if (!Web.file(url, file, 14_000_000)) return@runCatching null
            val old = System.currentTimeMillis() - 30 * 86_400_000L
            dir.listFiles()?.filter { it.lastModified() < old }?.forEach { it.delete() }
            dir.listFiles()?.filter { it.extension == "mp4" }?.sortedByDescending { it.lastModified() }?.drop(20)?.forEach { it.delete() }
            file
        }.getOrNull()
    }

    private fun search(track: Track): String? {
        val artist = track.artist.removeSuffix(" - Topic").split(", ", " & ", " feat", " ft.").first().trim()
        val title = Source.clean(track.title)
        val o = Web.text(Uri.parse("https://artwork.boidu.dev/").buildUpon().appendQueryParameter("s", title).appendQueryParameter("a", artist).build().toString())?.let(::JSONObject) ?: return null
        if (plain(Source.clean(o.optString("name"))) != plain(title) || plain(artist) !in plain(o.optString("artist"))) return null
        val master = o.optString("animated").takeIf(::trusted) ?: return null
        val list = Web.text(master) ?: return null
        val best = Regex("#EXT-X-STREAM-INF:(.+)\\R(.+)").findAll(list).mapNotNull { m ->
            val (info, uri) = m.destructured
            val side = Regex("RESOLUTION=(\\d+)x").find(info)?.groupValues?.get(1)?.toInt() ?: return@mapNotNull null
            val rate = Regex("BANDWIDTH=(\\d+)").find(info)?.groupValues?.get(1)?.toInt() ?: return@mapNotNull null
            if ("avc1" in info && side in 700..1100) rate to uri.trim() else null
        }.minByOrNull { it.first } ?: return null
        val one = URI(master).resolve(best.second).toString().takeIf(::trusted) ?: return null
        val film = Regex("#EXT-X-MAP:URI=\"([^\"]+)\"").find(Web.text(one) ?: return null)?.groupValues?.get(1) ?: return null
        return URI(one).resolve(film).toString().takeIf(::trusted)
    }

    private fun trusted(url: String) = runCatching { URI(url).run { scheme == "https" && host.endsWith(".apple.com") } }.getOrDefault(false)
    private fun plain(s: String) = s.lowercase().filter { it.isLetterOrDigit() }
}
