package com.riiick.aolyrics.core

import java.io.File
import java.net.HttpURLConnection
import java.net.URL

object Web {
    fun text(url: String): String? = open(url) { c ->
        when (c.responseCode) {
            200 -> c.inputStream.bufferedReader().readText()
            400, 401, 404 -> null
            else -> error("http ${c.responseCode}")
        }
    }

    fun file(url: String, to: File, most: Long): Boolean = open(url) { c ->
        if (c.responseCode != 200 || c.contentLengthLong > most) return@open false
        val part = File(to.path + ".part")
        c.inputStream.use { i -> part.outputStream().use { o -> i.copyTo(o) } }
        part.renameTo(to)
    }

    private fun <T> open(url: String, read: (HttpURLConnection) -> T): T {
        val c = URL(url).openConnection() as HttpURLConnection
        try {
            c.connectTimeout = 10_000
            c.readTimeout = 15_000
            c.setRequestProperty("User-Agent", "AOLyrics ${com.riiick.aolyrics.BuildConfig.VERSION_NAME} (https://github.com/Riiickv/AOLyrics)")
            return read(c)
        } finally {
            c.disconnect()
        }
    }
}
