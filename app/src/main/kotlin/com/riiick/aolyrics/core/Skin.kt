package com.riiick.aolyrics.core

import com.riiick.aolyrics.R
import org.json.JSONObject

enum class Rail(val label: Int) { LIGHT(R.string.light), DOTS(R.string.rail_dots), WAVE(R.string.rail_wave) }

enum class Count(val label: Int) { TOTAL(R.string.count_total), LEFT(R.string.count_left), GONE(R.string.count_gone) }

enum class Beside(val label: Int) { BELOW(R.string.below), ABOVE(R.string.above), SIDES(R.string.sides) }

data class Key(
    val shape: String = PILL,
    val size: Float = 58f,
    val stretch: Float = 100f,
    val round: Float = 100f,
    val icon: Float = 31f,
    val solid: Boolean = false,
    val spin: Boolean = false,
    val main: Boolean = true,
    val ink: Tint = Tint(TintKind.COVER),
    val alpha: Float = 1f,
    val back: Tint = Tint(TintKind.COVER),
    val level: Float = 0.32f,
) {
    val cut: Boolean get() = shape != BARE && shape != PILL

    companion object { const val BARE = "None"; const val PILL = "Rounded" }
}

data class Bar(
    val rail: Rail = Rail.LIGHT,
    val thick: Float = 1f,
    val wide: Float = 1f,
    val tall: Float = 1f,
    val knob: Float = 1f,
    val glow: Float = 1f,
    val rest: Float = 1f,
    val tint: Tint = Tint(TintKind.COVER),
    val alpha: Float = 1f,
)

