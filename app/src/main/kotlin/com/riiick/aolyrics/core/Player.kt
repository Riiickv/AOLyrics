package com.riiick.aolyrics.core

import com.riiick.aolyrics.BuildConfig
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.PlaybackState
import android.net.Uri
import android.os.Bundle
import android.os.SystemClock
import android.view.KeyEvent
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

data class Track(val title: String, val artist: String, val duration: Long)

data class Beat(val playing: Boolean = false, val position: Long = 0, val at: Long = 0, val speed: Float = 1f)

class Act(val id: String, val name: String, val part: Part, val icon: Bitmap?, internal val extras: Bundle?) {
    override fun equals(other: Any?) = other is Act && other.id == id && other.name == name && other.icon === icon
    override fun hashCode() = id.hashCode() * 31 + name.hashCode()
}

data class SeenApp(val id: String, val name: String)

object Player {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private lateinit var context: Context
    private lateinit var source: Source

    val track = MutableStateFlow<Track?>(null)
    val beat = MutableStateFlow(Beat())
    val cover = MutableStateFlow<Bitmap?>(null)
    val mood = MutableStateFlow(Mood.Default)
    val found = MutableStateFlow<Found>(Found.None)
    val alone = MutableStateFlow(false)
    val film = MutableStateFlow<File?>(null)
    val acts = MutableStateFlow<List<Act>>(emptyList())
    val seen = MutableStateFlow<List<SeenApp>>(emptyList())
    private val linked = MutableStateFlow(false)
    val connected: StateFlow<Boolean> get() = linked

    private var controllers: List<MediaController> = emptyList()
    private val callbacks = mutableMapOf<MediaController, MediaController.Callback>()
    private var current: MediaController? = null
    private var coverKey: Any? = null
    private var coverArt: Bitmap? = null
    private val told = HashMap<MediaController, MediaMetadata?>()
    private fun told(c: MediaController) = told.getOrPut(c) { c.metadata }

    fun open(context: Context) {
        this.context = context
        source = Source(context)
        scope.launch {
            combine(track, Store.look.map { it.latin }.distinctUntilChanged()) { t, latin -> t to latin }.collectLatest { (t, latin) ->
                if (t == null) { alone.value = false; found.value = Found.None; return@collectLatest }
                found.value = Found.Loading
                settle(source.find(t, latin))
            }
        }
        if (!BuildConfig.LRCLIB_ONLY) scope.launch {
            val films = Film(context)
            combine(track, Store.look.map { it.film || it.aodCover != Backdrop.NONE && it.aodFilm }.distinctUntilChanged()) { t, on -> t.takeIf { on } }.distinctUntilChanged().collectLatest { t ->
                film.value = null
                if (t != null) film.value = films.find(t)
            }
        }
        scope.launch { Store.look.map { it.apps }.distinctUntilChanged().collectLatest { choose() } }
    }

    private fun settle(f: Found) { alone.value = f !is Found.Synced; found.value = f }

    fun retry() {
        val t = track.value ?: return
        if (found.value != Found.Offline) return
        scope.launch {
            found.value = Found.Loading
            val result = Store.look.value.let { source.find(t, it.latin) }
            if (track.value == t) settle(result)
        }
    }

    fun connect(on: Boolean) {
        linked.value = on
        if (!on) sessions(emptyList())
    }

    fun sessions(list: List<MediaController>) {
        callbacks.forEach { (c, cb) -> c.unregisterCallback(cb) }
        callbacks.clear()
        told.clear()
        controllers = list
        list.forEach { c ->
            val cb = object : MediaController.Callback() {
                override fun onPlaybackStateChanged(state: PlaybackState?) = choose()
                override fun onMetadataChanged(metadata: MediaMetadata?) { told[c] = metadata; choose() }
                override fun onSessionDestroyed() { controllers = controllers - c; choose() }
            }
            callbacks[c] = cb
            c.registerCallback(cb)
        }
        seen.value = (seen.value + list.map { SeenApp(it.packageName, name(it.packageName)) }).distinctBy { it.id }.sortedBy { it.name.lowercase() }
        choose()
    }

