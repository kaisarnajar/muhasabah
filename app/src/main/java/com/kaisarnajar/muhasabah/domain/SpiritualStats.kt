package com.kaisarnajar.muhasabah.domain

import com.kaisarnajar.muhasabah.data.AppJson
import com.kaisarnajar.muhasabah.data.SpiritualHistoryDay
import com.kaisarnajar.muhasabah.data.Surah
import kotlinx.serialization.Serializable
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.roundToInt

/** The day's memorization as the website saves it. Older days may hold free text instead. */
@Serializable
data class Memorization(val surahNumber: Int, val fromVerse: Int, val toVerse: Int) {
    val verses: Int get() = (toVerse - fromVerse + 1).coerceAtLeast(0)
    fun label(surahs: List<Surah>): String {
        val name = surahs.find { it.number == surahNumber }?.englishName
        return "Surah ${name ?: ""} ($surahNumber), Verses $fromVerse - $toVerse".replace("  ", " ")
    }

    companion object {
        fun parse(text: String?): Memorization? =
            text?.takeIf { it.isNotBlank() }?.let { runCatching { AppJson.decodeFromString(serializer(), it) }.getOrNull() }
    }
}

fun quranText(saved: String?, surahs: List<Surah>): String? =
    saved?.takeIf { it.isNotBlank() }?.let { Memorization.parse(it)?.label(surahs) ?: it }

const val TAHAJJUD = "Tahajjud"
val COUNTED_PRAYERS = Prayer.entries.map { it.habit } + TAHAJJUD

/** [total] is the number of days that have passed in the period. */
data class PrayerCount(val prayer: String, val completed: Int, val jamaat: Int, val total: Int) {
    val percent: Int get() = if (total > 0) (completed * 100f / total).roundToInt() else 0
}

fun SpiritualHistoryDay.status(prayer: String): PrayerStatus {
    val habit = habits.find { it.name == prayer } ?: return PrayerStatus.NONE
    return when {
        !habit.isCompleted -> PrayerStatus.NONE
        habit.prayedWithJamaat -> PrayerStatus.JAMAAT
        else -> PrayerStatus.INDIVIDUAL
    }
}

val SpiritualHistoryDay.prayers: Int get() = Prayer.entries.count { status(it.habit) != PrayerStatus.NONE }

/** How often each prayer was prayed. An open start counts from the first day on record. */
fun prayerCounts(history: List<SpiritualHistoryDay>, range: DateRange, today: LocalDate): List<PrayerCount> {
    val days = history.filter { it.date in range && it.date <= today }
    val start = range.from ?: days.minOfOrNull { it.date } ?: today
    val end = minOf(range.to ?: today, today)
    val total = (ChronoUnit.DAYS.between(start, end).toInt() + 1).coerceAtLeast(1)
    return COUNTED_PRAYERS.map { prayer ->
        val statuses = days.map { it.status(prayer) }
        PrayerCount(
            prayer,
            completed = statuses.count { it != PrayerStatus.NONE }.coerceAtMost(total),
            jamaat = statuses.count { it == PrayerStatus.JAMAAT },
            total = total,
        )
    }
}

data class QuranCount(val days: Int, val verses: Int, val surahs: Int)

fun quranCount(history: List<SpiritualHistoryDay>): QuranCount {
    val all = history.mapNotNull { Memorization.parse(it.quranMemorization) }
    return QuranCount(all.size, all.sumOf { it.verses }, all.distinctBy { it.surahNumber }.size)
}