data class Skin(
    val keys: Map<Part, Key>,
    val bar: Bar,
    val gap: Float,
    val count: Count = Count.TOTAL,
    val beside: Beside = Beside.BELOW,
    val scale: Float = 1f,
    val back: Float = 1f,
    val stay: Int = 5,
) {
    fun key(p: Part) = keys[p] ?: Key()

    fun with(p: Part, k: Key) = copy(keys = keys + (p to k))

    fun spins(hidden: Set<Part>) = keys.any { (p, k) -> k.spin && k.cut && p !in hidden }

    fun json() = JSONObject().apply {
        put("gap", gap.toDouble()); put("count", count.name); put("beside", beside.name); put("scale", scale.toDouble()); put("back", back.toDouble()); put("stay", stay)
        put("bar", JSONObject().apply {
            put("rail", bar.rail.name); put("thick", bar.thick.toDouble()); put("wide", bar.wide.toDouble()); put("tall", bar.tall.toDouble()); put("knob", bar.knob.toDouble())
            put("glow", bar.glow.toDouble()); put("rest", bar.rest.toDouble()); put("tint", write(bar.tint)); put("alpha", bar.alpha.toDouble())
        })
        put("keys", JSONObject().apply { keys.forEach { (p, k) -> put(p.name, write(k)) } })
    }

    companion object {
        val buttons = listOf(Part.PREVIOUS, Part.PLAY, Part.NEXT, Part.LIKE, Part.SHUFFLE, Part.REPEAT, Part.MORE)

        fun of(style: DeckStyle): Skin = when (style) {
            DeckStyle.NEURAL -> {
                val side = Key(Key.BARE, 58f, icon = 31f)
                val small = Key(Key.BARE, 50f, icon = 23f)
                Skin(
                    mapOf(
                        Part.PREVIOUS to side, Part.PLAY to Key(size = 64f, stretch = 150f, icon = 27f, solid = true), Part.NEXT to side,
                        Part.LIKE to small.copy(main = false), Part.SHUFFLE to small, Part.REPEAT to small, Part.MORE to small.copy(main = false),
                    ),
                    Bar(), 41f,
                )
            }
            DeckStyle.EXPRESSIVE -> {
                val side = Key("Cookie4Sided", 66f, icon = 28f, solid = true, level = 0.18f)
                val small = Key("Sunny", 50f, icon = 22f, solid = true, main = false, level = 0.12f)
                Skin(
                    mapOf(
                        Part.PREVIOUS to side, Part.PLAY to Key("Cookie9Sided", 98f, icon = 36f, solid = true), Part.NEXT to side,
                        Part.LIKE to small, Part.SHUFFLE to small.copy(shape = "Cookie6Sided"), Part.REPEAT to small.copy(shape = "Cookie12Sided"), Part.MORE to small.copy(shape = "Pentagon"),
                    ),
                    Bar(Rail.DOTS), 22f,
                )
            }
            DeckStyle.CLASSIC -> {
                val side = Key(size = 72f, stretch = 135f, icon = 28f, solid = true, level = 0.18f)
                val small = Key(size = 50f, stretch = 200f, round = 72f, icon = 22f, solid = true, main = false, level = 0.12f)
                Skin(
                    mapOf(
                        Part.PREVIOUS to side, Part.PLAY to Key(size = 72f, stretch = 229f, round = 67f, icon = 30f, solid = true), Part.NEXT to side,
                        Part.LIKE to small, Part.SHUFFLE to small, Part.REPEAT to small, Part.MORE to small,
                    ),
                    Bar(Rail.WAVE), 8f,
                )
            }
        }

        fun read(o: JSONObject?, d: Skin): Skin {
            o ?: return d
            val b = o.optJSONObject("bar") ?: JSONObject()
            val k = o.optJSONObject("keys") ?: JSONObject()
            return Skin(
                d.keys.mapValues { (p, was) -> read(k.optJSONObject(p.name), was) },
                Bar(
                    named(b.optString("rail"), d.bar.rail), f(b, "thick", d.bar.thick), f(b, "wide", d.bar.wide), f(b, "tall", d.bar.tall), f(b, "knob", d.bar.knob),
                    f(b, "glow", d.bar.glow), f(b, "rest", d.bar.rest), tint(b.optJSONObject("tint"), d.bar.tint), f(b, "alpha", d.bar.alpha),
                ),
                f(o, "gap", d.gap), named(o.optString("count"), d.count), named(o.optString("beside"), d.beside), f(o, "scale", d.scale), f(o, "back", d.back), o.optInt("stay", d.stay),
            )
        }

        private fun write(t: Tint) = JSONObject().apply { put("kind", t.kind.name); put("from", t.from.toDouble()); put("to", t.to.toDouble()); put("strength", t.strength.toDouble()) }

        private fun tint(o: JSONObject?, d: Tint) = if (o == null) d else Tint(named(o.optString("kind"), d.kind), f(o, "from", d.from), f(o, "to", d.to), f(o, "strength", d.strength))

        private fun write(k: Key) = JSONObject().apply {
            put("shape", k.shape); put("size", k.size.toDouble()); put("stretch", k.stretch.toDouble()); put("round", k.round.toDouble()); put("icon", k.icon.toDouble()); put("solid", k.solid); put("spin", k.spin)
            put("main", k.main); put("ink", write(k.ink)); put("alpha", k.alpha.toDouble()); put("back", write(k.back)); put("level", k.level.toDouble())
        }

        private fun read(o: JSONObject?, d: Key) = if (o == null) d else Key(
            o.optString("shape", d.shape), f(o, "size", d.size), f(o, "stretch", d.stretch), f(o, "round", d.round), f(o, "icon", d.icon), o.optBoolean("solid", d.solid), o.optBoolean("spin", d.spin),
            o.optBoolean("main", d.main), tint(o.optJSONObject("ink"), d.ink), f(o, "alpha", d.alpha), tint(o.optJSONObject("back"), d.back), f(o, "level", d.level),
        )

        private fun f(o: JSONObject, key: String, or: Float) = o.optDouble(key, or.toDouble()).toFloat()

        private inline fun <reified T : Enum<T>> named(name: String, or: T): T = enumValues<T>().firstOrNull { it.name == name } ?: or
    }
}
