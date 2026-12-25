package com.kaisarnajar.muhasabah.domain

import com.kaisarnajar.muhasabah.data.Timetable
import java.time.LocalTime
import java.util.Locale

enum class SlotKind { PRAYER, WAKE, SUNRISE, GYM, STUDY, OFFICE, HOME, EVENING, ISHA_END, NIGHT, SLEEP }

/** One part of the day. Times are minutes after midnight. */
data class Slot(val kind: SlotKind, val title: String, val time: String, val detail: String, val start: Int, val end: Int)

fun formatTime(minute: Int): String {
    val m = Math.floorMod(minute, DAY_MINUTES)
    val hour = m / 60
    return String.format(Locale.ENGLISH, "%d:%02d %s", if (hour % 12 == 0) 12 else hour % 12, m % 60, if (hour >= 12) "PM" else "AM")
}

fun formatTime(time: LocalTime): String = formatTime(time.minuteOfDay)

private fun minutes(text: String): Int =
    runCatching { LocalTime.parse(text.take(5)).minuteOfDay }.getOrDefault(0)

/** The website's routine for the day, built from the timetable and the prayer times when they are known. */
fun planDay(table: Timetable, times: DayTimes?): List<Slot> {
    fun known(name: String) = times?.time(name)?.minuteOfDay
    fun shown(name: String) = known(name)?.let(::formatTime)

    val gym = table.gymPreference
    val wake = minutes(table.wakeUpTime)
    val leave = minutes(table.officeDeparture)
    val back = minutes(table.officeReturn)
    val sleep = minutes(table.sleepTime)
    val fajr = known("Fajr") ?: (wake + 45)
    val sunrise = known("Sunrise") ?: (leave - 90)
    val maghrib = known("Maghrib") ?: (back + 60)
    val isha = known("Isha") ?: (back + 180)

    return buildList {
        fun add(kind: SlotKind, title: String, time: String, detail: String, start: Int, end: Int) =
            add(Slot(kind, title, time, detail, start, end))

        val tillSunrise = shown("Sunrise")?.let { "Till Sunrise ($it)" } ?: "Sunrise Routine"
        if (fajr < wake) {
            add(SlotKind.PRAYER, "Fajr Prayer", shown("Fajr") ?: "Fajr", "Praying Fajr at dawn", fajr, minOf(fajr + 30, wake))
            add(
                SlotKind.WAKE, "Wake Up", formatTime(wake), "Wake up and prepare for the day",
                wake, if (wake < sunrise) sunrise else wake + 30,
            )
            if (wake < sunrise) {
                add(SlotKind.SUNRISE, "Till Sunrise", tillSunrise, table.tillSunrise, maxOf(wake, sunrise - 15), sunrise)
            }
        } else {
            add(SlotKind.WAKE, "Wake Up", formatTime(wake), "Wake up and prepare for Fajr", wake, fajr)
            add(
                SlotKind.PRAYER, "Fajr Prayer", shown("Fajr") ?: "Fajr", "Praying Fajr and early morning adhkar",
                fajr, minOf(fajr + 30, sunrise),
            )
            add(SlotKind.SUNRISE, "Till Sunrise", tillSunrise, table.tillSunrise, minOf(fajr + 30, sunrise), sunrise)
        }

        if (gym == "AFTER_FAJR") {
            add(
                SlotKind.GYM, "Gym (At Sunrise)", shown("Sunrise")?.let { "Sunrise ($it)" } ?: "At Sunrise",
                "Morning workout at sunrise for 1 hour", sunrise, sunrise + 60,
            )
        }
        add(
            SlotKind.STUDY, "Morning Routine", "${shown("Sunrise") ?: "Sunrise"} – ${formatTime(leave)}", table.sunriseTillOffice,
            if (gym == "AFTER_FAJR") sunrise + 60 else sunrise, if (gym == "BEFORE_OFFICE") leave - 60 else leave,
        )
        if (gym == "BEFORE_OFFICE") {
            add(
                SlotKind.GYM, "Gym (Before Office)", "1 hr before office", "Morning workout before heading to office",
                leave - 60, leave,
            )
        }
        add(
            SlotKind.OFFICE, "Office", "${formatTime(leave)} – ${formatTime(back)}", "Professional work commitments",
            leave, back,
        )
        add(SlotKind.HOME, "Back Home", formatTime(back), "Arrived back home", back, maghrib)
        if (times != null) {
            val zuhur = known("Dhuhr") ?: (leave + 180)
            val asr = known("Asr") ?: (back - 90)
            add(SlotKind.PRAYER, "Zuhur Prayer", formatTime(zuhur), "Midday prayer — break from work", zuhur, zuhur + 20)
            add(SlotKind.PRAYER, "Asr Prayer", formatTime(asr), "Afternoon prayer — pause & reflect", asr, asr + 20)
        }
        if (gym == "MAGHRIB_TO_ISHA") {
            add(
                SlotKind.GYM, "Gym (Maghrib–Isha)", "Between prayers", "Evening workout between Maghrib and Isha",
                maghrib, maghrib + 60,
            )
        }
        add(
            SlotKind.PRAYER, "Maghrib Prayer", shown("Maghrib") ?: "Maghrib", "Sunset prayer — gratitude for the day",
            maghrib, maghrib + 15,
        )
        add(
            SlotKind.EVENING, "Maghrib–Isha",
            if (times != null && known("Maghrib") != null && known("Isha") != null) "${shown("Maghrib")} – ${shown("Isha")}" else "Maghrib",
            table.maghribToIsha, if (gym == "MAGHRIB_TO_ISHA") maghrib + 60 else maghrib + 15, isha,
        )
        add(
            SlotKind.PRAYER, "Isha Prayer", shown("Isha") ?: "Isha", "Night prayer — close the day with worship",
            isha, isha + 20,
        )
        times?.let(::ishaEnd)?.minuteOfDay?.let { end ->
            add(
                SlotKind.ISHA_END, "Isha End Time", formatTime(end), "End of Isha time (Exact half of Sunset to Fajr)",
                end - 10, end + 10,
            )
        }
        if (gym == "AFTER_ISHA") {
            add(
                SlotKind.GYM, "Gym (After Isha)", "After Isha", "Evening workout after Isha prayer",
                isha + 20, minOf(isha + 80, sleep),
            )
        }
        val night = when {
            shown("Isha") == null -> "Night"
            gym == "AFTER_ISHA" -> "Post-workout – Sleep"
            else -> "${shown("Isha")} – Sleep"
        }
        add(
            SlotKind.NIGHT, "Night Routine", night, table.ishaTillSleep,
            if (gym == "AFTER_ISHA") minOf(isha + 80, sleep) else isha + 20, sleep,
        )
        add(SlotKind.SLEEP, "Sleep", formatTime(sleep), "Rest & recovery", sleep, sleep + 30)
    }
}

data class NowNext(val now: Slot?, val next: Slot?)

fun List<Slot>.nowAndNext(minute: Int) = NowNext(
    now = firstOrNull { minute >= it.start && minute < it.end },
    next = filter { it.start > minute && it.end > it.start }.minByOrNull { it.start },
)
