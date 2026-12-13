package com.riiick.aolyrics.core

import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.AudioPlaybackConfiguration
import android.media.MediaMetadata
import android.media.browse.MediaBrowser
import android.media.session.MediaController
import android.media.session.MediaSession
import android.media.session.PlaybackState
import android.os.SystemClock
import com.riiick.aolyrics.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume

object Near {
    const val SPOTIFY = "com.spotify.music"

    var on = false; private set
    val lost = MutableStateFlow(false)

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private lateinit var context: Context
    private lateinit var audio: AudioManager
    private var search: Job? = null
    private var sounds = 0
    private var rest = 0L

    private fun music(all: List<AudioPlaybackConfiguration>) = all.count {
        val a = it.audioAttributes
        a.usage == AudioAttributes.USAGE_MEDIA && a.contentType != AudioAttributes.CONTENT_TYPE_MOVIE && a.contentType != AudioAttributes.CONTENT_TYPE_SONIFICATION
    }
    private fun sounding() = music(audio.activePlaybackConfigurations) > 0
    private var held: List<MediaController> = emptyList()
    private var last: ComponentName? = null
    private val refused = HashMap<ComponentName, Long>()
    val mute = MutableStateFlow<Set<String>>(emptySet())

    fun check(app: String) {
        if (!on || app == SPOTIFY) return
        scope.launch {
            val name = Apps.browsers(context).firstOrNull { it.packageName == app }
            val ok = name != null && token(name) != null
            mute.value = if (ok) mute.value - app else mute.value + app
        }
    }

    fun open(context: Context) {
        on = context.resources.getBoolean(R.bool.near)
        if (!on) return
        this.context = context
        audio = context.getSystemService(AudioManager::class.java)
        audio.registerAudioPlaybackCallback(object : AudioManager.AudioPlaybackCallback() {
            override fun onPlaybackConfigChanged(configs: MutableList<AudioPlaybackConfiguration>?) {
                val now = music(configs.orEmpty())
                if (now > 0 && now != sounds) look()
                sounds = now
            }
        }, null)
        val told = object : BroadcastReceiver() { override fun onReceive(context: Context, intent: Intent) = hear(intent) }
        val heard = IntentFilter().apply { addAction("$SPOTIFY.metadatachanged"); addAction("$SPOTIFY.playbackstatechanged") }
        context.registerReceiver(told, heard, Context.RECEIVER_EXPORTED)
        Player.connect(true)
        look(true)
    }

    fun look(still: Boolean = false) {
        if (!on || !still && (search?.isActive == true || SystemClock.elapsedRealtime() < rest)) return
        search?.cancel()
        if (still) refused.clear()
        search = scope.launch {
            for (wait in longArrayOf(250, 1_200, 3_000)) {
                delay(wait)
                if (Player.beat.value.playing) { lost.value = false; return@launch }
                if (!sounding() && !(still && Player.track.value == null)) { lost.value = false; return@launch }
                val found = ask(still)
                if (found != null) {
                    held = (listOf(found) + held.filter { it.packageName != found.packageName }).take(3)
                    Player.sessions(held)
                    lost.value = false
                    return@launch
                }
                if (!sounding()) return@launch
            }
            rest = SystemClock.elapsedRealtime() + 20_000
            lost.value = Player.track.value == null
        }
    }

    private suspend fun ask(still: Boolean): MediaController? {
        val pm = context.packageManager
        val all = Apps.browsers(context)
            .filter { (refused[it] ?: 0L) < SystemClock.elapsedRealtime() && it.packageName != context.packageName && pm.getLaunchIntentForPackage(it.packageName) != null && Player.allowed(it.packageName) }
            .sortedBy { if (it == last) 0 else 1 }
        var paused: MediaController? = null
        for (name in all) {
            val token = token(name) ?: continue
            val c = MediaController(context, token)
            if (c.metadata?.getString(MediaMetadata.METADATA_KEY_TITLE).isNullOrBlank()) continue
            if (c.playbackState?.state == PlaybackState.STATE_PLAYING) { last = name; return c }
            if (still && paused == null) paused = c
        }
        return paused
    }

    private suspend fun token(name: ComponentName): MediaSession.Token? = withTimeoutOrNull(2_500) {
        suspendCancellableCoroutine { c ->
            var browser: MediaBrowser? = null
            browser = MediaBrowser(context, name, object : MediaBrowser.ConnectionCallback() {
                override fun onConnected() {
                    val token = runCatching { browser?.sessionToken }.getOrNull()
                    browser?.disconnect()
                    if (c.isActive) c.resume(token)
                }
                override fun onConnectionFailed() { refused[name] = SystemClock.elapsedRealtime() + 60_000; browser?.disconnect(); if (c.isActive) c.resume(null) }
            }, null)
            c.invokeOnCancellation { browser.disconnect() }
            runCatching { browser.connect() }.onFailure { if (c.isActive) c.resume(null) }
        }
    }

    private var cast = Cast()

    private fun hear(i: Intent) {
        val late = (System.currentTimeMillis() - i.getLongExtra("timeSent", System.currentTimeMillis())).coerceIn(0, 60_000)
        val at = SystemClock.elapsedRealtime() - late
        if (i.action == "$SPOTIFY.metadatachanged") {
            val title = i.getStringExtra("track")?.trim().orEmpty()
            val artist = i.getStringExtra("artist")?.trim().orEmpty()
            if (title.isEmpty() || artist.isEmpty()) return
            val length = i.getIntExtra("length", 0).let { if (it < 10_000) it * 1_000L else it.toLong() }
            val next = Track(title, artist, length)
            cast = if (next == cast.track) cast.copy(id = i.getStringExtra("id")) else cast.copy(track = next, id = i.getStringExtra("id"), position = 0, at = at)
        }
        if (i.hasExtra("playbackPosition")) cast = cast.copy(position = i.getIntExtra("playbackPosition", 0).toLong().coerceAtLeast(0), at = at)
        if (i.hasExtra("playing")) cast = cast.copy(playing = i.getBooleanExtra("playing", false))
        Player.cast(cast)
        if (cast.playing) lost.value = false
    }
}

data class Cast(val track: Track? = null, val id: String? = null, val playing: Boolean = false, val position: Long = 0, val at: Long = 0)
