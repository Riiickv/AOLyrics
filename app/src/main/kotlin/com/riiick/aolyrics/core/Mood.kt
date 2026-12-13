package com.riiick.aolyrics.core

import android.graphics.Bitmap
import android.graphics.Color
import androidx.core.graphics.scale

data class Mood(val a: Int, val b: Int, val c: Int) {
    companion object {
        val Default = Mood(0xFFFF9A6B.toInt(), 0xFFFF6FA3.toInt(), 0xFF8EA2FF.toInt())

        fun of(cover: Bitmap?): Mood {
            cover ?: return Default
            val small = runCatching { cover.copy(Bitmap.Config.ARGB_8888, false).scale(32, 32) }.getOrNull() ?: return Default
            val pixels = IntArray(32 * 32).also { small.getPixels(it, 0, 32, 0, 0, 32, 32) }
            val bins = FloatArray(36)
            val sat = FloatArray(36)
            val hsv = FloatArray(3)
            var total = 0f
            pixels.forEach { p ->
                Color.colorToHSV(p, hsv)
                val weight = hsv[1] * hsv[1] * hsv[2]
                val bin = (hsv[0] / 10f).toInt().coerceIn(0, 35)
                bins[bin] += weight
                sat[bin] += weight * hsv[1]
                total += weight
            }
            if (total < 12f) return Mood(0xFFF2F2F2.toInt(), 0xFFB9BEC8.toInt(), 0xFFD9D4CC.toInt())
            fun near(i: Int) = bins[i] + 0.6f * (bins[(i + 1) % 36] + bins[(i + 35) % 36])
            fun apart(i: Int, j: Int) = kotlin.math.abs(i - j).let { minOf(it, 36 - it) }
            val first = (0..35).maxBy(::near)
            val second = (0..35).filter { apart(it, first) >= 4 }.maxBy(::near)
            val strong = near(second) > near(first) * 0.08f
            fun light(bin: Int, shift: Float = 0f): Int {
                val s = if (bins[bin] > 0) sat[bin] / bins[bin] else 0.5f
                return Color.HSVToColor(floatArrayOf((bin * 10f + 5f + shift + 360f) % 360f, (s * 0.85f).coerceIn(0.34f, 0.62f), 1f))
            }
            return if (strong) Mood(light(first), light(second), light(first, if (second > first) -16f else 16f))
            else Mood(light(first), light(first, 16f), light(first, -16f))
        }
    }
}
