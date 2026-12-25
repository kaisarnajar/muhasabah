package com.kaisarnajar.muhasabah.domain

import java.time.LocalDate
import java.time.chrono.HijrahDate
import java.time.temporal.ChronoField

/** Month names as the website spells them. */
val ISLAMIC_MONTHS = listOf(
    "Muharram", "Safar", "Rabi' al-Awwal", "Rabi' al-Thani", "Jumada al-Awwal", "Jumada al-Thani",
    "Rajab", "Sha'ban", "Ramadan", "Shawwal", "Dhu al-Qi'dah", "Dhu al-Hijjah",
)

data class HijriDate(val day: Int, val month: Int, val year: Int) {
    val monthName: String get() = ISLAMIC_MONTHS[month - 1]
    override fun toString() = "$day $monthName $year AH"
}

/** The Umm al-Qura date, moved by the user's own offset to match the local moon sighting. */
fun LocalDate.toHijri(offsetDays: Int = 0): HijriDate {
    val date = HijrahDate.from(plusDays(offsetDays.toLong()))
    return HijriDate(date.get(ChronoField.DAY_OF_MONTH), date.get(ChronoField.MONTH_OF_YEAR), date.get(ChronoField.YEAR))
}
