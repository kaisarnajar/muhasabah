package com.kaisarnajar.muhasabah.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.time.Duration
import java.time.Instant

data class Session(val token: String, val expiresAt: Instant, val user: User)

/** Tokens last 30 days. One that is a week old is swapped for a new one, so regular use never signs you out. */
private val RENEW_WHEN_LEFT: Duration = Duration.ofDays(23)

fun Session.needsRenewal(now: Instant): Boolean = Duration.between(now, expiresAt) < RENEW_WHEN_LEFT

/** The signed-in session. The token is stored encrypted, and memory is the source of truth while the app runs. */
class SessionStore(private val store: DataStore<Preferences>, private val cipher: TokenCipher) {
    private val _session = MutableStateFlow<Session?>(null)
    val session: StateFlow<Session?> = _session.asStateFlow()

    suspend fun load(now: Instant) {
        val prefs = store.data.first()
        val token = prefs[TOKEN]?.let(cipher::decrypt)
        val user = prefs[USER]?.let { runCatching { AppJson.decodeFromString<User>(it) }.getOrNull() }
        val expiresAt = prefs[EXPIRES_AT]?.let(Instant::ofEpochMilli)
        _session.value = if (token != null && user != null && expiresAt != null && now < expiresAt) {
            Session(token, expiresAt, user)
        } else {
            null
        }
    }

    // The disk write must finish even when the change in memory closes the screen that asked for it.
    suspend fun save(session: Session) = withContext(NonCancellable) {
        _session.value = session
        store.edit {
            it[TOKEN] = cipher.encrypt(session.token)
            it[USER] = AppJson.encodeToString(session.user)
            it[EXPIRES_AT] = session.expiresAt.toEpochMilli()
        }
        Unit
    }

    /** Ignored when someone else has signed in since. */
    suspend fun updateUser(user: User) {
        val current = _session.value ?: return
        if (current.user.id == user.id && current.user != user) save(current.copy(user = user))
    }

    suspend fun clear() = withContext(NonCancellable) {
        _session.value = null
        store.edit { it.clear() }
        Unit
    }

    private companion object {
        val TOKEN = stringPreferencesKey("token")
        val USER = stringPreferencesKey("user")
        val EXPIRES_AT = longPreferencesKey("expires_at")
    }
}
