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
private fun jakarta(weight: Int) = Font(
    R.font.plus_jakarta_sans,
    FontWeight(weight),
    variationSettings = FontVariation.Settings(FontVariation.weight(weight)),
)

val Jakarta = FontFamily(jakarta(400), jakarta(500), jakarta(600), jakarta(700), jakarta(800))
val ArabicFont = FontFamily(Font(R.font.scheherazade_new))

private fun style(size: Int, line: Int, weight: Int, spacing: TextUnit = 0.em) = TextStyle(
    fontFamily = Jakarta,
    fontSize = size.sp,
    lineHeight = line.sp,
    fontWeight = FontWeight(weight),
    letterSpacing = spacing,
    // Figures of equal width everywhere, so times and amounts line up and never jump.
    fontFeatureSettings = "tnum",
    lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None),
)

@Immutable
class AppType {
    val display = style(48, 52, 600, (-0.03).em)
    val figure = style(32, 38, 600, (-0.02).em)
    val title = style(24, 30, 700, (-0.015).em)
    val heading = style(17, 24, 700, (-0.005).em)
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
