package com.kaisarnajar.muhasabah.ui.deen

import androidx.lifecycle.viewModelScope
import com.kaisarnajar.muhasabah.data.ApiResult
import com.kaisarnajar.muhasabah.data.SpiritualDay
import com.kaisarnajar.muhasabah.data.SpiritualHistoryDay
import com.kaisarnajar.muhasabah.data.cache.Cached
import com.kaisarnajar.muhasabah.data.repo.HomeRepository
import com.kaisarnajar.muhasabah.domain.AppClock
import com.kaisarnajar.muhasabah.domain.PrayerSchedule
import com.kaisarnajar.muhasabah.domain.PrayerStatus
import com.kaisarnajar.muhasabah.domain.toDayTimes
import com.kaisarnajar.muhasabah.ui.AppViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate

/** The day's free text. [field] is its name in the API. */
enum class Note(val field: String, val label: String, val hint: String) {
    ACTIVITIES("otherActivities", "Other good deeds", "Something kind you did, or learned"),
    SHORTCOMINGS("shortcomings", "Shortcomings", "What you'd like to do better tomorrow"),
    ;

    fun of(day: SpiritualDay) = if (this == ACTIVITIES) day.otherActivities else day.shortcomings
}

data class Draft(val text: String, val saving: Boolean = false, val error: String? = null)

data class CheckInState(
    val date: LocalDate,
    val day: SpiritualDay? = null,
    val savedAt: Instant? = null,
    val history: List<SpiritualHistoryDay> = emptyList(),
    val schedule: PrayerSchedule? = null,
    val error: ApiResult.Err? = null,
    val drafts: Map<Note, Draft> = emptyMap(),
)

@OptIn(ExperimentalCoroutinesApi::class)
class CheckInViewModel(private val repo: HomeRepository, private val clock: AppClock, start: LocalDate?) : AppViewModel() {
    private val date = MutableStateFlow(start ?: clock.today())
    private val error = MutableStateFlow<ApiResult.Err?>(null)
    private val drafts = MutableStateFlow<Map<Pair<LocalDate, Note>, Draft>>(emptyMap())

    /** Together, so a day is never shown under another day's date. */
    private val day = date.flatMapLatest { date ->
        repo.day(date).data.map { date to it }.onStart<Pair<LocalDate, Cached<SpiritualDay>?>> { emit(date to null) }
    }

    val state = combine(day, repo.history.data, repo.prayerTimes.data, error, drafts) { (date, day), history, times, failure, drafts ->
        CheckInState(
            date, day?.value, day?.savedAt, history?.value.orEmpty(),
            times?.value?.days?.takeIf { it.isNotEmpty() }?.let { days -> PrayerSchedule(days.map { it.toDayTimes() }) },
            failure,
            drafts.filterKeys { it.first == date }.mapKeys { it.key.second },
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), CheckInState(date.value))

    fun open(newDate: LocalDate) {
        if (newDate > clock.today()) return
        date.value = newDate
        refresh()
    }

    fun refresh() {
        val asked = date.value
        viewModelScope.launch {
            val result = repo.day(asked).refresh()
            if (asked == date.value) error.value = result as? ApiResult.Err
        }
        viewModelScope.launch { repo.history.refresh() }
    }

    fun setPrayer(habitId: Int, status: PrayerStatus) = date.value.let { day -> attempt { repo.setPrayer(day, habitId, status) } }
    fun setHabit(habitId: Int, done: Boolean) = date.value.let { day -> attempt { repo.setHabit(day, habitId, done) } }

    fun edit(note: Note, text: String) = drafts.update { it + ((date.value to note) to Draft(text)) }

    /** What was typed stays in the field until the server has it. */
    fun save(note: Note) {
        val key = date.value to note
        val draft = drafts.value[key] ?: return
        if (draft.saving) return
        drafts.update { it + (key to draft.copy(saving = true, error = null)) }
        viewModelScope.launch {
            val result = repo.saveNote(key.first, note.field, draft.text)
            drafts.update { all ->
                val current = all[key] ?: return@update all
                when {
                    result is ApiResult.Err -> all + (key to current.copy(saving = false, error = result.message))
                    // More was typed while this was being saved.
                    current.text != draft.text -> all + (key to current.copy(saving = false))
                    else -> all - key
                }
            }
        }
    }
}
