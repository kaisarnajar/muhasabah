package com.kaisarnajar.muhasabah.domain

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class HijriTest {
    /** Written by the website's own code: `date|Hijri date`, with an offset after the date in the last lines. */
    @Test
    fun `agrees with the website on every day`() {
        val lines = javaClass.getResource("/hijri_from_web.txt")!!.readText().trim().lines()
        assertEquals(2437, lines.size)
        lines.forEach { line ->
            val (key, expected) = line.split('|')
            val date = LocalDate.parse(key.take(10))
            val offset = key.drop(10).ifEmpty { "0" }.toInt()
            assertEquals(key, expected, date.toHijri(offset).toString())
        }
    }
}
