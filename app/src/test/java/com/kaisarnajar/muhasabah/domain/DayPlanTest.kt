package com.kaisarnajar.muhasabah.domain

import java.time.LocalDate
import java.time.LocalTime
import org.junit.Assert.assertEquals
import org.junit.Test

class DayPlanTest {
    private fun day(vararg times: Pair<String, String>) =
        DayTimes(LocalDate.of(2026, 12, 31), APP_ZONE, times.associate { (name, time) -> name to LocalTime.parse(time) })

    @Test
    fun `the day is in order, with the prayers at their times`() {
        val slots = planDay(day("Fajr" to "05:22", "Sunrise" to "06:50", "Dhuhr" to "12:20", "Asr" to "15:35", "Sunset" to "18:01", "Maghrib" to "18:01", "Isha" to "19:17"))
        assertEquals(
            listOf(
                "5:00 AM, Wake up", "5:22 AM, Fajr", "Till 6:50 AM, Before sunrise, Dua + Adhkar + Fajr Prayer",
                "Till 9:30 AM, Morning, AI Engineering + Breakfast", "9:30 AM, Get ready", "10:15 AM, Leave for office",
                "12:20 PM, Zuhur", "3:35 PM, Asr", "6:01 PM, Maghrib", "Till 7:17 PM, Evening, Back home and rest",
                "7:17 PM, Isha", "After Isha, Dinner", "10 – 10:30 PM, Sleep", "11:41 PM, Isha time ends",
            ),
            slots.map { slot -> listOf(slot.time, slot.title, slot.detail).filter { it.isNotEmpty() }.joinToString(", ") },
        )
    }

    @Test
    fun `the end of Isha after midnight stays at the end of the day`() {
        val slots = planDay(day("Fajr" to "04:35", "Sunrise" to "05:53", "Sunset" to "20:00", "Maghrib" to "20:00", "Isha" to "21:30"))
        assertEquals("Fajr", slots.first().title)
        assertEquals("Isha time ends" to 1457, slots.last().let { it.title to it.start })
    }

    @Test
    fun `the day is planned without prayer times`() {
        val titles = planDay(null).map { it.title }
        assertEquals(listOf("Maghrib", "Evening", "Isha", "Dinner", "Sleep"), titles.takeLast(5))
    }
}
