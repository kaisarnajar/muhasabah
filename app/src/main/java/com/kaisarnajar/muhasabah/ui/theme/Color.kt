package com.kaisarnajar.muhasabah.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

@Immutable
data class AppColors(
    val isDark: Boolean,
    val background: Color,
    val surface: Color,
    val sunken: Color,
    val text: Color,
    val quietText: Color,
    val line: Color,
    /** For fills and marks. Too light for text on paper: use [goldText] there. */
    val gold: Color,
    val goldText: Color,
    val goldSoft: Color,
    val onGold: Color,
    val positive: Color,
    val positiveSoft: Color,
    val negative: Color,
    val negativeSoft: Color,
    val info: Color,
    val infoSoft: Color,
)

val LightColors = AppColors(
    isDark = false,
    background = Color(0xFFF7F5F0),
    surface = Color(0xFFFFFFFF),
    sunken = Color(0xFFEEEAE0),
    text = Color(0xFF141B2B),
    quietText = Color(0xFF5A6173),
    line = Color(0xFFE1DCD0),
    gold = Color(0xFFBF9129),
    goldText = Color(0xFF7F5C10),
    goldSoft = Color(0xFFF6EBCF),
    onGold = Color(0xFF14100A),
    positive = Color(0xFF2C7254),
    positiveSoft = Color(0xFFE0EFE7),
    negative = Color(0xFFA8472F),
    negativeSoft = Color(0xFFF8E6E0),
    info = Color(0xFF38598A),
    infoSoft = Color(0xFFE3EAF5),
)

val DarkColors = AppColors(
    isDark = true,
    background = Color(0xFF090D16),
    surface = Color(0xFF121829),
    sunken = Color(0xFF1B2336),
    text = Color(0xFFEDEAE2),
    quietText = Color(0xFFA0A8B9),
    line = Color(0xFF273047),
    gold = Color(0xFFD4A737),
    goldText = Color(0xFFE2BC5E),
    goldSoft = Color(0xFF2B2513),
    onGold = Color(0xFF14100A),
    positive = Color(0xFF86CBA8),
    positiveSoft = Color(0xFF132A25),
    negative = Color(0xFFECA28C),
    negativeSoft = Color(0xFF32201F),
    info = Color(0xFF9DBBE3),
    infoSoft = Color(0xFF18253D),
)
