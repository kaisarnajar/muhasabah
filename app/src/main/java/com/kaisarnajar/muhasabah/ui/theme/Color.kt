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
    /** Buttons, links and what is done. */
    val accent: Color,
    val accentSoft: Color,
    val onAccent: Color,
    val negative: Color,
    val negativeSoft: Color,
    /** A quieter fill than [accent], for what is half done, and the text on it. */
    val soft: Color,
    val onSoft: Color,
    /** The dark green of the first page, the focus timer and sign-in, with what is readable on it. */
    val deep: Color,
    val onDeep: Color,
    val quietOnDeep: Color,
    val lime: Color,
    val onLime: Color,
    val soil: Color,
    val frame: Color,
    val shutter: Color,
    val lattice: Color,
    /** The frame of a prayer with jama'at. */
    val gold: Color,
)

val LightColors = AppColors(
    isDark = false,
    background = Color(0xFFEEF6EA),
    surface = Color(0xFFFFFFFF),
    sunken = Color(0xFFDCEBD5),
    text = Color(0xFF12372A),
    quietText = Color(0xFF47685A),
    line = Color(0xFFCFE0CA),
    accent = Color(0xFF237045),
    accentSoft = Color(0xFFD9EDD2),
    onAccent = Color(0xFFFFFFFF),
    negative = Color(0xFFB3261E),
    negativeSoft = Color(0xFFFBE3DF),
    soft = Color(0xFFBFE0B5),
    onSoft = Color(0xFF12372A),
    deep = Color(0xFF12372A),
    onDeep = Color(0xFFF1F8EC),
    quietOnDeep = Color(0xFFC3DCC6),
    lime = Color(0xFFB5EC8D),
    onLime = Color(0xFF12372A),
    soil = Color(0xFF0C2A1F),
    frame = Color(0xFF1A4C3A),
    shutter = Color(0xFFBFE0B5),
    lattice = Color(0xFFA3C0A4),
    gold = Color(0xFFB5EC8D),
)

val DarkColors = AppColors(
    isDark = true,
    background = Color(0xFF0B1F17),
    surface = Color(0xFF132C21),
    sunken = Color(0xFF1B3A2C),
    text = Color(0xFFEAF5E4),
    quietText = Color(0xFFA6C3AE),
    line = Color(0xFF20402F),
    accent = Color(0xFF97DD8B),
    accentSoft = Color(0xFF1F4430),
    onAccent = Color(0xFF0B2418),
    negative = Color(0xFFFF9D8F),
    negativeSoft = Color(0xFF54221F),
    soft = Color(0xFF2F6141),
    onSoft = Color(0xFFEAF5E4),
    deep = Color(0xFF0F2E22),
    onDeep = Color(0xFFF1F8EC),
    quietOnDeep = Color(0xFFC3DCC6),
    lime = Color(0xFFB5EC8D),
    onLime = Color(0xFF12372A),
    soil = Color(0xFF081A12),
    frame = Color(0xFF1A4C3A),
    shutter = Color(0xFF2F6141),
    lattice = Color(0xFF41664F),
    gold = Color(0xFFB5EC8D),
)

/** The tree, which is the same in light and dark. */
object TreeColors {
    val moon = Color(0xFF1A4C3A)
    val bark = Color(0xFFC79B72)
    val leaves = listOf(Color(0xFF8FDC7C), Color(0xFFB5EC8D), Color(0xFF66C26B))
    val bud = Color(0xFF28634C)
    val blossom = Color(0xFFFFB3C4)
}

/** The parts of a whole, such as where money went. Each is also named, never told by colour alone. */
val PartColors = listOf(0xFF3C9A5F, 0xFFE0A02C, 0xFFD9708C, 0xFF3F8FB0, 0xFF8A80C9).map(::Color)
