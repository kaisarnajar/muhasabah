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
    val outline: Color,
    /** Links, ticks and what is done. */
    val accent: Color,
    val accentSoft: Color,
    val onAccent: Color,
    val negative: Color,
    val negativeSoft: Color,
    /** Prayed alone. */
    val soft: Color,
    val onSoft: Color,
    /** Prayed with jama'at. */
    val done: Color,
    val onDone: Color,
    /** Gold that is readable on the page, for small headings and icons. */
    val goldText: Color,
    val tab: Color,
) {
    /** The emerald of the menu and the head of every screen, and its gold, the same in light and dark. */
    val deep = Color(0xFF0A4936)
    val deepStart = Color(0xFF073D2D)
    val deepEnd = Color(0xFF042A1F)
    val deepRaised = Color(0xFF0F5A43)
    val onDeep = Color(0xFFFFFDF8)
    val quietOnDeep = Color(0xFFD3E0D8)
    val gold = Color(0xFFD8AE45)
    val goldLight = Color(0xFFE7C76A)
    val onGold = Color(0xFF073D2D)
}

val LightColors = AppColors(
    isDark = false,
    background = Color(0xFFF7F4EC),
    surface = Color(0xFFFFFDF8),
    sunken = Color(0xFFF1EAD8),
    text = Color(0xFF18251F),
    quietText = Color(0xFF59665F),
    line = Color(0xFFE2DAC6),
    outline = Color(0xFFBFB491),
    accent = Color(0xFF0A4936),
    accentSoft = Color(0xFFDCE9DF),
    onAccent = Color(0xFFFFFDF8),
    negative = Color(0xFFB3261E),
    negativeSoft = Color(0xFFFBE3DF),
    soft = Color(0xFFB7D9C8),
    onSoft = Color(0xFF073D2D),
    done = Color(0xFF0A4936),
    onDone = Color(0xFFFFFFFF),
    goldText = Color(0xFF765508),
    tab = Color(0xFFF1EAD8),
)

val DarkColors = AppColors(
    isDark = true,
    background = Color(0xFF0D1713),
    surface = Color(0xFF14221B),
    sunken = Color(0xFF24382E),
    text = Color(0xFFEDF3EE),
    quietText = Color(0xFFAAB8B0),
    line = Color(0xFF30463A),
    outline = Color(0xFF567062),
    accent = Color(0xFFB7D9C8),
    accentSoft = Color(0xFF24382E),
    onAccent = Color(0xFF073D2D),
    negative = Color(0xFFFF9D8F),
    negativeSoft = Color(0xFF54221F),
    soft = Color(0xFF30463A),
    onSoft = Color(0xFFEDF3EE),
    done = Color(0xFF11634B),
    onDone = Color(0xFFFFFFFF),
    goldText = Color(0xFFE2BD58),
    tab = Color(0xFF3A3417),
)

/** [AppColors.soft] as a small mark straight on the page, where it has to stand out by itself. */
val AppColors.halfDone: Color get() = if (isDark) Color(0xFF4F8A6E) else Color(0xFF7DB398)

/** The parts of a whole, such as where money went. Each is also named, never told by colour alone. */
val PartColors = listOf(0xFF2E8B67, 0xFFD8AE45, 0xFFB5654A, 0xFF4F8FA8, 0xFF8C7BB5).map(::Color)
