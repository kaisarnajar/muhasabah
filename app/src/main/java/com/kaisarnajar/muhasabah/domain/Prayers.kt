package com.kaisarnajar.muhasabah.domain

import com.kaisarnajar.muhasabah.data.HabitStatus
import com.kaisarnajar.muhasabah.data.PrayerDay
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

/** The five prayers. [habit] is the name on the website, [timing] the one of the prayer time service. */
enum class Prayer(val habit: String, val timing: String) {
    FAJR("Fajr", "Fajr"),
    ZUHUR("Zuhur", "Dhuhr"),
    ASR("Asr", "Asr"),
    MAGHRIB("Maghrib", "Maghrib"),
    ISHA("Isha", "Isha"),
    ;

    companion object {
        fun ofHabit(name: String): Prayer? = entries.find { it.habit == name }
    }
}

enum class PrayerStatus { NONE, INDIVIDUAL, JAMAAT }

val HabitStatus.prayerStatus: PrayerStatus
    get() = when {
        !isCompleted -> PrayerStatus.NONE
        prayedWithJamaat -> PrayerStatus.JAMAAT
        else -> PrayerStatus.INDIVIDUAL
    }

/** The times of one day at the user's location. */
class DayTimes(val date: LocalDate, val zone: ZoneId, private val times: Map<String, LocalTime>) {
    fun time(name: String): LocalTime? = times[name]
    fun at(name: String): ZonedDateTime? = times[name]?.let { ZonedDateTime.of(date, it, zone) }
    fun at(prayer: Prayer): ZonedDateTime? = at(prayer.timing)
}

fun PrayerDay.toDayTimes() = DayTimes(
    date,
    timezone?.let { runCatching { ZoneId.of(it) }.getOrNull() } ?: APP_ZONE,
    timings.mapNotNull { (name, text) -> runCatching { name to LocalTime.parse(text.take(5)) }.getOrNull() }.toMap(),
)

data class NextPrayer(val prayer: Prayer, val at: ZonedDateTime) {
    fun countdown(now: Instant): Duration = Duration.between(now, at.toInstant()).coerceAtLeast(Duration.ZERO)
}

class PrayerSchedule(days: List<DayTimes>) {
    private val byDate = days.associateBy { it.date }
    private val prayers: List<NextPrayer> = days.sortedBy { it.date }
        .flatMap { day -> Prayer.entries.mapNotNull { p -> day.at(p)?.let { NextPrayer(p, it) } } }

    fun day(date: LocalDate): DayTimes? = byDate[date]

    fun next(now: Instant): NextPrayer? = prayers.firstOrNull { it.at.toInstant() > now }

    /** The prayer whose time it is: Fajr ends at sunrise, and every other one when the next begins. */
    fun current(now: Instant): Prayer? {
        val started = prayers.lastOrNull { it.at.toInstant() <= now } ?: return null
        if (started.prayer != Prayer.FAJR) return started.prayer
        val sunrise = byDate[started.at.toLocalDate()]?.at("Sunrise")?.toInstant()
        return Prayer.FAJR.takeIf { sunrise == null || now < sunrise }
    }

    /**
     * The prayer to offer for check-in: the latest one that has started today. Before Fajr there is none,
     * as nothing of today has started.
     */
    fun latestStarted(now: Instant, today: LocalDate): Prayer? =
        prayers.lastOrNull { it.at.toInstant() <= now && it.at.toLocalDate() == today }?.prayer
}

/** The website's end of Isha: halfway between sunset and Fajr. */
fun ishaEnd(day: DayTimes): LocalTime? {
    val sunset = (day.time("Sunset") ?: day.time("Maghrib"))?.minuteOfDay ?: return null
    val fajr = day.time("Fajr")?.minuteOfDay ?: return null
    val night = ((DAY_MINUTES - sunset) + fajr) % DAY_MINUTES
    return LocalTime.ofSecondOfDay(((sunset + night / 2) % DAY_MINUTES) * 60L)
}

const val DAY_MINUTES = 24 * 60
val LocalTime.minuteOfDay: Int get() = hour * 60 + minute
