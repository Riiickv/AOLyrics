package com.riiick.aolyrics.core

import android.content.Context
import com.riiick.aolyrics.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.withContext
import org.json.JSONObject

data class Release(val version: String, val url: String)

object Updates {
    private const val API = "https://api.github.com/repos/Riiickv/AOLyrics/releases/latest"
    private const val PAGE = "https://github.com/Riiickv/AOLyrics/releases/"
    val found = MutableStateFlow<Release?>(null)

    suspend fun check(context: Context) = withContext(Dispatchers.IO) {
        if (!BuildConfig.UPDATES) return@withContext
        if (!Store.look.value.updates) { found.value = null; return@withContext }
        val prefs = context.getSharedPreferences("updates", Context.MODE_PRIVATE)
        val kept = prefs.getString("version", null)?.let { v -> Release(v, prefs.getString("url", PAGE) ?: PAGE) }?.takeIf { newer(it.version) }
        found.value = kept
        val now = System.currentTimeMillis()
        if (now - prefs.getLong("at", 0) < 86_400_000L) return@withContext
        val o = runCatching { Web.text(API)?.let(::JSONObject) }.getOrNull() ?: return@withContext
        val release = Release(o.optString("tag_name").removePrefix("v"), o.optString("html_url")).takeIf { it.url.startsWith(PAGE) && newer(it.version) }
        prefs.edit().putLong("at", now).putString("version", release?.version).putString("url", release?.url).apply()
        found.value = release
    }

    fun seen(context: Context, release: Release): Boolean {
        val prefs = context.getSharedPreferences("updates", Context.MODE_PRIVATE)
        if (prefs.getString("seen", null) == release.version) return true
        prefs.edit().putString("seen", release.version).apply()
        return false
    }

    fun newer(version: String): Boolean {
        val a = version.split(".").map { it.toIntOrNull() ?: return false }
        val b = BuildConfig.VERSION_NAME.split(".").map { it.toIntOrNull() ?: 0 }
        for (i in 0 until maxOf(a.size, b.size)) {
            val x = a.getOrElse(i) { 0 }
            val y = b.getOrElse(i) { 0 }
            if (x != y) return x > y
        }
        return false
    }
}
