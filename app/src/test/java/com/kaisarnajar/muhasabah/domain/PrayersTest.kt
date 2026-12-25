package com.kaisarnajar.muhasabah.domain

import com.kaisarnajar.muhasabah.data.PrayerDay
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime

class PrayersTest {
    private val today = LocalDate.of(2026, 12, 25)
    private val timings = mapOf(
        "Fajr" to "05:22", "Sunrise" to "06:39", "Dhuhr" to "12:20", "Asr" to "15:35", "Sunset" to "18:01",
        "Maghrib" to "18:01", "Isha" to "19:17",
    )
    private val schedule = PrayerSchedule(
        listOf(today, today.plusDays(1)).map { PrayerDay(it, timings, "Asia/Kolkata").toDayTimes() },
    )

    private fun at(time: String, date: LocalDate = today): Instant = date.atTime(LocalTime.parse(time)).atZone(APP_ZONE).toInstant()

    @Test
    fun `a prayer that begins this second is current and the next one is counted down to`() {
        val now = at("15:35")
        assertEquals(Prayer.ASR, schedule.current(now))
        assertEquals(Prayer.MAGHRIB, schedule.next(now)?.prayer)
        assertEquals(Duration.ofMinutes(146), schedule.next(now)?.countdown(now))
    }

    @Test
    fun `after Isha the next prayer is tomorrow's Fajr`() {
        val next = schedule.next(at("23:59"))!!
        assertEquals(Prayer.FAJR, next.prayer)
        assertEquals(today.plusDays(1), next.at.toLocalDate())
    }

    @Test
    fun `Fajr ends at sunrise`() {
        assertEquals(Prayer.FAJR, schedule.current(at("06:38")))
        assertNull(schedule.current(at("06:39")))
        assertEquals(Prayer.FAJR, schedule.latestStarted(at("09:00"), today))
    }

    @Test
    fun `after midnight nothing of the new day has started, but Isha still goes on`() {
        val now = at("00:10", today.plusDays(1))
        assertNull(schedule.latestStarted(now, today.plusDays(1)))
        assertEquals(Prayer.ISHA, schedule.current(now))
    }

    @Test
    fun `nothing comes after the last known day`() = assertNull(schedule.next(at("20:00", today.plusDays(1))))

    @Test
    fun `Isha ends halfway between sunset and Fajr`() {
        assertEquals(LocalTime.of(23, 41), ishaEnd(schedule.day(today)!!))
    }

    @Test
    fun `days turn at midnight in India wherever the phone is`() {
        assertEquals(LocalDate.of(2026, 12, 25), Instant.parse("2026-12-25T18:29:59Z").appDate())
        assertEquals(LocalDate.of(2026, 12, 26), Instant.parse("2026-12-25T18:30:00Z").appDate())
    }
}
