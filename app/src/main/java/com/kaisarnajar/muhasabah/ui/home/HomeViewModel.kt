package com.kaisarnajar.muhasabah.ui.home

import androidx.lifecycle.viewModelScope
import com.kaisarnajar.muhasabah.data.ApiResult
import com.kaisarnajar.muhasabah.data.Dashboard
import com.kaisarnajar.muhasabah.data.repo.HomeRepository
import com.kaisarnajar.muhasabah.domain.PrayerSchedule
import com.kaisarnajar.muhasabah.domain.PrayerStatus
import com.kaisarnajar.muhasabah.domain.toDayTimes
import com.kaisarnajar.muhasabah.ui.AppViewModel
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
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

class HomeViewModel(private val repo: HomeRepository) : AppViewModel() {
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

    fun refresh() {
        if (refreshing.value) return
        refreshing.value = true
        viewModelScope.launch {
            val times = async { repo.prayerTimes.refresh() }
            error.value = repo.dashboard.refresh() as? ApiResult.Err
            times.await()
            refreshing.value = false
        }
    }

    fun setPrayer(date: LocalDate, habitId: Int, status: PrayerStatus) = attempt { repo.setPrayer(date, habitId, status) }
    fun setTask(id: Int, done: Boolean) = attempt { repo.setTaskDone(id, done) }
    fun setTrackerDone(id: Int, date: LocalDate) = attempt { repo.setTrackerDone(id, date) }
}
