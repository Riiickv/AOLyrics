package com.riiick.aolyrics.core

import com.riiick.aolyrics.R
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

enum class Role(val label: Int) { PREV(R.string.line_previous), NOW(R.string.line_current), NEXT(R.string.line_next) }

enum class Flow(val label: Int) {
    CUT(R.string.flow_none), MELT(R.string.flow_slide), FADE(R.string.flow_fade), FOCUS(R.string.flow_blur), ZOOM(R.string.flow_zoom), RISE(R.string.flow_rise), BOUNCE(R.string.flow_spring), RIPPLE(R.string.flow_wave), SCATTER(R.string.flow_scatter);

    val swaps: Boolean get() = this == FADE || this == FOCUS || this == ZOOM || this == RISE

    val byWord: Boolean get() = this == RIPPLE || this == SCATTER
}

enum class Effect(val label: Int) { NONE(R.string.effect_none), EDGE(R.string.effect_edges), POOL(R.string.effect_bottom), AURA(R.string.effect_aura) }

enum class Roman(val label: Int) { OFF(R.string.off), ON(R.string.roman_on), ABOVE(R.string.roman_above), GRADUAL(R.string.roman_gradual) }

enum class Part(val label: Int) {
    SONG(R.string.part_title), PROGRESS(R.string.part_progress), TIME(R.string.part_time), PREVIOUS(R.string.part_previous), PLAY(R.string.part_play), NEXT(R.string.part_next),
    LIKE(R.string.part_like), SHUFFLE(R.string.part_shuffle), REPEAT(R.string.part_repeat), MORE(R.string.part_more),
}

enum class DeckStyle(val label: Int) { CLASSIC(R.string.classic), EXPRESSIVE(R.string.expressive), NEURAL(R.string.light) }

data class Deck(val style: DeckStyle = DeckStyle.NEURAL, val hidden: Set<Part> = setOf(Part.MORE))

enum class Backdrop(val label: Int) { NONE(R.string.cover_none), BLUR(R.string.cover_blur), COVER(R.string.cover_full) }

enum class Shine(val label: Int) { OFF(R.string.off), MUSIC(R.string.shine_music), ALWAYS(R.string.shine_always) }

enum class Panel(val label: Int) { OFF(R.string.off), TAP(R.string.panel_tap), ALWAYS(R.string.shine_always) }

data class Piece(val x: Float, val y: Float, val style: LineStyle)

data class Type(
    val prev: LineStyle, val now: LineStyle, val next: LineStyle, val flow: Flow, val flowMs: Int, val lines: Int, val left: Boolean,
    val fill: Boolean,
) {
    fun style(role: Role) = when (role) { Role.PREV -> prev; Role.NOW -> now; Role.NEXT -> next }
    fun with(role: Role, s: LineStyle) = when (role) {
        Role.PREV -> copy(prev = s)
        Role.NOW -> copy(now = s)
        Role.NEXT -> copy(next = s)
    }
}

data class Look(
    val prev: LineStyle = LineStyle(size = 19f, weight = 420f, alpha = 0.38f),
    val now: LineStyle = LineStyle(size = 36f, weight = 720f, tint = Tint(TintKind.COVER)),
    val next: LineStyle = LineStyle(size = 21f, weight = 420f, alpha = 0.55f),
    val flow: Flow = Flow.MELT,
    val flowMs: Int = 700,
    val lines: Int = 3,
    val left: Boolean = false,
    val fill: Boolean = true,
    val home: Deck = Deck(),
    val homeShown: Boolean = true,
    val lock: Deck = Deck(),
    val skin: Skin = Skin.of(DeckStyle.NEURAL),
    val shape: String = "Cookie9Sided",
    val spin: Boolean = true,
    val backdrop: Backdrop = Backdrop.NONE,
    val film: Boolean = true,
    val sync: Boolean = false,
    val haptics: Boolean = false,
    val thump: Float = 0.5f,
    val react: Float = 0.6f,
    val roman: Roman = Roman.ON,
    val lockType: Type? = null,
    val clockAt: Piece = Piece(0.5f, 0.1f, LineStyle(58f, 560f, spacing = -0.02f, alpha = 0.9f)),
    val songAt: Piece = Piece(0.5f, 0.94f, LineStyle(15f, 500f, alpha = 0.5f)),
    val barAt: Piece = Piece(0.5f, 0.77f, LineStyle(13f, 500f, alpha = 0.55f)),
    val lyricsY: Float = 0.45f,
    val keysY: Float = 0.855f,
    val panelY: Float = 0.84f,
    val aodCover: Backdrop = Backdrop.NONE,
    val aodCoverLevel: Float = 0.35f,
    val aodFilm: Boolean = false,
    val aodScroll: Boolean = false,
    val aod: Boolean = true,
    val clock: Boolean = true,
    val song: Boolean = true,
    val pocket: Boolean = true,
    val panel: Panel = Panel.TAP,
    val wakeTwice: Boolean = true,
    val effect: Effect = Effect.NONE,
    val effectLevel: Float = 0.8f,
    val likeAod: Boolean = true,
    val brightness: Float = 0.12f,
    val shine: Shine = Shine.MUSIC,
    val shineLevel: Float = 0.8f,
    val offset: Int = 400,
    val detect: Boolean = true,
    val tempo: Boolean = true,
    val apps: Map<String, Boolean> = emptyMap(),
    val asked: Set<String> = emptySet(),
) {
    val latin: Boolean get() = roman != Roman.OFF

    val type: Type get() = Type(prev, now, next, flow, flowMs, lines, left, fill)
    val locked: Type get() = lockType ?: type
    val lockLook: Look get() = Look(roman = roman, offset = offset).wear(locked)

    fun wear(t: Type) = copy(prev = t.prev, now = t.now, next = t.next, flow = t.flow, flowMs = t.flowMs, lines = t.lines, left = t.left, fill = t.fill)

    fun style(role: Role) = when (role) { Role.PREV -> prev; Role.NOW -> now; Role.NEXT -> next }
}

