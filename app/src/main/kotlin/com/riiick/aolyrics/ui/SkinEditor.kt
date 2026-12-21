package com.riiick.aolyrics.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.riiick.aolyrics.R
import com.riiick.aolyrics.core.Bar
import com.riiick.aolyrics.core.Beside
import com.riiick.aolyrics.core.Count
import com.riiick.aolyrics.core.DeckStyle
import com.riiick.aolyrics.core.Key
import com.riiick.aolyrics.core.Look
import com.riiick.aolyrics.core.Mood
import com.riiick.aolyrics.core.Panel
import com.riiick.aolyrics.core.Part
import com.riiick.aolyrics.core.Rail
import com.riiick.aolyrics.core.Skin
import com.riiick.aolyrics.core.Store
import kotlin.math.roundToInt

private fun dress(change: (Skin) -> Skin) = Store.set { it.copy(skin = change(it.skin)) }

@Composable
internal fun SkinEditor(look: Look, mood: Mood, part: Part?, pick: (Part?) -> Unit) {
    val skin = look.skin
    val base = Skin.of(look.lock.style)
    val hidden = look.lock.hidden
    val here = part?.takeIf { it !in hidden }
    val side = Modifier.padding(horizontal = 20.dp)
    val all = Part.entries.filter { it != Part.SONG }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Column(side, Arrangement.spacedBy(8.dp)) {
            Chips(DeckStyle.entries, look.lock.style, { stringResource(it.label) }) { s ->
                Store.set { it.copy(lock = it.lock.copy(style = s), skin = Skin.of(s).copy(count = it.skin.count, beside = it.skin.beside, scale = it.skin.scale, back = it.skin.back, stay = it.skin.stay)) }
            }
            Cap(stringResource(R.string.what_to_show))
            all.chunked(2).forEach { row ->
                Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) {
                    row.forEach { p ->
                        val on = p !in hidden
                        Tile(stringResource(p.label), on, Modifier.weight(1f), size = 15) { Store.set { it.copy(lock = it.lock.copy(hidden = if (on) hidden + p else hidden - p)) }; pick(if (on) null else p) }
                    }
                    if (row.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }
        Head(stringResource(R.string.customize))
        val scroll = rememberScrollState()
        val spots = remember { HashMap<Part?, Int>() }
        val lead = with(LocalDensity.current) { 60.dp.roundToPx() }
        LaunchedEffect(here) { withFrameNanos { }; spots[here]?.let { scroll.animateScrollTo((it - lead).coerceAtLeast(0)) } }
        Side(scroll) { (listOf(null) + all.filter { it !in hidden }).forEach { p -> Chip(stringResource(p?.label ?: R.string.layout), p == here, Modifier.onPlaced { spots[p] = it.positionInParent().x.roundToInt() }) { pick(p) } } }
        Column(side.padding(top = 6.dp), Arrangement.spacedBy(8.dp)) {
            when (here) {
                null -> Whole(look, skin, base)
                Part.PROGRESS -> Track(skin.bar, base.bar, mood) { change -> dress { it.copy(bar = change(it.bar)) } }
                Part.TIME -> {
                    Chips(Count.entries, skin.count, { stringResource(it.label) }) { v -> dress { it.copy(count = v) } }
                    if (Part.PROGRESS !in hidden) Chips(Beside.entries, skin.beside, { stringResource(it.label) }) { v -> dress { it.copy(beside = v) } }
                    StyleEditor(look.barAt.style, plain.barAt.style, mood, 8f..40f) { s -> Store.set { it.copy(barAt = it.barAt.copy(style = s)) } }
                }
                else -> Button(here, skin.key(here), base.key(here), mood) { change -> dress { it.with(here, change(it.key(here))) } }
            }
        }
    }
}

@Composable
private fun Whole(look: Look, skin: Skin, base: Skin) {
    Slide(stringResource(R.string.size), skin.scale * 100, 50f..150f, "%", steps = 50, reset = 100f) { v -> dress { it.copy(scale = v / 100) } }
    Slide(stringResource(R.string.gap), skin.gap, 0f..80f, steps = 80, reset = base.gap) { v -> dress { it.copy(gap = v) } }
    if (look.panel == Panel.TAP) {
        Slide(stringResource(R.string.background), skin.back * 100, 0f..100f, "%", steps = 20, reset = 100f) { v -> dress { it.copy(back = v / 100) } }
        Slide(stringResource(R.string.stay), skin.stay.toFloat(), 2f..30f, " s", steps = 28, reset = 5f) { v -> dress { it.copy(stay = v.roundToInt()) } }
    }
}

@Composable
private fun Track(b: Bar, d: Bar, mood: Mood, set: ((Bar) -> Bar) -> Unit) {
    Chips(Rail.entries, b.rail, { stringResource(it.label) }) { v -> set { it.copy(rail = v) } }
    Slide(stringResource(R.string.width), b.wide * 100, 20f..100f, "%", steps = 16, reset = d.wide * 100) { v -> set { it.copy(wide = v / 100) } }
    Slide(stringResource(R.string.thickness), b.thick * 100, 40f..400f, "%", steps = 36, reset = d.thick * 100) { v -> set { it.copy(thick = v / 100) } }
    if (b.rail != Rail.LIGHT) Slide(stringResource(R.string.height), b.tall * 100, 0f..250f, "%", steps = 25, reset = d.tall * 100) { v -> set { it.copy(tall = v / 100) } }
    Slide(stringResource(R.string.knob), b.knob * 100, 0f..300f, "%", steps = 30, reset = d.knob * 100) { v -> set { it.copy(knob = v / 100) } }
    if (b.rail != Rail.WAVE) Slide(stringResource(R.string.glow), b.glow * 100, 0f..250f, "%", steps = 25, reset = d.glow * 100) { v -> set { it.copy(glow = v / 100) } }
    Slide(stringResource(R.string.rest_line), b.rest * 100, 0f..400f, "%", steps = 40, reset = d.rest * 100) { v -> set { it.copy(rest = v / 100) } }
    Slide(stringResource(R.string.opacity), b.alpha * 100, 5f..100f, "%", steps = 19, reset = d.alpha * 100) { v -> set { it.copy(alpha = v / 100) } }
    Cap(stringResource(R.string.color))
    Tints(b.tint, mood) { t -> set { it.copy(tint = t) } }
}

private enum class Ground(val label: Int) { BARE(R.string.effect_none), PILL(R.string.pill), SHAPE(R.string.shape) }

@Composable
private fun Button(part: Part, k: Key, d: Key, mood: Mood, set: ((Key) -> Key) -> Unit) {
    Slide(stringResource(R.string.size), k.size, 24f..160f, steps = 136, reset = d.size) { v -> set { it.copy(size = v) } }
    Slide(stringResource(R.string.width), k.stretch, 50f..350f, "%", steps = 300, reset = d.stretch) { v -> set { it.copy(stretch = v) } }
    Slide(stringResource(R.string.icon_size), k.icon, 10f..90f, steps = 80, reset = d.icon) { v -> set { it.copy(icon = v) } }
    if (part == Part.PREVIOUS || part == Part.PLAY || part == Part.NEXT) Tile(stringResource(R.string.filled), k.solid, Modifier.fillMaxWidth()) { set { it.copy(solid = !it.solid) } }
    Chips(listOf(true, false), k.main, { stringResource(if (it) R.string.row_main else R.string.row_second) }) { v -> set { it.copy(main = v) } }
    Cap(stringResource(R.string.icon_color))
    Tints(k.ink, mood) { t -> set { it.copy(ink = t) } }
    Slide(stringResource(R.string.opacity), k.alpha * 100, 5f..100f, "%", steps = 19, reset = d.alpha * 100) { v -> set { it.copy(alpha = v / 100) } }
    Cap(stringResource(R.string.background))
    val now = when (k.shape) { Key.BARE -> Ground.BARE; Key.PILL -> Ground.PILL; else -> Ground.SHAPE }
    Chips(Ground.entries, now, { stringResource(it.label) }) { g -> if (g != now) set { it.copy(shape = when (g) { Ground.BARE -> Key.BARE; Ground.PILL -> Key.PILL; Ground.SHAPE -> if (d.cut) d.shape else "Circle" }) } }
    AnimatedVisibility(now == Ground.PILL) { Slide(stringResource(R.string.roundness), k.round, 0f..100f, "%", steps = 100, reset = d.round) { v -> set { it.copy(round = v) } } }
    AnimatedVisibility(now == Ground.SHAPE) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            ShapeGrid(k.shape) { v -> set { it.copy(shape = v) } }
            Tile(stringResource(R.string.rotate), k.spin, Modifier.fillMaxWidth()) { set { it.copy(spin = !it.spin) } }
        }
    }
    AnimatedVisibility(now != Ground.BARE) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Tints(k.back, mood) { t -> set { it.copy(back = t) } }
            Slide(stringResource(R.string.brightness), k.level * 100, 0f..100f, "%", steps = 50, reset = d.level * 100) { v -> set { it.copy(level = v / 100) } }
        }
    }
    Chip(stringResource(R.string.use_all), false, Modifier.fillMaxWidth(), height = 60.dp) { dress { s -> s.copy(keys = s.keys.mapValues { (_, was) -> k.copy(main = was.main) }) } }
}
