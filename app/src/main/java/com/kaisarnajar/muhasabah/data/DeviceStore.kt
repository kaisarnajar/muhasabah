package com.kaisarnajar.muhasabah.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.kaisarnajar.muhasabah.domain.Prayer
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable

/** A finished focus session that the server doesn't have yet. */
@Serializable
data class FinishedFocus(val minutes: Int, val label: String)

/** The focus timer. It remembers when it ends, not how far it is, so it is right after any pause of the app. */
@Serializable
data class FocusState(
    val minutes: Int = 25,
    val label: String = "",
    val chime: Boolean = true,
    /** Milliseconds since 1970, by the phone's clock. Null when not running. */
    val endsAt: Long? = null,
    /** Milliseconds that were left when it was paused. */
    val pausedLeft: Long? = null,
    val unsaved: List<FinishedFocus> = emptyList(),
) {
    val total: Long get() = minutes * 60_000L
    val active: Boolean get() = endsAt != null || pausedLeft != null
    fun left(now: Long): Long = (endsAt?.minus(now) ?: pausedLeft ?: total).coerceIn(0, total)
}

/** What belongs to this phone and not to the account's data on the server. */
@Serializable
data class DeviceState(
    val reminders: Set<Prayer> = emptySet(),
    val appLock: Boolean = false,
    val focus: FocusState = FocusState(),
)

class DeviceStore(private val store: DataStore<Preferences>) {
    val state: Flow<DeviceState> = store.data.map(::read).distinctUntilChanged()

    suspend fun get(): DeviceState = state.first()

    suspend fun update(change: (DeviceState) -> DeviceState) {
        store.edit { it[STATE] = AppJson.encodeToString(DeviceState.serializer(), change(read(it))) }
    }

    suspend fun clear() {
        store.edit { it.clear() }
    }

    private fun read(prefs: Preferences): DeviceState =
        prefs[STATE]?.let { runCatching { AppJson.decodeFromString(DeviceState.serializer(), it) }.getOrNull() } ?: DeviceState()

    private companion object {
        val STATE = stringPreferencesKey("device")
    }
}
