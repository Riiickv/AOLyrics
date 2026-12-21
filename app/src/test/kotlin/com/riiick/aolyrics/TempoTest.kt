package com.riiick.aolyrics

import com.riiick.aolyrics.core.Ear
import com.riiick.aolyrics.core.Line
import com.riiick.aolyrics.core.Tempo
import com.riiick.aolyrics.core.Word
import org.junit.Assert.assertEquals
import org.junit.Test
import kotlin.random.Random

class TempoTest {
    private fun line(vararg starts: Long) = Line(starts.first(), starts.last() + 300, starts.map { Word("a", it, it + 200) })

    @Test fun findsPhaseFromWords() {
        val r = Random(4)
        val lines = (0 until 20).map { k -> val t = 1_230L + k * 2_000L; line(t, t + 500 + r.nextLong(-40, 40), t + 1_000 + r.nextLong(-40, 40), t + 1_250) }
        assertEquals(230f, Tempo.phase(lines, 500f), 25f)
    }

    @Test fun lineStartsAlone() {
        val lines = (0 until 10).map { k -> Line(400L + k * 2_400L, 400L + k * 2_400L + 2_000, listOf(Word("a b"))) }
        assertEquals(400f % 600f, Tempo.phase(lines, 600f), 1f)
    }

    @Test fun nothingSung() = assertEquals(0f, Tempo.phase(emptyList(), 500f), 0f)

    private fun beat(bpm: Int, offbeat: Float, seed: Int): Float {
        val r = Random(seed)
        val d = Tempo.Drum()
        val step = 30_000.0 / bpm
        var ms = 5_000L
        while (ms < 25_000) {
            val k = (ms / step).toInt()
            val since = ms - k * step
            val hit = (if (since < 60) (if (k % 2 == 0) 1f else offbeat) else 0f) + 0.2f * r.nextFloat()
            d.feed(hit, ms)
            ms += r.nextLong(18, 30)
        }
        return d.bpm
    }

    @Test fun hearsTheBeat() = listOf(84, 96, 104, 117, 128, 140, 160).forEach { assertEquals(it.toFloat(), beat(it, 0.45f, it), 2f) }

    @Test fun hearsDrumsUnderMusic() = listOf(88, 100, 122, 146).forEach { bpm ->
        val r = Random(bpm)
        val d = Tempo.Drum()
        val low = Ear.Band()
        val high = Ear.Band()
        val beat = 60_000.0 / bpm
        var ms = 9_000L
        while (ms < 40_000) {
            val k = ((ms % beat) / beat).toFloat() * (beat / 1000).toFloat()
            val n = (ms / beat).toInt()
            val hat = ((ms % (beat / 2)) / 1000).toFloat()
            val dt = r.nextLong(20, 34)
            low.feed(0.12f * kotlin.math.exp(-k / 0.07f) + 0.05f + 0.02f * r.nextFloat(), dt / 1000f, 0.3f)
            high.feed((if (n % 2 == 1) 0.08f * kotlin.math.exp(-k / 0.05f) else 0f) + 0.03f * kotlin.math.exp(-hat / 0.02f) + 0.02f * r.nextFloat(), dt / 1000f, 0.3f)
            d.feed(low.hit + 0.4f * high.hit, ms)
            ms += dt
        }
        assertEquals(bpm.toFloat(), d.bpm, 2f)
    }

    @Test fun readsTempoFromLines() {
        val r = Random(9)
        val lines = (0 until 40).map { k -> val t = 900L + (k * 4 + r.nextInt(2)) * 517L + r.nextLong(-45, 45); Line(t, t + 1_500, listOf(Word("a b"))) }
        assertEquals(60_000f / 517f, Tempo.steady(lines)!!, 1f)
    }

    @Test fun noTempoInNoise() {
        val r = Random(3)
        assertEquals(null, Tempo.steady((0 until 40).map { k -> val t = 900L + k * 2_300L + r.nextLong(-900, 900); Line(t, t + 1_500, listOf(Word("a b"))) }))
    }
}
