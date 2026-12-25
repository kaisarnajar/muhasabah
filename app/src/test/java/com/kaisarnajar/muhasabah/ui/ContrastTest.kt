package com.kaisarnajar.muhasabah.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.kaisarnajar.muhasabah.domain.DAY_MINUTES
import com.kaisarnajar.muhasabah.ui.sky.DayShape
import com.kaisarnajar.muhasabah.ui.sky.SkyText
import com.kaisarnajar.muhasabah.ui.sky.skyAt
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

    @Test
    fun `words on the sky are readable at every minute`() {
        for (minute in 0 until DAY_MINUTES) {
            val light = skyAt(minute.toFloat(), DayShape.Default)
            check("top at $minute", SkyText, light.top)
            check("middle at $minute", SkyText, light.middle)
        }
    }

    private fun checkTheme(name: String, c: AppColors) {
        listOf("background" to c.background, "surface" to c.surface, "sunken" to c.sunken).forEach { (place, behind) ->
            check("$name text on $place", c.text, behind)
            check("$name quiet text on $place", c.quietText, behind)
            check("$name gold text on $place", c.goldText, behind)
            check("$name positive on $place", c.positive, behind)
            check("$name negative on $place", c.negative, behind)
        }
        check("$name on gold", c.onGold, c.gold)
        check("$name gold text on soft gold", c.goldText, c.goldSoft)
        check("$name positive on its soft", c.positive, c.positiveSoft)
        check("$name negative on its soft", c.negative, c.negativeSoft)
        check("$name info on its soft", c.info, c.infoSoft)
    }

    @Test fun `light theme is readable`() = checkTheme("light", LightColors)
    @Test fun `dark theme is readable`() = checkTheme("dark", DarkColors)
}
