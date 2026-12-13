package com.riiick.aolyrics

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.media.MediaMetadata
import android.media.session.MediaSession
import android.media.session.PlaybackState

class FakePlayer : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        intent.getStringExtra("wav")?.let { name ->
            val file = java.io.File(context.getExternalFilesDir(null), name)
            Thread {
                val a = file.readBytes()
                val t = android.media.AudioTrack.Builder().setAudioFormat(android.media.AudioFormat.Builder().setEncoding(2).setSampleRate(48_000).setChannelMask(4).build()).setBufferSizeInBytes(19_200).build()
                t.play()
                val q = android.media.AudioTimestamp()
                for (k in 44 until a.size step 9_600) {
                    t.write(a, k, minOf(9_600, a.size - k))
                    if ((k - 44) % 96_000 == 0 && t.getTimestamp(q)) android.util.Log.d("PROBE", "start " + (q.nanoTime / 1e6 - q.framePosition / 48.0 + android.os.SystemClock.elapsedRealtime() - System.nanoTime() / 1e6))
                }
                t.release()
            }.start()
            return
        }
        val s = session ?: MediaSession(context.applicationContext, "fake").also { session = it }
        intent.getStringExtra("title")?.let { title ->
            s.setMetadata(
                MediaMetadata.Builder().putString(MediaMetadata.METADATA_KEY_TITLE, title)
                    .putString(MediaMetadata.METADATA_KEY_ARTIST, intent.getStringExtra("artist"))
                    .putLong(MediaMetadata.METADATA_KEY_DURATION, intent.getLongExtra("length", 0)).putBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART, art()).build(),
            )
        }
        val play = intent.getBooleanExtra("play", true)
        s.setPlaybackState(PlaybackState.Builder()
            .addCustomAction("like", "Remove like", android.R.drawable.btn_star_big_on).addCustomAction("shuffle", "Shuffle on", android.R.drawable.ic_menu_sort_by_size).addCustomAction("repeat", "Repeat off", android.R.drawable.ic_menu_rotate)
            .setState(if (play) PlaybackState.STATE_PLAYING else PlaybackState.STATE_PAUSED, intent.getLongExtra("at", 0), if (play) 1f else 0f).build())
        s.setCallback(object : android.media.session.MediaSession.Callback() {
            private fun turn(to: Int) { val was = s.controller.playbackState ?: return; s.setPlaybackState(PlaybackState.Builder(was).setState(to, was.position, if (to == PlaybackState.STATE_PLAYING) 1f else 0f).build()) }
            override fun onPause() = turn(PlaybackState.STATE_PAUSED)
            override fun onPlay() = turn(PlaybackState.STATE_PLAYING)
        }, android.os.Handler(android.os.Looper.getMainLooper()))
        s.isActive = true
    }

    private fun art() = android.graphics.Bitmap.createBitmap(600, 600, android.graphics.Bitmap.Config.ARGB_8888).also { b ->
        val c = android.graphics.Canvas(b)
        val p = android.graphics.Paint()
        p.shader = android.graphics.LinearGradient(0f, 0f, 600f, 600f, 0xFFB3122E.toInt(), 0xFFE8E2DD.toInt(), android.graphics.Shader.TileMode.CLAMP)
        c.drawRect(0f, 0f, 600f, 600f, p); p.shader = null; p.color = 0xFF10131A.toInt(); c.drawCircle(300f, 330f, 170f, p)
    }

    private companion object { var session: MediaSession? = null }
}
