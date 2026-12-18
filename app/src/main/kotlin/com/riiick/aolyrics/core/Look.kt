package com.riiick.aolyrics.core

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import org.json.JSONObject

enum class TintKind { WHITE, COVER, BLEND, OWN }

data class Tint(val kind: TintKind, val from: Float = 12f, val to: Float = 330f, val strength: Float = 0.55f)

data class LineStyle(
    val size: Float,
    val weight: Float,
    val width: Float = 100f,
    val round: Float = 100f,
    val slant: Float = 0f,
    val spacing: Float = 0f,
    val alpha: Float = 1f,
    val tint: Tint = Tint(TintKind.WHITE),
)

enum class Role(val label: String) { PREV("Previous"), NOW("Current"), NEXT("Next") }

enum class Flow(val label: String) {
    CUT("None"), MELT("Slide"), FADE("Fade"), FOCUS("Blur"), ZOOM("Zoom"), RISE("Rise"), BOUNCE("Spring"), RIPPLE("Wave"), SCATTER("Scatter");

    val swaps: Boolean get() = this == FADE || this == FOCUS || this == ZOOM || this == RISE

    val byWord: Boolean get() = this == RIPPLE || this == SCATTER
}

enum class Effect(val label: String) { NONE("None"), EDGE("Edges"), POOL("Bottom"), AURA("Aura") }

enum class Roman(val label: String) { OFF("Off"), ON("Romanized"), ABOVE("With original"), GRADUAL("Gradual") }

enum class Part(val label: String) {
    SONG("Song title"), PROGRESS("Progress bar"), TIME("Elapsed time"), PREVIOUS("Previous"), PLAY("Play/Pause"), NEXT("Next"),
    LIKE("Like"), SHUFFLE("Shuffle"), REPEAT("Repeat"), MORE("More buttons"), UNLOCK("Unlock"),
}

enum class DeckStyle(val label: String) { CLASSIC("Classic"), EXPRESSIVE("Expressive"), NEURAL("Light") }

data class Deck(val style: DeckStyle = DeckStyle.NEURAL, val hidden: Set<Part> = setOf(Part.MORE))

enum class Backdrop(val label: String) { NONE("None"), BLUR("Blurred"), COVER("Full screen") }

enum class Shine(val label: String) { OFF("Off"), MUSIC("With music"), ALWAYS("Always") }

data class Look(
    val prev: LineStyle = LineStyle(size = 19f, weight = 420f, alpha = 0.38f),
    val now: LineStyle = LineStyle(size = 36f, weight = 720f, tint = Tint(TintKind.COVER)),
    val next: LineStyle = LineStyle(size = 21f, weight = 420f, alpha = 0.55f),
    val flow: Flow = Flow.MELT,
    val flowMs: Int = 700,
    val lines: Int = 3,
    val left: Boolean = false,
    val fill: Boolean = true,
    val guess: Boolean = true,
    val held: Boolean = true,
    val sung: Boolean = true,
    val voice: Boolean = true,
    val home: Deck = Deck(),
    val homeShown: Boolean = true,
    val lock: Deck = Deck(),
    val shape: String = "Cookie9Sided",
    val spin: Boolean = true,
    val backdrop: Backdrop = Backdrop.NONE,
    val film: Boolean = true,
    val sync: Boolean = false,
    val haptics: Boolean = false,
    val thump: Float = 0.5f,
    val react: Float = 0.6f,
    val roman: Roman = Roman.ON,
    val duet: Boolean = true,
    val clockY: Float = 0.1f,
    val lyricsY: Float = 0.45f,
    val songY: Float = 0.94f,
    val clockSize: Float = 58f,
    val clockWeight: Float = 560f,
    val clockWidth: Float = 100f,
    val aodCover: Backdrop = Backdrop.NONE,
    val aodCoverLevel: Float = 0.35f,
    val aodFilm: Boolean = false,
    val aodScroll: Boolean = false,
    val aod: Boolean = true,
    val clock: Boolean = true,
    val song: Boolean = true,
    val pocket: Boolean = true,
    val controls: Boolean = true,
    val wakeTwice: Boolean = true,
    val effect: Effect = Effect.NONE,
    val effectLevel: Float = 0.8f,
    val likeAod: Boolean = true,
    val brightness: Float = 0.12f,
    val shine: Shine = Shine.MUSIC,
    val shineLevel: Float = 0.8f,
    val offset: Int = 400,
    val detect: Boolean = true,
    val updates: Boolean = true,
    val apps: Map<String, Boolean> = emptyMap(),
    val asked: Set<String> = emptySet(),
) {
    val latin: Boolean get() = roman != Roman.OFF

    fun style(role: Role) = when (role) { Role.PREV -> prev; Role.NOW -> now; Role.NEXT -> next }
    fun with(role: Role, s: LineStyle) = when (role) {
        Role.PREV -> copy(prev = s)
        Role.NOW -> copy(now = s)
        Role.NEXT -> copy(next = s)
    }
}

