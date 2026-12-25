package com.kaisarnajar.muhasabah.domain

import com.kaisarnajar.muhasabah.data.FitnessLog
import com.kaisarnajar.muhasabah.data.RelapseLog
import java.math.BigDecimal
import java.time.Duration
import java.time.Instant

const val GYM = "Gym"
const val RUNNING = "Running"
val ACTIVITIES = listOf(
    GYM, RUNNING, "Swimming", "Cycling", "Walking", "Yoga", "Cricket", "Badminton", "Football", "Basketball", "Tennis",
    "Table Tennis", "Volleyball", "Squash", "Other",
)
val SPORTS = setOf("Cricket", "Badminton", "Football", "Basketball", "Tennis", "Table Tennis", "Volleyball", "Squash")
val MUSCLE_GROUPS = listOf("Chest", "Back", "Legs", "Shoulders", "Arms", "Core", "Full Body", "Other")

data class FitnessSummary(
    val minutes: Int,
    val gym: Int,
    val muscles: List<Pair<String, Int>>,
    val sports: Int,
    val sportsMinutes: Int,
    val runningMinutes: Int,
    val runningDistance: BigDecimal,
)

fun List<FitnessLog>.fitnessSummary(): FitnessSummary {
    val gym = filter { it.activity == GYM }
    val sports = filter { it.activity in SPORTS }
    val runs = filter { it.activity == RUNNING }
    val groups = gym.groupingBy { log -> log.muscleGroup?.takeIf { it in MUSCLE_GROUPS } ?: "Other" }.eachCount()
    return FitnessSummary(
        minutes = sumOf { it.duration },
        gym = gym.size,
        muscles = MUSCLE_GROUPS.mapNotNull { name -> groups[name]?.let { name to it } },
        sports = sports.size,
        sportsMinutes = sports.sumOf { it.duration },
        runningMinutes = runs.sumOf { it.duration },
        runningDistance = runs.sumOf { it.distance ?: BigDecimal.ZERO },
    )
}

/** Whole days since the latest log. Null when nothing was ever logged. */
fun streakDays(logs: List<RelapseLog>, now: Instant): Int? =
    logs.maxOfOrNull { it.date }?.let { Duration.between(it, now).toDays().toInt().coerceAtLeast(0) }

/** "1h 5m", "45 min". */
fun formatMinutes(minutes: Int): String = when {
    minutes < 60 -> "$minutes min"
    minutes % 60 == 0 -> "${minutes / 60}h"
    else -> "${minutes / 60}h ${minutes % 60}m"
}
