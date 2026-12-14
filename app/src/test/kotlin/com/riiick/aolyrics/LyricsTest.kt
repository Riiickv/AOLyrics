package com.riiick.aolyrics

import com.riiick.aolyrics.core.Ear
import com.riiick.aolyrics.core.Letters
import com.riiick.aolyrics.core.Line
import com.riiick.aolyrics.core.Lyrics
import com.riiick.aolyrics.core.Word
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LyricsTest {
    @Test fun lrc() {
        val l = Lyrics.parseLrc("[ar:x]\n[00:10.50]one two\n[00:12.00][00:30.00]three\n[00:14.00]\n", 40_000)
        assertEquals(listOf("• • •", "one two", "three", "• • •", "three"), l.map { it.text })
        assertEquals(10_500, l[1].start); assertEquals(12_000, l[1].end)
        assertEquals(14_000, l[3].start); assertEquals(30_000, l[3].end)
        assertEquals(-1, Lyrics.indexAt(l, -5)); assertEquals(1, Lyrics.indexAt(l, 11_000)); assertEquals(4, Lyrics.indexAt(l, 99_000))
    }

    @Test fun lyricsfile() {
        val y = """
version: '1.0'
metadata:
  title: T
lines:
- text: 'it''s a-b c'
  start_ms: 100
  end_ms: 900
  words:
  - text: 'it''s'
    start_ms: 100
  - text: a-
    start_ms: 300
    end_ms: 350
  - text: b
    start_ms: 400
  - text: c
    start_ms: 600
- text: "say \"hi\" é
    folded"
  start_ms: 1000
  end_ms: 2000
plain: |
  - text: nope
""".trimIndent()
        val l = Lyrics.parseLyricsfile(y)
        assertEquals(2, l.size)
        assertEquals("it's a-b c", l[0].text)
        assertEquals(listOf(100L to 300L, 300L to 350L, 400L to 600L, 600L to 900L), l[0].words.map { it.start to it.end })
        assertEquals("say \"hi\" é folded", l[1].text)
        assertTrue(l[0].timed); assertTrue(!l[1].timed)
    }

    @Test fun unspaced() = assertEquals(listOf("君", "の", "love", "を。"), Lyrics.split("君のloveを。").map { it.text })

    @Test fun plus() {
        val o = org.json.JSONObject("""{"lyrics":[{"time":1000,"duration":2000,"text":"enough go (oh)","syllabus":[
            {"time":1000,"duration":200,"text":"e"},{"time":1200,"duration":500,"text":"nough "},{"time":1900,"duration":400,"text":"(oh)","isBackground":true},{"time":1800,"duration":900,"text":"go "}]},
            {"time":3500,"duration":900,"text":"plain line here"}]}""")
        val l = Lyrics.parsePlus(o, 10_000)
        assertEquals("enough go oh", l[0].text)
        assertEquals(listOf(false, true, true, false), l[0].words.map { it.gap })
        assertEquals(listOf(1000L, 1200L, 1800L, 1900L), l[0].words.map { it.start })
        assertTrue(l[0].words.last().back); assertTrue(!l[1].timed)
    }

    @Test fun brackets() {
        val w = Lyrics.parseLrc("[00:01.00]Too young (to get bitter) now\n[00:05.00](Ooh)", 10_000)
        assertEquals(listOf("Too", "young", "now", "to", "get", "bitter"), w[0].words.map { it.text })
        assertEquals(listOf(false, false, false, true, true, true), w[0].words.map { it.back })
        assertEquals("Ooh", w[1].words.single().text); assertTrue(w[1].words.single().back)
    }

    @Test fun guess() {
        val l = Lyrics.guess(Lyrics.parseLrc("[00:01.00]Remember everything, now\n[00:20.00]x", 30_000))
        val w = l[0].words
        assertTrue(w.all { it.start >= 0 && it.end > it.start }); assertEquals(1_000L, w[0].start)
        assertEquals(w[0].end, w[1].start)
        assertTrue(w.last().end < 5_000)
        assertEquals(listOf(3, 1, 2, 1), listOf("Remember", "time", "little", "walked").map(Lyrics::syllables))
    }

    @Test fun wordsKeepTime() {
        val l = listOf(Line(1_000, 2_000, listOf(Word("a", 1_000, 1_200), Word("b", 1_200, 1_300), Word("c", 1_300, 2_000))), Line(2_000, 6_000, emptyList(), rest = true))
        assertEquals(0f, Ear.sung(l, -50, 900), 0f)
        assertEquals(1f, Ear.sung(l, 990, 1_010), 0f)
        assertEquals(0f, Ear.sung(l, 1_010, 1_190), 0f)
        assertTrue(Ear.sung(l, 1_290, 1_310) > Ear.sung(l, 1_190, 1_210))
        assertEquals(0f, Ear.sung(l, 1_900, 5_000), 0f)
        assertEquals(0f, Ear.sung(emptyList(), 0, 5_000), 0f)
    }

    @Test fun vowelsAreHeld() {
        val l = Letters.of("time", 2_000)
        assertEquals(listOf("t", "i", "m", "e"), l.text)
        assertTrue(l.begins[2] - l.begins[1] > 0.6f)
        assertTrue(l.weight[1] > l.weight[0] && l.weight[3] < 1f)
        assertEquals(0f, l.begins.first(), 0f); assertEquals(1f, l.begins.last(), 1e-5f)
        assertEquals(1f, Letters.of("my", 900).weight[1], 0f)
        assertEquals(1, Letters.of("\u0633\u0644\u0627\u0645", 900).text.size)
        assertEquals(listOf("e\u0301", "t"), Letters.of("e\u0301t", 300).text)
        assertEquals(1, Letters.of("", 0).text.size)
        assertEquals(0f, Letters.held(250), 0f); assertEquals(1f, Letters.held(2_000), 0f)
    }

    @Test fun rhythmKnowsWhatComes() {
        val r = com.riiick.aolyrics.core.Rhythm()
        val bar = setOf(0L, 50L, 85L, 130L)
        for (step in 100_000L until 101_000L) r.put(step * 10 + step % 7, if (step % 200 in bar) 1f else 0f, 0f, 0f)
        r.find()
        assertEquals(200, r.period)
        assertTrue(r.sure > 0.95f)
        for (step in 101_000L..101_012L) assertEquals(if (step % 200 in bar) 1f else 0f, r.ahead(r.kick, step), 0f)
        val noise = com.riiick.aolyrics.core.Rhythm()
        val dice = java.util.Random(3)
        for (step in 0L until 1_000L) noise.put(step * 10, if (dice.nextInt(45) == 0) 1f else 0f, 0f, 0f)
        noise.find()
        assertTrue("" + noise.sure, noise.sure < 0.6f)
    }

    @Test fun singersAreNoDrums() {
        val c = com.riiick.aolyrics.core.Cracks()
        var drums = 0
        var voice = 0
        for (i in 0 until 2_000) {
            val on = i % 100 < 5
            val what = i / 100 % 3
            val v = c.feed(if (on && what != 2) 1f else 0.05f, if (on) 1f else 0.05f, if (on && what != 1) 1f else 0.05f, 0.01f)
            if (v > 0f) { if (what == 0) drums++ else voice++ }
        }
        assertEquals(7, drums)
        assertEquals(0, voice)
    }

    @Test fun strikesAreFound() {
        val s = com.riiick.aolyrics.core.Strikes(0.11f, 0.38f)
        val at = (0 until 800).filter { i -> val since = i % 50; s.feed(0.2f + 0.01f * (i % 3) + kotlin.math.exp(-since / 8f), 0.01f) > 0f }.filter { it > 100 }
        assertEquals(at.toString(), 13, at.size)
        assertTrue(at.all { it % 50 <= 1 })
    }

    @Test fun spectrumFindsATone() {
        val e = FloatArray(512)
        com.riiick.aolyrics.core.Spectrum(1024).of(ByteArray(1024) { (128 + 100 * kotlin.math.sin(2 * Math.PI * 40 * it / 1024)).toInt().toByte() }, e)
        assertEquals(40, e.indices.maxByOrNull { e[it] })
        assertTrue(e[39] + e[40] + e[41] > 0.999f * e.sum())
    }
}