class Preset(val name: String, val prev: LineStyle, val now: LineStyle, val next: LineStyle)

val presets = Look().let { d ->
    listOf(
        Preset("Soft", d.prev, d.now, d.next),
        Preset(
            "Poster",
            LineStyle(22f, 800f, 60f, 0f, alpha = 0.3f),
            LineStyle(54f, 950f, 62f, 0f, spacing = -0.02f, tint = Tint(TintKind.COVER)),
            LineStyle(22f, 800f, 60f, 0f, alpha = 0.45f),
        ),
        Preset(
            "Whisper",
            LineStyle(20f, 200f, 100f, 60f, spacing = 0.02f, alpha = 0.4f),
            LineStyle(36f, 260f, 104f, 60f, spacing = 0.01f),
            LineStyle(20f, 200f, 100f, 60f, spacing = 0.02f, alpha = 0.55f),
        ),
        Preset(
            "Wide",
            LineStyle(17f, 500f, 130f, 100f, alpha = 0.35f),
            LineStyle(31f, 850f, 148f, 100f, tint = Tint(TintKind.COVER)),
            LineStyle(17f, 500f, 130f, 100f, alpha = 0.5f),
        ),
        Preset(
            "Tilt",
            LineStyle(20f, 350f, 90f, 100f, -10f, alpha = 0.4f),
            LineStyle(38f, 780f, 92f, 100f, 0f, tint = Tint(TintKind.COVER)),
            LineStyle(20f, 350f, 90f, 100f, -10f, alpha = 0.55f),
        ),
    )
}

object Store {
    private lateinit var prefs: SharedPreferences
    private val state = MutableStateFlow(Look())
    val look: StateFlow<Look> get() = state

    fun open(context: Context) {
        prefs = context.getSharedPreferences("look", Context.MODE_PRIVATE)
        prefs.getString("look", null)?.let { saved -> runCatching { state.value = read(JSONObject(saved)) } }
    }

    fun set(change: (Look) -> Look) {
        val next = change(state.value)
        if (next == state.value) return
        state.value = next
        prefs.edit().putString("look", write(next).toString()).apply()
    }

    private fun write(l: Look) = JSONObject().apply {
        put("prev", write(l.prev)); put("now", write(l.now)); put("next", write(l.next))
        put("flow", l.flow.name); put("flowMs", l.flowMs); put("lines", l.lines); put("left", l.left)
        put("fill", l.fill); put("roman", l.roman.name); put("duet", l.duet); put("clockY", l.clockY.toDouble()); put("lyricsY", l.lyricsY.toDouble()); put("songY", l.songY.toDouble()); put("clockSize", l.clockSize.toDouble()); put("clockWeight", l.clockWeight.toDouble()); put("clockWidth", l.clockWidth.toDouble()); put("aodCover", l.aodCover.name); put("aodCoverLevel", l.aodCoverLevel.toDouble()); put("aodFilm", l.aodFilm); put("aodScroll", l.aodScroll); put("aod", l.aod); put("clock", l.clock); put("song", l.song)
        put("pocket", l.pocket); put("controls", l.controls); put("wakeTwice", l.wakeTwice); put("effect", l.effect.name); put("light", l.brightness.toDouble()); put("likeAod", l.likeAod)
        put("effectLevel", l.effectLevel.toDouble()); put("shine", l.shine.name); put("shineLevel", l.shineLevel.toDouble())
        put("v", 7); put("haptics", l.haptics); put("thump", l.thump.toDouble()); put("guess", l.guess); put("held", l.held); put("sung", l.sung); put("voice", l.voice); put("home", write(l.home)); put("lock", write(l.lock))
        put("shape", l.shape); put("spin", l.spin); put("backdrop", l.backdrop.name); put("film", l.film)
        put("sync", l.sync); put("react", l.react.toDouble())
        put("homeShown", l.homeShown); put("asked", l.asked.joinToString(",")); put("offset", l.offset); put("updates", l.updates); put("detect", l.detect); put("apps", JSONObject(l.apps as Map<*, *>))
    }

    private fun write(d: Deck) = JSONObject().apply { put("style", d.style.name); put("hidden", d.hidden.joinToString(",") { it.name }) }

    private fun Deck.renew(o: JSONObject) = if (o.optInt("v") < 3 && style == DeckStyle.EXPRESSIVE) copy(style = DeckStyle.NEURAL) else this

    private fun read(o: JSONObject?, d: Deck): Deck {
        o ?: return d
        val names = o.optString("hidden").split(',')
        return Deck(named(o.optString("style"), d.style), Part.entries.filter { it.name in names }.toSet())
    }

