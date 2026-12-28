package com.kaisarnajar.muhasabah.domain

import com.kaisarnajar.muhasabah.data.Goal
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.abs

/** The goal the first page leads with, as on the website: the main one, or else the newest that isn't reached. */
fun List<Goal>.leading(): Goal? =
    find { it.isTopGoal } ?: filterNot { it.isCompleted }.maxWithOrNull(compareBy<Goal> { it.createdAt }.thenBy { it.id })

/** A number and the words beside it: 184 "days left", 3 "days over", or "Today is the day". */
fun Goal.timeLeft(today: LocalDate): Pair<String, String>? {
    if (targetDate == null || isCompleted) return null
    val days = ChronoUnit.DAYS.between(today, targetDate)
    if (days == 0L) return "Today" to "is the day"
    return "${abs(days)}" to "${if (abs(days) == 1L) "day" else "days"} ${if (days > 0) "left" else "over"}"
}
