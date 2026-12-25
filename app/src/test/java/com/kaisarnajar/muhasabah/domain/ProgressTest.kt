package com.kaisarnajar.muhasabah.domain

import com.kaisarnajar.muhasabah.data.HistoryHabit
import com.kaisarnajar.muhasabah.data.RelapseLog
import com.kaisarnajar.muhasabah.data.SpiritualHistoryDay
import com.kaisarnajar.muhasabah.data.Task
import com.kaisarnajar.muhasabah.data.WeekMark
import com.kaisarnajar.muhasabah.data.WeekendTask
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.Instant
import java.time.LocalDate

/** Prayer statistics, streaks and tasks. */
class ProgressTest {
    private val today = LocalDate.of(2026, 12, 25)

    private fun prayed(date: LocalDate, vararg prayers: Pair<String, Boolean>, quran: String? = null) =
        SpiritualHistoryDay(date, prayers.size, 5, quran, null, null, prayers.map { (name, jamaat) -> HistoryHabit(name, true, jamaat) })

    @Test
    fun `prayers are counted over the days that have passed`() {
        val history = listOf(
            prayed(today, "Fajr" to true), prayed(today.minusDays(1), "Fajr" to false), prayed(today.minusDays(40), "Fajr" to true),
            prayed(today.plusDays(1), "Fajr" to true),
        )
        val fajr = prayerCounts(history, Period.WEEK.range(today), today).first { it.prayer == "Fajr" }
        assertEquals(PrayerCount("Fajr", completed = 2, jamaat = 1, total = 5), fajr)
        assertEquals(40, fajr.percent)
    }

    @Test
    fun `all time counts from the first recorded day`() {
        val counts = prayerCounts(listOf(prayed(today.minusDays(9), "Isha" to false)), DateRange(), today)
        assertEquals(10, counts.first { it.prayer == "Isha" }.total)
        assertEquals(0, prayerCounts(emptyList(), DateRange(), today).first().percent)
    }

    @Test
    fun `memorized verses are counted, and old free text is shown as it is`() {
        val saved = """{"surahNumber":2,"fromVerse":1,"toVerse":5}"""
        val history = listOf(prayed(today, quran = saved), prayed(today.minusDays(1), quran = saved), prayed(today.minusDays(2), quran = "some verses"))
        assertEquals(QuranCount(days = 2, verses = 10, surahs = 1), quranCount(history))
        assertEquals("some verses", quranText("some verses", emptyList()))
    }

    @Test
    fun `a streak is whole days since the latest log`() {
        val now = Instant.parse("2026-12-25T06:00:00Z")
        fun log(at: String) = RelapseLog(1, Instant.parse(at), null, now)
        assertNull(streakDays(emptyList(), now))
        assertEquals(1, streakDays(listOf(log("2026-12-24T06:00:00Z"), log("2026-01-01T00:00:00Z")), now))
        assertEquals(0, streakDays(listOf(log("2026-12-24T06:00:01Z")), now))
        assertEquals(0, streakDays(listOf(log("2026-12-26T06:00:00Z")), now))
    }

    @Test
    fun `a past weekend without a mark is not done, this one is open`() {
        val task = WeekendTask(1, "Clean", 0, listOf(WeekMark(LocalDate.of(2026, 12, 7), "DONE")))
        assertEquals(WeekStatus.DONE, task.status(LocalDate.of(2026, 12, 7), today))
        assertEquals(WeekStatus.UNDONE, task.status(LocalDate.of(2026, 12, 14), today))
        assertEquals(WeekStatus.UNMARKED, task.status(LocalDate.of(2026, 12, 21), today))
    }

    @Test
    fun `tomorrow is not yet upcoming, the day after is`() {
        fun task(id: Int, days: Long) = Task(id, "t", false, today.plusDays(days), "TODAY", Instant.EPOCH)
        assertEquals(listOf(2), listOf(task(1, 1), task(2, 2)).flexible(today).upcoming.map { it.id })
    }
}
