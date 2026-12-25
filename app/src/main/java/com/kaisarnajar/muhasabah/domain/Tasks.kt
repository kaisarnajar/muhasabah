package com.kaisarnajar.muhasabah.domain

import com.kaisarnajar.muhasabah.data.Task
import com.kaisarnajar.muhasabah.data.WeekendTask
import java.time.LocalDate

/** The website's groups of tasks that have no fixed day soon. */
data class FlexibleTasks(val upcoming: List<Task>, val later: List<Task>, val someday: List<Task>, val undated: List<Task>)

fun List<Task>.flexible(today: LocalDate) = FlexibleTasks(
    upcoming = filter { it.category == "UPCOMING" || (it.targetDate != null && it.targetDate > today.plusDays(1)) },
    later = filter { it.category == "LATER" },
    someday = filter { it.category == "SOMEDAY" },
    undated = filter { it.category == "UNDATED" && it.targetDate == null },
)

enum class WeekStatus { DONE, UNDONE, UNMARKED }

/** A past week without a mark counts as not done. This week, or one to come, is simply still open. */
fun WeekendTask.status(monday: LocalDate, today: LocalDate): WeekStatus {
    val mark = logs.find { it.weekStartDate == monday }?.status
    return when {
        mark == "DONE" -> WeekStatus.DONE
        mark == "UNDONE" -> WeekStatus.UNDONE
        monday < today.monday -> WeekStatus.UNDONE
        else -> WeekStatus.UNMARKED
    }
}
