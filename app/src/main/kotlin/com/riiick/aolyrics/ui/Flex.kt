@file:OptIn(androidx.compose.ui.text.ExperimentalTextApi::class)

package com.riiick.aolyrics.ui

import android.content.Context
import android.content.res.AssetManager
import android.graphics.Typeface
import android.graphics.fonts.Font
import android.graphics.fonts.FontFamily
import android.text.TextPaint
import android.util.LruCache
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontSynthesis
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.riiick.aolyrics.core.LineStyle
import kotlin.math.roundToInt
import androidx.compose.ui.text.font.Font as ComposeFont
import androidx.compose.ui.text.font.FontFamily as ComposeFamily

private const val FILE = "flex.ttf"

object Flex {
    private lateinit var assets: AssetManager
    private val base: Typeface by lazy {
        Typeface.CustomFallbackBuilder(FontFamily.Builder(Font.Builder(assets, FILE).build()).build()).setSystemFallback("sans-serif").build()
    }

    private val paints = LruCache<Long, TextPaint>(320)
    private val families = HashMap<Long, ComposeFamily>()

    fun open(context: Context) { assets = context.assets }

    fun paint(optical: Float, weight: Float, width: Float, round: Float, slant: Float): TextPaint {
        val o = (optical / 2).roundToInt().coerceIn(3, 72) * 2
        val w = (weight / 12).roundToInt().coerceIn(1, 83) * 12
        val d = width.roundToInt().coerceIn(25, 151)
        val r = (round / 5).roundToInt().coerceIn(0, 20) * 5
        val s = slant.roundToInt().coerceIn(-10, 0)
        val key = ((((o.toLong() * 1024 + w) * 256 + d) * 128) + r) * 16 - s
        return paints.get(key) ?: TextPaint(TextPaint.ANTI_ALIAS_FLAG or TextPaint.SUBPIXEL_TEXT_FLAG).also {
            it.typeface = base
            it.fontVariationSettings = "'opsz' $o, 'wght' $w, 'wdth' $d, 'ROND' $r, 'slnt' $s"
            paints.put(key, it)
        }
    }

    fun paint(s: LineStyle) = paint(s.size, s.weight, s.width, s.round, s.slant)

    private fun family(optical: Int, weight: Int, width: Int, round: Int): ComposeFamily =
        families.getOrPut(((optical * 2000L + weight) * 200 + width) * 200 + round) {
            ComposeFamily(
                ComposeFont(
                    FILE, assets, FontWeight(weight),
                    variationSettings = FontVariation.Settings(
                        FontVariation.Setting("opsz", optical.toFloat()), FontVariation.Setting("wght", weight.toFloat()),
                        FontVariation.Setting("wdth", width.toFloat()), FontVariation.Setting("ROND", round.toFloat()),
                    ),
                ),
            )
        }

    fun text(size: Int, weight: Int, color: Color, width: Int = 100, round: Int = 100) = TextStyle(
        color = color,
        fontSize = size.sp,
        fontFamily = family(size.coerceIn(6, 144), weight, width, round),
        fontFeatureSettings = "'tnum' 1",
        fontSynthesis = FontSynthesis.None,
        letterSpacing = if (size >= 28) (-0.02).em else 0.em,
    )
}
