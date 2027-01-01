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

private val Poppins = FontFamily(
    Font(R.font.poppins_regular, FontWeight.Normal),
    Font(R.font.poppins_medium, FontWeight.Medium),
    Font(R.font.poppins_semibold, FontWeight.SemiBold),
    Font(R.font.poppins_bold, FontWeight.Bold),
)

@OptIn(ExperimentalTextApi::class)
private val SourceSerif = FontFamily(
    Font(R.font.source_serif_4, FontWeight.SemiBold, variationSettings = FontVariation.Settings(FontVariation.weight(600))),
)
val ArabicFont = FontFamily(Font(R.font.indopak_nastaleeq))

private fun style(size: Int, line: Int, weight: Int, spacing: TextUnit = 0.em) = TextStyle(
    fontFamily = Poppins,
    fontSize = size.sp,
    lineHeight = line.sp,
    fontWeight = FontWeight(weight),
    letterSpacing = spacing,
    lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None),
)

private fun serif(size: Int, line: Int, spacing: TextUnit = (-0.02).em) = style(size, line, 600, spacing).copy(fontFamily = SourceSerif)

@Immutable
class AppType {
    val display = serif(42, 48)
    val hero = serif(38, 43)
    val title = serif(28, 34)
    val section = serif(21, 27)
    val tile = serif(13, 20, 0.em)

    /** Poppins has figures of different widths, which would make a countdown jump. */
    val clock = serif(54, 60)
    val number = style(44, 52, 600, (-0.02).em)
    val figure = style(28, 36, 600, (-0.02).em)
    val heading = style(16, 23, 600)
    val amount = style(15, 22, 600)
    val quote = serif(17, 27, 0.em)
    val body = style(15, 23, 400)
    val label = style(13, 19, 500)
    val kicker = style(12, 16, 600, 0.14.em)
    val caption = style(12, 16, 500)
    val arabic = TextStyle(
        fontFamily = ArabicFont,
        fontSize = 27.sp,
        lineHeight = 58.sp,
        textDirection = TextDirection.Rtl,
    )
}
