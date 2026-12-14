package com.riiick.aolyrics.core

import org.json.JSONObject

data class Word(val text: String, val start: Long = -1, val end: Long = -1, val gap: Boolean = true, val back: Boolean = false, val native: String? = null)

data class Line(val start: Long, val end: Long, val words: List<Word>, val rest: Boolean = false, val side: Int = 0) {
    val text: String get() = buildString { words.forEachIndexed { i, w -> append(w.text); if (w.gap && i < words.lastIndex) append(' ') } }
    val timed: Boolean get() = words.any { it.start >= 0 }
}

private const val REST = 6_000L

object Lyrics {
    private val stamp = Regex("""\[(\d+):(\d{1,2})(?:[.:](\d{1,3}))?]""")

    fun parseLrc(text: String, duration: Long): List<Line> {
        val raw = mutableListOf<Pair<Long, String>>()
        text.lineSequence().forEach { row ->
            val stamps = stamp.findAll(row).toList()
            if (stamps.isEmpty()) return@forEach
            val words = row.substring(stamps.last().range.last + 1).trim()
            stamps.forEach { m ->
                val (min, sec, frac) = m.destructured
                raw += (min.toLong() * 60_000 + sec.toLong() * 1000 + frac.padEnd(3, '0').toLong()) to words
            }
        }
        raw.sortBy { it.first }
        return raw.mapIndexed { i, (start, words) ->
            val end = raw.getOrNull(i + 1)?.first ?: maxOf(duration, start + 5_000)
            Line(start, end, split(words))
        }.let(::withRests)
    }

    fun parseLyricsfile(text: String): List<Line> {
        class Item(var text: String = "", var start: Long = -1, var end: Long = -1)
        class Row(val item: Item, val words: MutableList<Item> = mutableListOf())
        val rows = mutableListOf<Row>()
        var inside = false
        var wordIndent = Int.MAX_VALUE
        var current: Item? = null
        for (line in text.lineSequence()) {
            if (line.isBlank()) continue
            val indent = line.indexOfFirst { it != ' ' }
            val body = line.trim()
            if (indent == 0 && !body.startsWith("-")) {
                inside = body == "lines:"
                continue
            }
            if (!inside) continue
            if (body.startsWith("- ")) {
                val item = Item()
                if (rows.isNotEmpty() && indent >= wordIndent) rows.last().words += item
                else { rows += Row(item); wordIndent = Int.MAX_VALUE }
                current = item
            }
            val pair = body.removePrefix("- ")
            val item = current ?: continue
            when {
                pair.startsWith("text:") -> item.text = pair.removePrefix("text:").removePrefix(" ")
                pair.startsWith("start_ms:") -> item.start = pair.substringAfter(':').trim().toLongOrNull() ?: -1
                pair.startsWith("end_ms:") -> item.end = pair.substringAfter(':').trim().toLongOrNull() ?: -1
                pair == "words:" -> wordIndent = indent
                pair.startsWith("words:") -> Unit
                item.start < 0 && item.text.isNotEmpty() -> item.text += " $pair"
            }
        }
        val sorted = rows.filter { it.item.start >= 0 }.sortedBy { it.item.start }
        return sorted.mapIndexed { i, row ->
            val next = sorted.getOrNull(i + 1)?.item?.start ?: (row.item.start + 5_000)
            val end = if (row.item.end > row.item.start) row.item.end else next
            val whole = unquote(row.item.text).trim()
            val words = if (row.words.size > 1) join(row.words.map { Triple(unquote(it.text), it.start, it.end) }, whole, end) else split(whole)
            Line(row.item.start, end, words)
        }.let(::withRests)
    }

    fun parsePlus(o: JSONObject, duration: Long): List<Line> {
        val all = o.optJSONArray("lyrics") ?: return emptyList()
        val rows = (0 until all.length()).map { all.getJSONObject(it) }.sortedBy { it.optLong("time") }
        return rows.mapIndexed { i, row ->
            val start = row.optLong("time")
            val pieces = row.optJSONArray("syllabus")
            val words = (0 until (pieces?.length() ?: 0)).mapNotNull { k ->
                val w = pieces!!.getJSONObject(k)
                val text = w.optString("text")
                val from = w.optLong("time")
                if (text.isBlank()) null else Word(text.trim(), from, from + w.optLong("duration").coerceAtLeast(1), text.last().isWhitespace(), w.optBoolean("isBackground"))
            }.let { l -> l.filter { !it.back } + l.filter { it.back } }
            val next = rows.getOrNull(i + 1)?.optLong("time") ?: maxOf(duration, start + 5_000)
            val stop = maxOf(start + row.optLong("duration"), words.maxOfOrNull { it.end } ?: 0)
            val side = when (row.optJSONObject("element")?.optString("singer")) { "v1" -> 1; "v2" -> 2; else -> 0 }
            Line(start, if (stop > start) stop else next, if (words.isEmpty()) split(row.optString("text")) else words, side = side)
        }.let(::withRests)
    }

