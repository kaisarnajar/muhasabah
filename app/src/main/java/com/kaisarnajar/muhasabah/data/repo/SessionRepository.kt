package com.kaisarnajar.muhasabah.data.repo

import com.kaisarnajar.muhasabah.data.ApiResult
import com.kaisarnajar.muhasabah.data.LoginRequest
import com.kaisarnajar.muhasabah.data.LoginResponse
import com.kaisarnajar.muhasabah.data.MuhasabahApi
import com.kaisarnajar.muhasabah.data.Session
import com.kaisarnajar.muhasabah.data.SessionStore
import com.kaisarnajar.muhasabah.data.apiCall
import com.kaisarnajar.muhasabah.data.needsRenewal
import com.kaisarnajar.muhasabah.domain.AppClock

class SessionRepository(
    private val api: MuhasabahApi,
    private val store: SessionStore,
    private val clock: AppClock,
    /** Removes everything on this phone that belongs to the account. */
    private val clearAccountData: suspend () -> Unit,
) {
    val session = store.session

    suspend fun signIn(email: String, password: String): ApiResult<LoginResponse> {
        val result = apiCall { api.login(LoginRequest(email.trim(), password)) }
        if (result is ApiResult.Ok) {
            clearAccountData()
            store.save(result.value.toSession())
        }
        return result
    }

    /** Swaps an ageing token for a new one. A failure is harmless: the old token still works. */
    suspend fun renewIfNeeded() {
        val current = session.value ?: return
        if (!current.needsRenewal(clock.now())) return
        val result = apiCall { api.refreshToken() }
        if (result is ApiResult.Ok && session.value?.token == current.token) store.save(result.value.toSession())
    }

    suspend fun signOut() {
        store.clear()
        clearAccountData()
    }

    /** The server refused [token]. Ignored when a newer session has replaced it. */
    suspend fun expire(token: String) {
        if (session.value?.token == token) signOut()
    }

    private fun LoginResponse.toSession() = Session(token, expiresAt, user)
}
