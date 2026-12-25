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
    /** The wall the prayer windows sit in, from its top to its foot. Only [text] is readable on it. */
    val wall: Color,
    val wallDeep: Color,
    val frame: Color,
    val shutter: Color,
    val lattice: Color,
    /** The frame of a prayer with jama'at. */
    val gold: Color,
)

val LightColors = AppColors(
    isDark = false,
    background = Color(0xFFFBF4F0),
    surface = Color(0xFFFFFFFF),
    sunken = Color(0xFFF6E9E3),
    text = Color(0xFF3A1C22),
    quietText = Color(0xFF7A585F),
    line = Color(0xFFECD9D1),
    accent = Color(0xFF0E6B6B),
    accentSoft = Color(0xFFDCECEA),
    onAccent = Color(0xFFFFFFFF),
    negative = Color(0xFFB3261E),
    negativeSoft = Color(0xFFFBE3DF),
    wall = Color(0xFFEEB49C),
    wallDeep = Color(0xFFDF9A80),
    frame = Color(0xFFF3C2AD),
    shutter = Color(0xFFC47C63),
    lattice = Color(0xFFE6A58C),
    gold = Color(0xFFFFD98A),
)

val DarkColors = AppColors(
    isDark = true,
    background = Color(0xFF1C1220),
    surface = Color(0xFF261829),
    sunken = Color(0xFF352239),
    text = Color(0xFFFBEAE4),
    quietText = Color(0xFFC3A3AD),
    line = Color(0xFF3A2636),
    accent = Color(0xFF6FD0C6),
    accentSoft = Color(0xFF1E3A3C),
    onAccent = Color(0xFF0C2B2A),
    negative = Color(0xFFFF9D8F),
    negativeSoft = Color(0xFF54221F),
    wall = Color(0xFF5A2F45),
    wallDeep = Color(0xFF3C1F30),
    frame = Color(0xFF6B3D55),
    shutter = Color(0xFF2A1524),
    lattice = Color(0xFF553046),
    gold = Color(0xFFFFD98A),
)

/** The parts of a whole, such as where money went. Each is also named, never told by colour alone. */
val PartColors = listOf(0xFF2F8FD0, 0xFFE08A2C, 0xFFB5476F, 0xFF3F9A8C, 0xFF8A80C9).map(::Color)
