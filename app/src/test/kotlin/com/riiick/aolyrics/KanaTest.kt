package com.riiick.aolyrics

import com.riiick.aolyrics.core.Kana
import com.riiick.aolyrics.core.Lyrics
import com.riiick.aolyrics.core.Word
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class KanaTest {
    @Test fun kana() {
        assertEquals("kyou", Kana.of("キョウ"))
        assertEquals("kitto", Kana.of("キット"))
        assertEquals("matcha", Kana.of("マッチャ"))
        assertEquals("fan", Kana.of("ファン"))
        assertEquals("raamen", Kana.of("ラーメン"))
    }

    @Test fun apple() {
        val words = listOf(Word("ねぇ、", 0, 400, gap = false), Word("どっかに", 400, 2000, gap = false), Word("置いてきたような", 2000, 5000, gap = false))
        val out = Kana.line(words)
        println(out.joinToString(" | ") { "${it.text} <${it.native}> ${it.gap}" })
        assertEquals(3, out.size)
        assertEquals("ねぇ、", out[0].native)
        assertEquals("nee,", out[0].text)
        assertTrue(out[1].text, out[1].text.startsWith("dokka"))
        assertTrue(out[2].text, out[2].text.startsWith("oite"))
    }

    @Test fun lrclib() {
        val line = Lyrics.parseLrc("[00:01.00]事が一つ二つ浮いているけど\n[00:05.00]踊り子", 10_000)
        line.forEach { l -> println(Kana.line(l.words).joinToString(" | ") { "${it.text} <${it.native}> ${it.start}" }) }
        val out = Kana.line(line[0].words)
        assertTrue(out.all { it.text.none { c -> c in '\u3040'..'\u30ff' || c in '\u4e00'..'\u9fff' } })
        assertEquals("odoriko", Kana.line(line[1].words).joinToString("") { it.text })
    }
}
