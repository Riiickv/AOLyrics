package com.riiick.aolyrics.core

import android.net.Uri
import org.json.JSONObject

object Plus {
    fun get(track: Track): JSONObject? {
        val artist = track.artist.removeSuffix(" - Topic").split(", ", " & ", " feat", " ft.").first().trim()
        val uri = Uri.parse("https://lyricsplus.binimum.org/v2/lyrics/get").buildUpon()
            .appendQueryParameter("title", Source.clean(track.title)).appendQueryParameter("artist", artist)
        if (track.duration in 1..3_600_000) uri.appendQueryParameter("duration", "${track.duration / 1000}")
        return Web.text(uri.build().toString())?.let(::JSONObject)
    }
}
