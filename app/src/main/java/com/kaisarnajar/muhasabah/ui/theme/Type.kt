package com.kaisarnajar.muhasabah.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.kaisarnajar.muhasabah.R

@OptIn(ExperimentalTextApi::class)
private fun figtree(weight: Int) = Font(
    R.font.figtree,
    FontWeight(weight),
    variationSettings = FontVariation.Settings(FontVariation.weight(weight)),
)

private val Figtree = FontFamily(figtree(400), figtree(500), figtree(600), figtree(700))

/** For titles. It has one weight, and its figures don't line up, so amounts are not set in it. */
private val YoungSerif = FontFamily(Font(R.font.young_serif))
val ArabicFont = FontFamily(Font(R.font.scheherazade_new))

private fun style(size: Int, line: Int, weight: Int, spacing: TextUnit = 0.em) = TextStyle(
    fontFamily = Figtree,
    fontSize = size.sp,
    lineHeight = line.sp,
    fontWeight = FontWeight(weight),
    letterSpacing = spacing,
    fontFeatureSettings = "tnum",
    lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None),
)

private fun serif(size: Int, line: Int) = style(size, line, 400).copy(fontFamily = YoungSerif, fontFeatureSettings = null)

@Immutable
class AppType {
    val display = serif(42, 50)
    val hero = serif(35, 42)
    val title = serif(27, 34)
    val section = serif(20, 27)
    val tile = serif(13, 20)

    /** The one large number of a screen. Its figures are all as wide, so a countdown never jumps. */
    val number = style(48, 56, 700, (-0.02).em)
    val figure = style(32, 40, 700, (-0.02).em)
    val heading = style(16, 23, 700)
    val amount = style(16, 23, 700)
    val body = style(15, 22, 500)
    val label = style(13, 18, 600)
    val caption = style(12, 16, 500, 0.005.em)
    val arabic = TextStyle(
        fontFamily = ArabicFont,
        fontSize = 26.sp,
        lineHeight = 52.sp,
        textDirection = TextDirection.Rtl,
    )
}