    fun allowed(app: String): Boolean = Store.look.value.apps[app] ?: !Apps.isVideo(context, app)

    suspend fun players(): List<SeenApp> = withContext(Dispatchers.IO) {
        val added = Store.look.value.apps.keys + seen.value.map { it.id }.filter { !Apps.isVideo(context, it) }
        (Apps.players(context).filter { Apps.isMusic(context, it) } + added.filter { it != context.packageName }).distinct().map { SeenApp(it, name(it)) }.sortedBy { it.name.lowercase() }
    }

    suspend fun others(): List<SeenApp> = withContext(Dispatchers.IO) {
        val here = players().map { it.id }.toSet()
        val heard = seen.value.map { it.id }.toSet()
        Apps.all(context).filter { it !in here }.map { SeenApp(it, name(it)) }.sortedWith(compareBy({ it.id !in heard }, { it.name.lowercase() }))
    }

    fun allow(app: String, on: Boolean) { Store.set { it.copy(apps = it.apps + (app to on)) }; if (on) Near.check(app) }

    private fun name(app: String) = runCatching {
        context.packageManager.run { getApplicationLabel(getApplicationInfo(app, 0)).toString() }
    }.getOrDefault(app.substringAfterLast('.').replaceFirstChar { it.uppercase() })

    private fun playing(c: MediaController) = c.playbackState?.state == PlaybackState.STATE_PLAYING

    private var cast: Cast? = null
    private var onCast = false

    fun cast(c: Cast) { cast = c.takeIf { it.track != null && allowed(Near.SPOTIFY) }; choose() }

    private fun choose() {
        val usable = controllers.filter { allowed(it.packageName) && track(it) != null }
        val told = cast
        onCast = told != null && usable.none(::playing) && (told.playing || onCast || usable.isEmpty())
        if (told != null && onCast) {
            current = null
            beat.value = Beat(told.playing, told.position, told.at)
            track.value = told.track
            acts.value = emptyList()
            readCast(told)
            return
        }
        val next = usable.firstOrNull(::playing) ?: usable.firstOrNull { it.sessionToken == current?.sessionToken } ?: usable.firstOrNull()
        current = next
        val state = next?.playbackState
        beat.value = if (state == null) Beat() else Beat(
            playing = state.state == PlaybackState.STATE_PLAYING,
            position = state.position,
            at = if (state.lastPositionUpdateTime > 0) state.lastPositionUpdateTime else SystemClock.elapsedRealtime(),
            speed = if (state.playbackSpeed > 0f) state.playbackSpeed else 1f,
        )
        track.value = next?.let(::track)
        acts.value = next?.let(::acts).orEmpty()
        readCover(next?.let(::told))
    }

    private val icons = HashMap<String, Bitmap?>()

    private fun acts(c: MediaController): List<Act> = c.playbackState?.customActions.orEmpty().map { a ->
        val name = a.name?.toString().orEmpty()
        val words = "${a.action} $name".lowercase()
        val part = when {
            listOf("like", "heart", "favo", "thumb", "love").any { it in words } -> Part.LIKE
            "shuffle" in words -> Part.SHUFFLE
            "repeat" in words || "loop" in words -> Part.REPEAT
            else -> Part.MORE
        }
        val icon = icons.getOrPut("${c.packageName}/${a.icon}") {
            runCatching { context.packageManager.getResourcesForApplication(c.packageName).getDrawable(a.icon, null).toBitmap(96, 96) }.getOrNull()
        }
        Act(a.action, name, part, icon, a.extras)
    }

    fun act(a: Act) = current?.transportControls?.sendCustomAction(a.id, a.extras) ?: Unit

