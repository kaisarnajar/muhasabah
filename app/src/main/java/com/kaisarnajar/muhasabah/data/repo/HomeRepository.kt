package com.kaisarnajar.muhasabah.data.repo

import com.kaisarnajar.muhasabah.data.ApiResult
import com.kaisarnajar.muhasabah.data.Dashboard
import com.kaisarnajar.muhasabah.data.MuhasabahApi
import com.kaisarnajar.muhasabah.data.PrayerTimes
import com.kaisarnajar.muhasabah.data.SpiritualDay
import com.kaisarnajar.muhasabah.data.SpiritualHistoryDay
import com.kaisarnajar.muhasabah.data.StatusRequest
import com.kaisarnajar.muhasabah.data.apiCall
import com.kaisarnajar.muhasabah.data.cache.CachedResource
import com.kaisarnajar.muhasabah.data.cache.fetchAll
import com.kaisarnajar.muhasabah.domain.AppClock
import com.kaisarnajar.muhasabah.domain.PrayerStatus
import kotlinx.serialization.KSerializer
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import java.time.LocalDate

/** Makes the cached parts of the API. */
interface Resources {
    fun <T : Any> create(key: String, serializer: KSerializer<T>, fetch: suspend () -> T): CachedResource<T>
}

/** The home screen and the daily spiritual record, which show the same prayers. */
class HomeRepository(private val api: MuhasabahApi, private val resources: Resources, private val clock: AppClock) {
    val dashboard = resources.create("dashboard", Dashboard.serializer()) { api.dashboard() }

    /** A month ahead, so the countdown and the reminders also work offline. */
    val prayerTimes = resources.create("prayer-times", PrayerTimes.serializer()) {
        api.prayerTimes(clock.today(), PRAYER_DAYS)
    }

    val history = resources.create("spiritual-history", ListSerializer(SpiritualHistoryDay.serializer())) {
        fetchAll { page, size -> api.spiritualHistory(page, size) }
    }

    fun day(date: LocalDate): CachedResource<SpiritualDay> =
        resources.create("spiritual-day/$date", SpiritualDay.serializer()) { api.spiritualDay(date) }

    /**
     * Shows the new status at once and puts the old one back when saving fails. [done] is for habits that are only
     * done or not; prayers use [setPrayer].
     */
    suspend fun setHabit(date: LocalDate, habitId: Int, done: Boolean): ApiResult<SpiritualDay> =
        setStatus(date, habitId, if (done) "DONE" else "NONE", done, false)

    suspend fun setPrayer(date: LocalDate, habitId: Int, status: PrayerStatus): ApiResult<SpiritualDay> =
        setStatus(date, habitId, status.name, status != PrayerStatus.NONE, status == PrayerStatus.JAMAAT)

    private suspend fun setStatus(
        date: LocalDate,
        habitId: Int,
        status: String,
        completed: Boolean,
        jamaat: Boolean,
    ): ApiResult<SpiritualDay> {
        val before = (day(date).get() ?: dashboard.get()?.spiritual?.takeIf { it.date == date })
            ?.habits?.find { it.id == habitId }
        fun SpiritualDay.with(completed: Boolean, jamaat: Boolean) = copy(
            habits = habits.map {
                if (it.id == habitId) it.copy(isCompleted = completed, prayedWithJamaat = jamaat) else it
            },
        )
        change(date) { it.with(completed, jamaat) }
        val result = apiCall { api.setHabit(date, habitId, StatusRequest(status)) }
        when (result) {
            // Only this habit: another one may have been tapped while this was being saved.
            is ApiResult.Ok -> result.value.habits.find { it.id == habitId }?.let { saved ->
                change(date) { it.with(saved.isCompleted, saved.prayedWithJamaat) }
            }
            is ApiResult.Err -> if (before != null) {
                change(date) { it.with(before.isCompleted, before.prayedWithJamaat) }
            }
        }
        return result
    }

    /** Saves one of the day's notes: `quranMemorization`, `otherActivities` or `shortcomings`. */
    suspend fun saveNote(date: LocalDate, field: String, text: String): ApiResult<SpiritualDay> {
        val result = apiCall { api.updateSpiritualNotes(date, buildJsonObject { put(field, JsonPrimitive(text)) }) }
        if (result is ApiResult.Ok) {
            day(date).save(result.value)
            change(date) { result.value }
        }
        return result
    }

    private suspend fun change(date: LocalDate, transform: (SpiritualDay) -> SpiritualDay) {
        day(date).update(transform)
        dashboard.update { if (it.spiritual.date == date) it.copy(spiritual = transform(it.spiritual)) else it }
    }

    suspend fun setTaskDone(id: Int, done: Boolean): ApiResult<Unit> {
        suspend fun show(value: Boolean) = dashboard.update { home ->
            home.copy(tasks = home.tasks.map { if (it.id == id) it.copy(isCompleted = value) else it })
        }
        show(done)
        val result = apiCall { api.updateTask(id, buildJsonObject { put("isCompleted", JsonPrimitive(done)) }) }
        if (result is ApiResult.Err) {
            show(!done)
            return result
        }
        return ApiResult.Ok(Unit)
    }

    suspend fun setTrackerDone(id: Int, date: LocalDate): ApiResult<Unit> {
        val before = dashboard.get()?.trackers?.find { it.id == id }?.lastDone
        suspend fun show(value: LocalDate?) = dashboard.update { home ->
            home.copy(trackers = home.trackers.map { if (it.id == id) it.copy(lastDone = value) else it })
        }
        show(date)
        val result = apiCall { api.updateTracker(id, buildJsonObject { put("lastDone", JsonPrimitive(date.toString())) }) }
        if (result is ApiResult.Err) {
            show(before)
            return result
        }
        return ApiResult.Ok(Unit)
    }

    private companion object {
        const val PRAYER_DAYS = 31
    }
}