    private fun write(s: LineStyle) = JSONObject().apply {
        put("size", s.size.toDouble()); put("weight", s.weight.toDouble()); put("width", s.width.toDouble())
        put("round", s.round.toDouble()); put("slant", s.slant.toDouble()); put("spacing", s.spacing.toDouble())
        put("alpha", s.alpha.toDouble()); put("tint", s.tint.kind.name)
        put("from", s.tint.from.toDouble()); put("to", s.tint.to.toDouble()); put("strength", s.tint.strength.toDouble())
    }

    private fun read(o: JSONObject): Look {
        val d = Look()
        return Look(
            prev = read(o.optJSONObject("prev"), d.prev), now = read(o.optJSONObject("now"), d.now).let { if (o.optInt("v") < 4 && it.tint.kind == TintKind.BLEND) it.copy(tint = it.tint.copy(kind = TintKind.COVER)) else it }, next = read(o.optJSONObject("next"), d.next),
            flow = if (o.optInt("v") < 2) d.flow else named(o.optString("flow"), d.flow), flowMs = o.optInt("flowMs", d.flowMs), lines = o.optInt("lines", d.lines),
            left = o.optBoolean("left", d.left), fill = o.optBoolean("fill", d.fill),
            guess = o.optBoolean("guess", d.guess), held = o.optBoolean("held", d.held), sung = o.optBoolean("sung", d.sung), voice = o.optBoolean("voice", d.voice), home = read(o.optJSONObject("home"), d.home).renew(o), lock = read(o.optJSONObject("lock"), d.lock).renew(o),
            shape = o.optString("shape", d.shape), spin = o.optBoolean("spin", d.spin), backdrop = named(o.optString("backdrop"), d.backdrop), film = o.optBoolean("film", d.film),
            sync = o.optBoolean("sync", d.sync), haptics = o.optBoolean("haptics", d.haptics), thump = if (o.optInt("v") < 6) d.thump else o.optDouble("thump", d.thump.toDouble()).toFloat(), react = o.optDouble("react", d.react.toDouble()).toFloat(), roman = named(o.optString("roman"), if (o.optBoolean("latin", true)) Roman.ON else Roman.OFF), duet = o.optBoolean("duet", d.duet),
            clockY = f(o, "clockY", d.clockY), lyricsY = f(o, "lyricsY", d.lyricsY), songY = f(o, "songY", d.songY), clockSize = f(o, "clockSize", d.clockSize), clockWeight = f(o, "clockWeight", d.clockWeight), clockWidth = f(o, "clockWidth", d.clockWidth),
            aodCover = named(o.optString("aodCover"), d.aodCover), aodCoverLevel = f(o, "aodCoverLevel", d.aodCoverLevel), aodFilm = o.optBoolean("aodFilm", d.aodFilm), aodScroll = o.optBoolean("aodScroll", d.aodScroll),
            aod = o.optBoolean("aod", d.aod), clock = o.optBoolean("clock", d.clock), song = o.optBoolean("song", d.song),
            pocket = o.optBoolean("pocket", d.pocket), controls = o.optBoolean("controls", d.controls), wakeTwice = o.optBoolean("wakeTwice", d.wakeTwice), effect = if (o.optString("effect") == "DOTS") Effect.AURA else named(o.optString("effect"), d.effect),
            brightness = o.optDouble("light", d.brightness.toDouble()).toFloat(), likeAod = o.optBoolean("likeAod", d.likeAod),
            effectLevel = o.optDouble("effectLevel", d.effectLevel.toDouble()).toFloat().let { if (o.optInt("v") < 5 && it in 0.595f..0.605f) d.effectLevel else it }, shine = named(o.optString("shine"), d.shine),
            shineLevel = o.optDouble("shineLevel", d.shineLevel.toDouble()).toFloat(), offset = o.optInt("offset", d.offset), updates = o.optBoolean("updates", d.updates), detect = o.optBoolean("detect", d.detect),
            homeShown = o.optBoolean("homeShown", d.homeShown), asked = o.optString("asked").split(",").filter { it.isNotEmpty() }.toSet(),
            apps = o.optJSONObject("apps")?.takeIf { o.optInt("v") >= 7 || o.optBoolean("pick") }?.let { a -> a.keys().asSequence().associateWith { a.optBoolean(it) } } ?: emptyMap(),
        )
    }

    private fun read(o: JSONObject?, d: LineStyle): LineStyle {
        o ?: return d
        fun f(key: String, or: Float) = o.optDouble(key, or.toDouble()).toFloat()
        return LineStyle(
            f("size", d.size), f("weight", d.weight), f("width", d.width), f("round", d.round), f("slant", d.slant),
            f("spacing", d.spacing), f("alpha", d.alpha),
            Tint(named(o.optString("tint"), d.tint.kind), f("from", d.tint.from), f("to", d.tint.to), f("strength", d.tint.strength)),
        )
    }

    private fun f(o: JSONObject, key: String, or: Float) = o.optDouble(key, or.toDouble()).toFloat()

    private inline fun <reified T : Enum<T>> named(name: String, or: T): T = enumValues<T>().firstOrNull { it.name == name } ?: or
}
