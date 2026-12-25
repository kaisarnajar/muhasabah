package com.kaisarnajar.muhasabah.system

import com.kaisarnajar.muhasabah.data.PrayerDay
import com.kaisarnajar.muhasabah.domain.APP_ZONE
import com.kaisarnajar.muhasabah.domain.Prayer
import com.kaisarnajar.muhasabah.domain.PrayerSchedule
import com.kaisarnajar.muhasabah.domain.toDayTimes
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime

class NextAlarmTest {
    private val today = LocalDate.of(2026, 12, 25)
    private val timings = mapOf(
        "Fajr" to "05:22", "Sunrise" to "06:39", "Dhuhr" to "12:20", "Asr" to "15:35", "Sunset" to "18:01", "Maghrib" to "18:01", "Isha" to "19:17",
    )
    private val schedule = PrayerSchedule(listOf(today, today.plusDays(1)).map { PrayerDay(it, timings, "Asia/Kolkata").toDayTimes() })
    private fun at(time: String, date: LocalDate = today): Instant = date.atTime(LocalTime.parse(time)).atZone(APP_ZONE).toInstant()

    @Test
    fun `only chosen prayers wake the phone`() {
        assertEquals(NextAlarm(at("19:17"), Prayer.ISHA, true), nextAlarm(schedule, at("13:00"), setOf(Prayer.ISHA), widget = false))
        assertEquals(NextAlarm(at("05:22", today.plusDays(1)), Prayer.FAJR, true), nextAlarm(schedule, at("13:00"), setOf(Prayer.FAJR), widget = false))
        assertNull(nextAlarm(schedule, at("13:00"), emptySet(), widget = false))
    }

    @Test
    fun `an alarm that has just gone off is not set again`() =
        assertEquals(at("15:35", today.plusDays(1)), nextAlarm(schedule, at("15:35"), setOf(Prayer.ASR), widget = false)?.at)

    @Test
    fun `the widget wakes at every prayer without announcing it, and at midnight`() {
        assertEquals(NextAlarm(at("15:35"), Prayer.ASR, false), nextAlarm(schedule, at("13:00"), setOf(Prayer.ISHA), widget = true))
        assertEquals(NextAlarm(at("00:00", today.plusDays(1)), null, false), nextAlarm(schedule, at("20:00"), emptySet(), widget = true))
    }

    @Test
    fun `without prayer times there is nothing to announce`() =
        assertNull(nextAlarm(PrayerSchedule(emptyList()), at("13:00"), setOf(Prayer.ASR), widget = false))
}