class Preset(val name: Int, val prev: LineStyle, val now: LineStyle, val next: LineStyle)

val presets = Look().let { d ->
    listOf(
        Preset(R.string.soft, d.prev, d.now, d.next),
        Preset(
            R.string.poster,
            LineStyle(22f, 800f, 60f, 0f, alpha = 0.3f),
            LineStyle(54f, 950f, 62f, 0f, spacing = -0.02f, tint = Tint(TintKind.COVER)),
            LineStyle(22f, 800f, 60f, 0f, alpha = 0.45f),
        ),
        Preset(
            R.string.whisper,
            LineStyle(20f, 200f, 100f, 60f, spacing = 0.02f, alpha = 0.4f),
            LineStyle(36f, 260f, 104f, 60f, spacing = 0.01f),
            LineStyle(20f, 200f, 100f, 60f, spacing = 0.02f, alpha = 0.55f),
        ),
        Preset(
            R.string.wide,
            LineStyle(17f, 500f, 130f, 100f, alpha = 0.35f),
            LineStyle(31f, 850f, 148f, 100f, tint = Tint(TintKind.COVER)),
            LineStyle(17f, 500f, 130f, 100f, alpha = 0.5f),
        ),
        Preset(
            R.string.tilt,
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
        put("fill", l.fill); put("roman", l.roman.name); put("lyricsY", l.lyricsY.toDouble()); put("keysY", l.keysY.toDouble()); put("panelY", l.panelY.toDouble()); put("clockAt", write(l.clockAt)); put("songAt", write(l.songAt)); put("barAt", write(l.barAt)); put("lockType", write(l.locked)); put("aodCover", l.aodCover.name); put("aodCoverLevel", l.aodCoverLevel.toDouble()); put("aodFilm", l.aodFilm); put("aodScroll", l.aodScroll); put("aod", l.aod); put("clock", l.clock); put("song", l.song)
        put("pocket", l.pocket); put("panel", l.panel.name); put("wakeTwice", l.wakeTwice); put("effect", l.effect.name); put("light", l.brightness.toDouble()); put("likeAod", l.likeAod)
        put("effectLevel", l.effectLevel.toDouble()); put("shine", l.shine.name); put("shineLevel", l.shineLevel.toDouble())
        put("v", 8); put("haptics", l.haptics); put("thump", l.thump.toDouble()); put("home", write(l.home)); put("lock", write(l.lock)); put("skin", l.skin.json())
        put("shape", l.shape); put("spin", l.spin); put("backdrop", l.backdrop.name); put("film", l.film)
        put("sync", l.sync); put("react", l.react.toDouble())
        put("homeShown", l.homeShown); put("asked", l.asked.joinToString(",")); put("offset", l.offset); put("detect", l.detect); put("tempo", l.tempo); put("apps", JSONObject(l.apps as Map<*, *>))
    }

    private fun write(p: Piece) = write(p.style).apply { put("x", p.x.toDouble()); put("y", p.y.toDouble()) }

    private fun read(o: JSONObject?, d: Piece): Piece = if (o == null) d else Piece(f(o, "x", d.x), f(o, "y", d.y), read(o, d.style))

    private fun write(t: Type) = JSONObject().apply {
        put("prev", write(t.prev)); put("now", write(t.now)); put("next", write(t.next)); put("flow", t.flow.name); put("flowMs", t.flowMs); put("lines", t.lines); put("left", t.left)
        put("fill", t.fill)
    }

    private fun read(o: JSONObject?, d: Type): Type = if (o == null) d else Type(
        read(o.optJSONObject("prev"), d.prev), read(o.optJSONObject("now"), d.now), read(o.optJSONObject("next"), d.next), named(o.optString("flow"), d.flow), o.optInt("flowMs", d.flowMs), o.optInt("lines", d.lines), o.optBoolean("left", d.left),
        o.optBoolean("fill", d.fill),
    )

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
            home = read(o.optJSONObject("home"), d.home).renew(o), lock = read(o.optJSONObject("lock"), d.lock).renew(o),
            shape = o.optString("shape", d.shape), spin = o.optBoolean("spin", d.spin), backdrop = named(o.optString("backdrop"), d.backdrop), film = o.optBoolean("film", d.film),
            sync = o.optBoolean("sync", d.sync), haptics = o.optBoolean("haptics", d.haptics), thump = if (o.optInt("v") < 6) d.thump else o.optDouble("thump", d.thump.toDouble()).toFloat(), react = o.optDouble("react", d.react.toDouble()).toFloat(), roman = named(o.optString("roman"), if (o.optBoolean("latin", true)) Roman.ON else Roman.OFF),
            lyricsY = f(o, "lyricsY", d.lyricsY).let { if (o.optInt("v") < 8) it.coerceIn(0.25f, 0.75f) else it }, keysY = f(o, "keysY", d.keysY), panelY = f(o, "panelY", d.panelY), barAt = read(o.optJSONObject("barAt"), d.barAt),
            clockAt = read(o.optJSONObject("clockAt"), d.clockAt.copy(y = f(o, "clockY", d.clockAt.y), style = d.clockAt.style.copy(size = f(o, "clockSize", d.clockAt.style.size), weight = f(o, "clockWeight", d.clockAt.style.weight), width = f(o, "clockWidth", d.clockAt.style.width)))),
            songAt = read(o.optJSONObject("songAt"), d.songAt.copy(y = f(o, "songY", d.songAt.y))),
            aodCover = named(o.optString("aodCover"), d.aodCover), aodCoverLevel = f(o, "aodCoverLevel", d.aodCoverLevel), aodFilm = o.optBoolean("aodFilm", d.aodFilm), aodScroll = o.optBoolean("aodScroll", d.aodScroll),
            aod = o.optBoolean("aod", d.aod), clock = o.optBoolean("clock", d.clock), song = o.optBoolean("song", d.song),
            pocket = o.optBoolean("pocket", d.pocket), panel = named(o.optString("panel"), if (o.optBoolean("controls", true)) Panel.TAP else Panel.OFF), wakeTwice = o.optBoolean("wakeTwice", d.wakeTwice), effect = if (o.optString("effect") == "DOTS") Effect.AURA else named(o.optString("effect"), d.effect),
            brightness = o.optDouble("light", d.brightness.toDouble()).toFloat(), likeAod = o.optBoolean("likeAod", d.likeAod),
            effectLevel = o.optDouble("effectLevel", d.effectLevel.toDouble()).toFloat().let { if (o.optInt("v") < 5 && it in 0.595f..0.605f) d.effectLevel else it }, shine = named(o.optString("shine"), d.shine),
            shineLevel = o.optDouble("shineLevel", d.shineLevel.toDouble()).toFloat(), offset = o.optInt("offset", d.offset), detect = o.optBoolean("detect", d.detect), tempo = o.optBoolean("tempo", d.tempo),
            homeShown = o.optBoolean("homeShown", d.homeShown), asked = o.optString("asked").split(",").filter { it.isNotEmpty() }.toSet(),
            apps = o.optJSONObject("apps")?.takeIf { o.optInt("v") >= 7 || o.optBoolean("pick") }?.let { a -> a.keys().asSequence().associateWith { a.optBoolean(it) } } ?: emptyMap(),
        ).let { it.copy(lockType = read(o.optJSONObject("lockType"), it.type), skin = Skin.read(o.optJSONObject("skin"), Skin.of(it.lock.style))) }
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
