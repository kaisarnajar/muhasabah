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
private fun hanken(weight: Int) = Font(
    R.font.hanken_grotesk,
    FontWeight(weight),
    variationSettings = FontVariation.Settings(FontVariation.weight(weight)),
)

private val Hanken = FontFamily(hanken(400), hanken(500), hanken(600), hanken(700))

/** For titles. It has one weight, and its zero looks like an O, so numbers are not set in it. */
private val Marcellus = FontFamily(Font(R.font.marcellus))
val ArabicFont = FontFamily(Font(R.font.scheherazade_new))

private fun style(size: Int, line: Int, weight: Int, spacing: TextUnit = 0.em) = TextStyle(
    fontFamily = Hanken,
    fontSize = size.sp,
    lineHeight = line.sp,
    fontWeight = FontWeight(weight),
    letterSpacing = spacing,
    lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None),
)

private fun carved(size: Int, line: Int) = style(size, line, 400).copy(fontFamily = Marcellus)

@Immutable
class AppType {
    val display = carved(52, 58)
    val hero = carved(38, 43)
    val title = carved(30, 36)
    val section = carved(22, 28)
    val tile = carved(15, 20)

    /** The one large number of a screen. Hanken's figures are all as wide, so a countdown never jumps. */
    val number = style(50, 58, 400, (-0.02).em)
    val figure = style(32, 40, 400, (-0.02).em)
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
