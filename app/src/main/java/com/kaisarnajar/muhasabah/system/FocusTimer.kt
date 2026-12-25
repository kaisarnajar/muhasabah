package com.kaisarnajar.muhasabah.system

import android.content.Context
import android.media.RingtoneManager
import com.kaisarnajar.muhasabah.data.ApiResult
import com.kaisarnajar.muhasabah.data.DeviceStore
import com.kaisarnajar.muhasabah.data.FinishedFocus
import com.kaisarnajar.muhasabah.data.FocusState
import com.kaisarnajar.muhasabah.data.repo.Lists
import com.kaisarnajar.muhasabah.data.repo.body
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** Sounds, alarms and background work of the timer, so its logic can be tested without them. */
interface FocusEffects {
    fun wakeAt(millis: Long)
    fun stopWaking()
    fun finished(minutes: Int, sound: Boolean)
    fun saveLater()
}

/** The Pomodoro timer. It counts by the clock, so it stays right while the app is closed. */
class FocusTimer(
    private val store: DeviceStore,
    private val lists: Lists,
    private val effects: FocusEffects,
    private val now: () -> Long = System::currentTimeMillis,
) {
    val state: Flow<FocusState> = store.state.map { it.focus }.distinctUntilChanged()
    private val saving = Mutex()

    private suspend fun change(change: (FocusState) -> FocusState) = store.update { it.copy(focus = change(it.focus)) }

    /** Changes the length or the label. The length is fixed while the timer runs. */
    suspend fun edit(minutes: Int? = null, label: String? = null, chime: Boolean? = null) = change {
        it.copy(minutes = if (it.active) it.minutes else minutes ?: it.minutes, label = label ?: it.label, chime = chime ?: it.chime)
    }

    suspend fun start() {
        val at = now()
        change { if (it.endsAt == null) it.copy(endsAt = at + it.left(at), pausedLeft = null) else it }
        store.get().focus.endsAt?.let(effects::wakeAt)
    }

    suspend fun pause() {
        val at = now()
        change { if (it.endsAt != null && it.endsAt > at) it.copy(endsAt = null, pausedLeft = it.left(at)) else it }
        if (store.get().focus.endsAt == null) effects.stopWaking()
    }

    suspend fun reset() {
        change { it.copy(endsAt = null, pausedLeft = null) }
        effects.stopWaking()
    }

    /** Whole minutes so far, at least one. */
    fun elapsedMinutes(state: FocusState): Int = ((state.total - state.left(now())) / 60_000).toInt().coerceAtLeast(1)

    suspend fun finishEarly() {
        change { if (it.active) it.done(elapsedMinutes(it)) else it }
        effects.stopWaking()
        save()
    }

    /** Ends the session when its time is over. Safe to call from the screen and the alarm at once. */
    suspend fun finishIfDue() {
        val at = now()
        var finished: FocusState? = null
        change {
            finished = it.takeIf { it.endsAt != null && it.endsAt <= at }
            if (finished != null) it.done(it.minutes) else it
        }
        finished?.let {
            effects.stopWaking()
            effects.finished(it.minutes, it.chime)
            save()
        }
    }

    /** After a restart of the phone Android has forgotten the alarm. */
    suspend fun wakeAgain() {
        finishIfDue()
        store.get().focus.endsAt?.let(effects::wakeAt)
    }

    private fun FocusState.done(minutes: Int) = copy(endsAt = null, pausedLeft = null, unsaved = unsaved + FinishedFocus(minutes, label.trim()))

    /** Sends finished sessions. What can't be sent stays on the phone and is tried again later. */
    suspend fun save(): Boolean = saving.withLock {
        while (true) {
            val next = store.get().focus.unsaved.firstOrNull() ?: return true
            val result = lists.focus.create(body("duration" to next.minutes, "label" to next.label.ifEmpty { null }))
            val refused = result is ApiResult.Err && result.status in 400..499 && result.status !in listOf(401, 408, 429)
            if (result is ApiResult.Err && !refused) {
                effects.saveLater()
                return false
            }
            change { it.copy(unsaved = it.unsaved.drop(1)) }
        }
        @Suppress("UNREACHABLE_CODE")
        true
    }
}

class AndroidFocusEffects(private val context: Context, private val alarms: Alarms, private val notifier: Notifier) : FocusEffects {
    override fun wakeAt(millis: Long) = alarms.set(Alarm.FOCUS, millis)
    override fun stopWaking() = alarms.cancel(Alarm.FOCUS)
    override fun saveLater() = SaveFocusWorker.start(context)

    override fun finished(minutes: Int, sound: Boolean) {
        if (notifier.allowed) notifier.focusDone(minutes, sound)
        else if (sound) {
            runCatching { RingtoneManager.getRingtone(context, RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION))?.play() }
        }
    }
}
