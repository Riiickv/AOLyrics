package com.riiick.aolyrics.core

import java.text.BreakIterator

class Letters(val text: List<String>, val begins: FloatArray, val weight: FloatArray) {
    companion object {
        private const val VOWELS = "aeiouàáâäãåæèéêëìíîïòóôöõøœùúûüāēīōūǎěǐǒǔǖǘǚǜаеёиоуыэюяіїєαεηιουωάέήίόύώ"

        private fun joins(c: Char) = c in '\u0590'..'\u0FFF' || c in '\u1780'..'\u18AF' || c in '\uFB1D'..'\uFDFF' || c in '\uFE70'..'\uFEFC'

        fun of(word: String, ms: Long): Letters {
            if (word.any(::joins)) return Letters(listOf(word), floatArrayOf(0f, 1f), floatArrayOf(1f))
            val cut = BreakIterator.getCharacterInstance().apply { setText(word) }
            val text = ArrayList<String>()
            var from = cut.first()
            while (true) { val to = cut.next(); if (to == BreakIterator.DONE) break; text += word.substring(from, to); from = to }
            if (text.isEmpty()) return Letters(listOf(word), floatArrayOf(0f, 1f), floatArrayOf(1f))
            fun sings(s: String) = s.first().lowercaseChar() in VOWELS
            val open = BooleanArray(text.size) { sings(text[it]) }
            if (open.none { it }) text.forEachIndexed { i, s -> if (s.equals("y", true)) open[i] = true }
            if (text.size > 2 && text.last().equals("e", true) && !open[text.size - 2] && open.count { it } > 1) open[text.lastIndex] = false
            val any = open.any { it }
            val long = 1f + (ms / 260f).coerceAtMost(6f)
            val share = FloatArray(text.size) { if (!text[it].first().isLetterOrDigit()) 0.4f else if (open[it]) long else 1f }
            val all = share.sum()
            val begins = FloatArray(text.size + 1)
            for (i in text.indices) begins[i + 1] = begins[i] + share[i] / all
            return Letters(text, begins, FloatArray(text.size) { if (!any || open[it]) 1f else 0.42f })
        }

        fun held(ms: Long): Float { val t = ((ms - 280f) / 1_500f).coerceIn(0f, 1f); return t * t * (3 - 2 * t) }
    }
}
