package com.riiick.aolyrics.core

import com.atilika.kuromoji.ipadic.Token
import com.atilika.kuromoji.ipadic.Tokenizer

object Kana {
    @Volatile private var held: Tokenizer? = null

    private fun tokenizer(): Tokenizer = held ?: synchronized(this) { held ?: Tokenizer().also { held = it } }

    fun japanese(text: String) = text.any { it in '\u3040'..'\u30ff' }

    fun line(words: List<Word>): List<Word> {
        if (words.isEmpty()) return words
        val text = StringBuilder()
        val at = IntArray(words.size)
        words.forEachIndexed { i, w -> at[i] = text.length; text.append(w.text) }
        val pieces = Array(words.size) { mutableListOf<Pair<String, Boolean>>() }
        for (t in tokenizer().tokenize(text.toString())) {
            val r = roman(t)
            if (r.isBlank()) continue
            var i = words.lastIndex
            while (i > 0 && at[i] > t.position) i--
            pieces[i] += r to attach(t)
        }
        val out = mutableListOf<Word>()
        val lead = mutableListOf<Boolean>()
        words.forEachIndexed { i, w ->
            val p = pieces[i]
            if (p.isEmpty() && out.isNotEmpty()) {
                val last = out.last()
                out[out.lastIndex] = last.copy(native = (last.native ?: "") + w.text, start = if (last.start < 0) w.start else last.start, end = maxOf(last.end, w.end), gap = w.gap)
                return@forEachIndexed
            }
            val joined = if (p.isEmpty()) w.text else buildString { p.forEachIndexed { k, (r, glue) -> if (k > 0 && !glue) append(' '); append(r) } }
            out += w.copy(text = joined.trim(), native = w.text)
            lead += p.firstOrNull()?.second ?: false
        }
        return out.mapIndexed { j, w -> if (j < out.lastIndex) w.copy(gap = !lead[j + 1]) else w }.filter { it.text.isNotEmpty() }
    }

    private fun attach(t: Token): Boolean {
        val a = t.partOfSpeechLevel1
        val b = t.partOfSpeechLevel2
        return a == "助動詞" || a == "記号" || a == "助詞" && b == "接続助詞" || a == "動詞" && (b == "非自立" || b == "接尾") || a == "名詞" && b == "接尾"
    }

    private fun roman(t: Token): String {
        val surface = t.surface
        if (t.partOfSpeechLevel1 == "助詞") when (surface) { "は" -> return "wa"; "へ" -> return "e"; "を" -> return "o" }
        if (t.partOfSpeechLevel1 == "記号" || surface.none { it in '\u3040'..'\u30ff' || it in '\u3400'..'\u9fff' }) return marks(surface)
        val reading = t.reading.takeIf { it != "*" && it.isNotEmpty() } ?: surface
        return of(reading)
    }

    private fun marks(s: String) = buildString {
        s.forEach { c ->
            append(when (c) {
                '、' -> ","; '。' -> "."; '「', '」', '『', '』' -> "\""; '・' -> " "; '〜', '～' -> "~"; '　' -> " "
                in '\uff01'..'\uff5e' -> (c - 0xfee0).toString()
                else -> c.toString()
            })
        }
    }

    private val one = mapOf(
        'ア' to "a", 'イ' to "i", 'ウ' to "u", 'エ' to "e", 'オ' to "o", 'カ' to "ka", 'キ' to "ki", 'ク' to "ku", 'ケ' to "ke", 'コ' to "ko",
        'ガ' to "ga", 'ギ' to "gi", 'グ' to "gu", 'ゲ' to "ge", 'ゴ' to "go", 'サ' to "sa", 'シ' to "shi", 'ス' to "su", 'セ' to "se", 'ソ' to "so",
        'ザ' to "za", 'ジ' to "ji", 'ズ' to "zu", 'ゼ' to "ze", 'ゾ' to "zo", 'タ' to "ta", 'チ' to "chi", 'ツ' to "tsu", 'テ' to "te", 'ト' to "to",
        'ダ' to "da", 'ヂ' to "ji", 'ヅ' to "zu", 'デ' to "de", 'ド' to "do", 'ナ' to "na", 'ニ' to "ni", 'ヌ' to "nu", 'ネ' to "ne", 'ノ' to "no",
        'ハ' to "ha", 'ヒ' to "hi", 'フ' to "fu", 'ヘ' to "he", 'ホ' to "ho", 'バ' to "ba", 'ビ' to "bi", 'ブ' to "bu", 'ベ' to "be", 'ボ' to "bo",
        'パ' to "pa", 'ピ' to "pi", 'プ' to "pu", 'ペ' to "pe", 'ポ' to "po", 'マ' to "ma", 'ミ' to "mi", 'ム' to "mu", 'メ' to "me", 'モ' to "mo",
        'ヤ' to "ya", 'ユ' to "yu", 'ヨ' to "yo", 'ラ' to "ra", 'リ' to "ri", 'ル' to "ru", 'レ' to "re", 'ロ' to "ro",
        'ワ' to "wa", 'ヰ' to "i", 'ヱ' to "e", 'ヲ' to "o", 'ン' to "n", 'ヴ' to "vu",
        'ァ' to "a", 'ィ' to "i", 'ゥ' to "u", 'ェ' to "e", 'ォ' to "o", 'ャ' to "ya", 'ュ' to "yu", 'ョ' to "yo", 'ヮ' to "wa",
    )

    fun of(kana: String): String {
        val k = kana.map { if (it in 'ぁ'..'ゖ') it + 0x60 else it }
        val out = StringBuilder()
        var double = false
        var i = 0
        while (i < k.size) {
            val c = k[i]
            val next = k.getOrNull(i + 1)
            var r: String
            when {
                c == 'ッ' -> { double = true; i++; continue }
                c == 'ー' -> { out.lastOrNull { it in "aeiou" }?.let { out.append(it) }; i++; continue }
                one[c] == null -> { r = c.toString() }
                next != null && next in "ャュョ" && one[c]!!.endsWith("i") && c != 'イ' -> {
                    val base = one.getValue(c)
                    val v = one.getValue(next).last()
                    r = when (base) { "shi" -> "sh$v"; "chi" -> "ch$v"; "ji" -> "j$v"; else -> base.dropLast(1) + "y" + v }
                    i++
                }
                next != null && next in "ァィゥェォ" && c !in "ァィゥェォャュョ" -> {
                    val base = one.getValue(c)
                    val v = one.getValue(next)
                    r = when {
                        base.last() == v[0] -> base + v
                        c == 'ウ' -> "w$v"
                        base == "shi" -> "sh$v"; base == "chi" -> "ch$v"; base == "ji" -> "j$v"
                        else -> base.dropLast(1) + v
                    }
                    i++
                }
                else -> r = one.getValue(c)
            }
            if (double && r.isNotEmpty() && r[0] !in "aeiou") out.append(if (r.startsWith("ch")) 't' else r[0])
            double = false
            out.append(r)
            i++
        }
        return out.toString()
    }
}
