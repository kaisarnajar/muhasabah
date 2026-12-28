package com.kaisarnajar.muhasabah.ui.home

import androidx.lifecycle.viewModelScope
import com.kaisarnajar.muhasabah.data.ApiResult
import com.kaisarnajar.muhasabah.data.Dashboard
import com.kaisarnajar.muhasabah.data.Goal
import com.kaisarnajar.muhasabah.data.repo.HomeRepository
import com.kaisarnajar.muhasabah.data.repo.Lists
import com.kaisarnajar.muhasabah.data.repo.body
import com.kaisarnajar.muhasabah.domain.PrayerSchedule
import com.kaisarnajar.muhasabah.domain.PrayerStatus
import com.kaisarnajar.muhasabah.domain.WeekStatus
import com.kaisarnajar.muhasabah.domain.toDayTimes
import com.kaisarnajar.muhasabah.ui.AppViewModel
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate

data class HomeState(
    val home: Dashboard? = null,
    val savedAt: Instant? = null,
    val schedule: PrayerSchedule? = null,
    val refreshing: Boolean = false,
    /** Why the last refresh failed. */
    val error: ApiResult.Err? = null,
)

class HomeViewModel(private val repo: HomeRepository, private val lists: Lists) : AppViewModel() {
    private val refreshing = MutableStateFlow(false)
    private val error = MutableStateFlow<ApiResult.Err?>(null)

    val state = combine(repo.dashboard.data, repo.prayerTimes.data, refreshing, error) { home, times, busy, failure ->
        val days = times?.value?.days.orEmpty().ifEmpty { listOfNotNull(home?.value?.prayerDay) }
        HomeState(
            home?.value, home?.savedAt,
            if (days.isEmpty()) null else PrayerSchedule(days.map { it.toDayTimes() }),
            busy, failure,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeState())

    /** Null until they were read once. */
    val goals = lists.goals.list.data.map { it?.value }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
    val weekend = lists.weekendTasks.list.data.map { it?.value.orEmpty() }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun refresh() {
        if (refreshing.value) return
        refreshing.value = true
        viewModelScope.launch {
            val others = listOf(async { repo.prayerTimes.refresh() }, async { lists.goals.list.refresh() }, async { lists.weekendTasks.list.refresh() })
            error.value = repo.dashboard.refresh() as? ApiResult.Err
            others.awaitAll()
            refreshing.value = false
        }
    }

    fun setPrayer(date: LocalDate, habitId: Int, status: PrayerStatus) = attempt { repo.setPrayer(date, habitId, status) }
    fun setTask(id: Int, done: Boolean) = attempt { repo.setTaskDone(id, done) }
    fun setTrackerDone(id: Int, date: LocalDate) = attempt { repo.setTrackerDone(id, date) }
    fun setProgress(goal: Goal, percent: Int) = attempt {
        lists.goals.changeNow(goal.id, body("progress" to percent)) { it.copy(progress = percent, isCompleted = percent == 100) }
    }
    fun lead(goal: Goal) = attempt { lists.setTopGoal(body("goalId" to goal.id)) }
    fun setWeekend(id: Int, monday: LocalDate, done: Boolean) =
        attempt { lists.setWeekend(id, monday, (if (done) WeekStatus.DONE else WeekStatus.UNMARKED).name) }
}