    fun guess(lines: List<Line>): List<Line> = lines.mapIndexed { i, line ->
        if (line.rest || line.timed || line.words.isEmpty()) return@mapIndexed line
        val next = lines.getOrNull(i + 1)?.start ?: line.end
        val weights = line.words.mapIndexed { k, w ->
            val last = k == line.words.lastIndex
            (syllables(w.text) + 0.5f) * (if (last) 1.5f else 1f) + if (!last && w.text.any { it in ",;.?!" }) 0.5f else 0f
        }
        val span = minOf((next - line.start) * 0.95f, line.words.sumOf { syllables(it.text) } * 330f).coerceAtLeast(1f)
        var at = 0f
        val total = weights.sum()
        line.copy(words = line.words.mapIndexed { k, w ->
            val from = line.start + (at / total * span).toLong()
            at += weights[k]
            w.copy(start = from, end = line.start + (at / total * span).toLong())
        })
    }

    private val vowels = Regex("[aeiouyàáâäãåèéêëìíîïòóôöõùúûü]+")
    private val mute = Regex("(?<=[^aeiouyl])e$|es$|ed$")
    fun syllables(word: String): Int = maxOf(1, vowels.findAll(word.lowercase().trim { !it.isLetter() }.replace(mute, "")).count())

    private fun join(pieces: List<Triple<String, Long, Long>>, whole: String, end: Long): List<Word> {
        var at = 0
        val out = mutableListOf<Word>()
        pieces.forEachIndexed { i, (raw, start, stop) ->
            val text = raw.trim()
            if (text.isEmpty()) return@forEachIndexed
            val found = whole.indexOf(text, at)
            if (found >= 0) at = found + text.length
            val gap = if (found >= 0) whole.getOrNull(at)?.isWhitespace() ?: false else raw.endsWith(' ')
            val next = pieces.getOrNull(i + 1)?.second ?: end
            out += Word(text, start, if (stop > start) stop else next, gap)
        }
        return if (out.isEmpty()) split(whole) else out
    }

    private fun unquote(s: String): String = when {
        s.length >= 2 && s.first() == '\'' && s.last() == '\'' -> s.substring(1, s.length - 1).replace("''", "'")
        s.length >= 2 && s.first() == '"' && s.last() == '"' -> buildString {
            val t = s.substring(1, s.length - 1)
            var i = 0
            while (i < t.length) {
                val c = t[i]
                if (c != '\\' || i == t.lastIndex) { append(c); i++; continue }
                when (val e = t[i + 1]) {
                    'n', 't' -> { append(' '); i += 2 }
                    'u' -> { append(t.substring(i + 2, minOf(i + 6, t.length)).toIntOrNull(16)?.toChar() ?: ' '); i += 6 }
                    'x' -> { append(t.substring(i + 2, minOf(i + 4, t.length)).toIntOrNull(16)?.toChar() ?: ' '); i += 4 }
                    else -> { append(e); i += 2 }
                }
            }
        }
        else -> s
    }

    fun split(text: String): List<Word> {
        val out = mutableListOf<Word>()
        text.split(' ', ' ', '\t').filter { it.isNotEmpty() }.forEach { part ->
            if (part.none(::unspaced)) { out += Word(part); return@forEach }
            val run = StringBuilder()
            part.forEachIndexed { i, c ->
                val open = run.isNotEmpty() && !(unspaced(run.last()) || unspaced(c))
                val closing = c in "、。，．！？」』）)ー…,.!?"
                if (run.isNotEmpty() && !open && !closing) { out += Word(run.toString(), gap = false); run.clear() }
                run.append(c)
                if (i == part.lastIndex) out += Word(run.toString())
            }
        }
        return out
    }

    private fun unspaced(c: Char): Boolean = c in '぀'..'ヿ' || c in '㐀'..'鿿' || c in '฀'..'๿'

    private fun withRests(lines: List<Line>): List<Line> {
        val out = mutableListOf<Line>()
        var at = 0L
        lines.map(::under).forEach { line ->
            if (line.words.isEmpty()) return@forEach
            if (line.start - at >= REST) out += rest(at, line.start)
            else if (out.isNotEmpty() && !out.last().rest && out.last().end > line.start) out[out.lastIndex] = out.last().copy(end = line.start)
            out += line
            at = maxOf(line.end, line.start)
        }
        return out
    }

    private fun under(line: Line): Line {
        val words = line.words
        val marked = if (words.any { it.back }) words else {
            var inside = false
            val out = words.map { w ->
                val open = w.text.startsWith("(")
                if (open) inside = true
                val back = inside
                if (w.text.endsWith(")")) inside = false
                if (back || open) w.copy(back = true) else w
            }
            if (out.none { it.back }) return line
            out
        }
        val clean = marked.map { if (it.back) it.copy(text = it.text.trim('(', ')', ' '), native = it.native?.trim('(', ')', ' ')) else it }.filter { it.text.isNotEmpty() }
        if (clean.isEmpty()) return line
        return line.copy(words = clean.filter { !it.back } + clean.filter { it.back })
    }

    private fun rest(from: Long, to: Long): Line {
        val step = (to - from) / 3
        return Line(from, to, List(3) { Word("•", from + step * it, from + step * (it + 1)) }, rest = true)
    }

    fun indexAt(lines: List<Line>, position: Long): Int {
        var lo = 0
        var hi = lines.lastIndex
        while (lo <= hi) {
            val mid = (lo + hi) / 2
            if (lines[mid].start <= position) lo = mid + 1 else hi = mid - 1
        }
        return hi
    }
}
