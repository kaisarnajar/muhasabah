package com.kaisarnajar.muhasabah.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.kaisarnajar.muhasabah.ui.theme.AppColors
import com.kaisarnajar.muhasabah.ui.theme.DarkColors
import com.kaisarnajar.muhasabah.ui.theme.LightColors
import org.junit.Assert.assertTrue
import org.junit.Test

class ContrastTest {
    private fun contrast(a: Color, b: Color): Float {
        val (dark, light) = listOf(a.luminance(), b.luminance()).sorted()
        return (light + 0.05f) / (dark + 0.05f)
    }

    private fun check(name: String, text: Color, behind: Color) {
        val ratio = contrast(text, behind)
        assertTrue("$name is $ratio", ratio >= 4.5f)
    }

    private fun checkTheme(name: String, c: AppColors) {
        listOf("background" to c.background, "surface" to c.surface, "sunken" to c.sunken).forEach { (place, behind) ->
            check("$name text on $place", c.text, behind)
            check("$name quiet text on $place", c.quietText, behind)
            check("$name accent on $place", c.accent, behind)
            check("$name negative on $place", c.negative, behind)
            check("$name gold on $place", c.goldText, behind)
        }
        listOf("text" to c.onDeep, "quiet text" to c.quietOnDeep, "gold" to c.goldLight).forEach { (what, color) -> check("$name $what on deep", color, c.deep) }
        check("$name on gold", c.onGold, c.gold)
        check("$name open tab", c.goldText, c.tab)
        check("$name on soft", c.onSoft, c.soft)
        check("$name on accent", c.onAccent, c.accent)
        check("$name accent on its soft", c.accent, c.accentSoft)
        check("$name negative on its soft", c.negative, c.negativeSoft)
        check("$name on done", c.onDone, c.done)
    }

    @Test fun `light theme is readable`() = checkTheme("light", LightColors)
    @Test fun `dark theme is readable`() = checkTheme("dark", DarkColors)
}
