package com.kaisarnajar.muhasabah.domain

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters

/** The website's filters. Weeks begin on Monday. */
enum class Period(val label: String) {
    TODAY("Today"),
    WEEK("This week"),
    MONTH("This month"),
    QUARTER("This quarter"),
    YEAR("This year"),
    ALL("All time"),
    CUSTOM("Custom"),
}

/** Both ends included. A missing end is open. */
data class DateRange(val from: LocalDate? = null, val to: LocalDate? = null) {
    operator fun contains(date: LocalDate) = (from == null || date >= from) && (to == null || date <= to)
}

val LocalDate.monday: LocalDate get() = with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))

fun Period.range(today: LocalDate, custom: DateRange = DateRange()): DateRange = when (this) {
    Period.TODAY -> DateRange(today, today)
    Period.WEEK -> DateRange(today.monday, today.monday.plusDays(6))
    Period.MONTH -> today.withDayOfMonth(1).let { DateRange(it, it.plusMonths(1).minusDays(1)) }
    Period.QUARTER -> LocalDate.of(today.year, (today.monthValue - 1) / 3 * 3 + 1, 1).let { DateRange(it, it.plusMonths(3).minusDays(1)) }
    Period.YEAR -> DateRange(LocalDate.of(today.year, 1, 1), LocalDate.of(today.year, 12, 31))
    Period.ALL -> DateRange()
    Period.CUSTOM -> custom
}
