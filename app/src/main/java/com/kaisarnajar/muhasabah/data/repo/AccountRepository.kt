package com.kaisarnajar.muhasabah.data.repo

import com.kaisarnajar.muhasabah.data.ApiResult
import com.kaisarnajar.muhasabah.data.AppJson
import com.kaisarnajar.muhasabah.data.MuhasabahApi
import com.kaisarnajar.muhasabah.data.SessionStore
import com.kaisarnajar.muhasabah.data.Timetable
import com.kaisarnajar.muhasabah.data.User
import com.kaisarnajar.muhasabah.data.apiCall
import kotlinx.serialization.json.JsonObject

/** The profile, the settings that live on the server, and the timetable. */
class AccountRepository(
    private val api: MuhasabahApi,
    private val store: SessionStore,
    resources: Resources,
    private val onChange: () -> Unit,
) {
    val timetable = resources.create("timetable", Timetable.serializer()) {
        AppJson.decodeFromJsonElement(Timetable.serializer(), api.read("timetable"))
    }

    suspend fun refreshUser(): ApiResult<User> = apiCall { api.me() }.alsoSave()

    suspend fun saveProfile(name: String, email: String): ApiResult<User> =
        apiCall { AppJson.decodeFromJsonElement(User.serializer(), api.replace("me", body("name" to name, "email" to email))) }.alsoSave()

    /** Only the fields in [body] change. */
    suspend fun saveSettings(body: JsonObject): ApiResult<User> {
        val result = apiCall { AppJson.decodeFromJsonElement(User.serializer(), api.change("settings", body)) }.alsoSave()
        if (result is ApiResult.Ok) onChange()
        return result
    }

    suspend fun saveTimetable(body: JsonObject): ApiResult<Timetable> {
        val result = apiCall { AppJson.decodeFromJsonElement(Timetable.serializer(), api.change("timetable", body)) }
        if (result is ApiResult.Ok) {
            timetable.save(result.value)
            onChange()
        }
        return result
    }

    private suspend fun ApiResult<User>.alsoSave() = also { if (it is ApiResult.Ok) store.updateUser(it.value) }
}
