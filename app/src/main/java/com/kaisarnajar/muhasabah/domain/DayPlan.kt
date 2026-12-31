package com.kaisarnajar.muhasabah.domain

import java.time.LocalTime
import java.util.Locale

/** One part of the day. It starts at a minute after midnight; what comes after the next midnight is above 1440. */
data class Slot(val title: String, val time: String, val detail: String, val start: Int, val isPrayer: Boolean = false)

fun formatTime(minute: Int): String {
    val m = Math.floorMod(minute, DAY_MINUTES)
    val hour = m / 60
    return String.format(Locale.ENGLISH, "%d:%02d %s", if (hour % 12 == 0) 12 else hour % 12, m % 60, if (hour >= 12) "PM" else "AM")
}

fun formatTime(time: LocalTime): String = formatTime(time.minuteOfDay)

private const val WAKE_UP = 5 * 60
private const val MORNING_ENDS = 9 * 60 + 30
private const val LEAVE_FOR_OFFICE = 10 * 60 + 15
private const val SLEEP = 22 * 60

/** The website's fixed day, with the prayers at their real times when they are known. */
fun planDay(times: DayTimes?): List<Slot> {
    fun known(name: String) = times?.time(name)?.minuteOfDay
    fun shown(name: String) = known(name)?.let(::formatTime)

    val fajr = known("Fajr") ?: (5 * 60 + 30)
    val sunrise = known("Sunrise") ?: (6 * 60 + 30)
    val maghrib = known("Maghrib") ?: (18 * 60 + 15)
    val isha = known("Isha") ?: (19 * 60 + 30)

    return buildList {
        fun add(title: String, time: String, start: Int, detail: String = "") = add(Slot(title, time, detail, start))
        fun pray(prayer: Prayer, time: String, start: Int) = add(Slot(prayer.habit, time, "", start, isPrayer = true))

        add("Wake up", formatTime(WAKE_UP), WAKE_UP)
        pray(Prayer.FAJR, shown("Fajr") ?: "Dawn", fajr)
        add(
            "Before sunrise", "Till ${shown("Sunrise") ?: "sunrise"}", minOf(maxOf(fajr + 30, WAKE_UP + 1), sunrise),
            "Dua + Adhkar + Fajr Prayer",
        )
        add("Morning", "Till ${formatTime(MORNING_ENDS)}", sunrise, "AI Engineering + Breakfast")
        add("Get ready", formatTime(MORNING_ENDS), MORNING_ENDS)
        add("Leave for office", formatTime(LEAVE_FOR_OFFICE), LEAVE_FOR_OFFICE)
        known("Dhuhr")?.let { pray(Prayer.ZUHUR, formatTime(it), it) }
        known("Asr")?.let { pray(Prayer.ASR, formatTime(it), it) }
        pray(Prayer.MAGHRIB, shown("Maghrib") ?: "Sunset", maghrib)
        add("Evening", "Till ${shown("Isha") ?: "Isha"}", maghrib + 15, "Back home and rest")
        pray(Prayer.ISHA, shown("Isha") ?: "Night", isha)
        add("Dinner", "After Isha", isha + 20)
        add("Sleep", "10 – 10:30 PM", SLEEP)
        times?.let(::ishaEnd)?.minuteOfDay?.let { end ->
            add("Isha time ends", formatTime(end), if (end < WAKE_UP) end + DAY_MINUTES else end)
        }
    }.sortedBy { it.start }
}