    private fun track(c: MediaController): Track? {
        val m = told(c) ?: return null
        val title = m.getString(MediaMetadata.METADATA_KEY_TITLE)?.trim().orEmpty()
        val artist = (m.getString(MediaMetadata.METADATA_KEY_ARTIST) ?: m.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST))?.trim().orEmpty()
        if (title.isEmpty() || artist.isEmpty()) return null
        return Track(title, artist, m.getLong(MediaMetadata.METADATA_KEY_DURATION).coerceAtLeast(0))
    }

    private fun readCover(m: MediaMetadata?) {
        val art = m?.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART) ?: m?.getBitmap(MediaMetadata.METADATA_KEY_ART) ?: m?.getBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON)
        val uri = m?.getString(MediaMetadata.METADATA_KEY_ALBUM_ART_URI) ?: m?.getString(MediaMetadata.METADATA_KEY_ART_URI)
        val key: Any? = if (art != null) Triple(track.value, art.generationId, art.width) else uri
        if (key == coverKey) return
        if (art != null && coverArt?.let { it.width == art.width && it.height == art.height && it.sameAs(art) } == true) return
        coverArt = art
        coverKey = key
        scope.launch {
            val bitmap = art ?: uri?.takeIf { it.startsWith("content") }?.let {
                withContext(Dispatchers.IO) {
                    runCatching { ImageDecoder.decodeBitmap(ImageDecoder.createSource(context.contentResolver, Uri.parse(it))) }.getOrNull()
                }
            }
            val colours = withContext(Dispatchers.Default) { Mood.of(bitmap) }
            if (coverKey == key) { cover.value = bitmap; mood.value = colours }
        }
    }

    private fun readCast(c: Cast) {
        val id = c.id?.takeIf { it.startsWith("spotify:track:") }
        if (id == coverKey && id != null) return
        coverKey = id
        coverArt = null
        if (id == null) { cover.value = null; mood.value = Mood.Default; return }
        scope.launch {
            val bitmap = withContext(Dispatchers.IO) {
                runCatching {
                    val url = org.json.JSONObject(Web.text("https://open.spotify.com/oembed?url=$id")!!).getString("thumbnail_url")
                    val file = File(context.cacheDir, "cast")
                    if (url.startsWith("https://") && Web.file(url, file, 2_000_000)) ImageDecoder.decodeBitmap(ImageDecoder.createSource(file)) { d, _, _ -> d.allocator = ImageDecoder.ALLOCATOR_SOFTWARE } else null
                }.getOrNull()
            }
            val colours = withContext(Dispatchers.Default) { Mood.of(bitmap) }
            if (coverKey == id) { cover.value = bitmap; mood.value = colours }
        }
    }

    fun position(): Long {
        val b = beat.value
        if (!b.playing) return b.position
        return b.position + ((SystemClock.elapsedRealtime() - b.at) * b.speed).toLong()
    }

    private fun key(code: Int) {
        val audio = context.getSystemService(android.media.AudioManager::class.java)
        for (a in intArrayOf(KeyEvent.ACTION_DOWN, KeyEvent.ACTION_UP)) audio.dispatchMediaKeyEvent(KeyEvent(a, code))
    }

    fun toggle() = if (onCast) key(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE) else current?.run { if (playing(this)) transportControls.pause() else transportControls.play() } ?: Unit
    fun next() = if (onCast) key(KeyEvent.KEYCODE_MEDIA_NEXT) else current?.transportControls?.skipToNext() ?: Unit
    fun previous() = if (onCast) key(KeyEvent.KEYCODE_MEDIA_PREVIOUS) else current?.transportControls?.skipToPrevious() ?: Unit
    fun seek(to: Long) {
        val c = current ?: return
        c.transportControls.seekTo(to.coerceAtLeast(0))
        beat.value = beat.value.copy(position = to.coerceAtLeast(0), at = SystemClock.elapsedRealtime())
    }
    fun openApp(context: Context) {
        val app = (if (onCast) Near.SPOTIFY else current?.packageName) ?: return
        context.packageManager.getLaunchIntentForPackage(app)?.let { runCatching { context.startActivity(it) } }
    }
}
