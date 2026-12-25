package com.kaisarnajar.muhasabah.data

import kotlinx.serialization.json.JsonObject
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query
import java.time.LocalDate

/** The endpoints under /api/v1, documented in docs/API.md of the web project. */
interface MuhasabahApi {
    @POST("auth/login")
    suspend fun login(@Body body: LoginRequest): LoginResponse

    @POST("auth/refresh")
    suspend fun refreshToken(): LoginResponse

    @GET("me")
    suspend fun me(): User

    @GET("dashboard")
    suspend fun dashboard(): Dashboard

    @GET("prayer-times")
    suspend fun prayerTimes(@Query("from") from: LocalDate, @Query("days") days: Int): PrayerTimes

    @GET("spiritual/days/{date}")
    suspend fun spiritualDay(@Path("date") date: LocalDate): SpiritualDay

    @PATCH("spiritual/days/{date}")
    suspend fun updateSpiritualNotes(@Path("date") date: LocalDate, @Body notes: JsonObject): SpiritualDay

    @PUT("spiritual/days/{date}/habits/{id}")
    suspend fun setHabit(@Path("date") date: LocalDate, @Path("id") id: Int, @Body body: StatusRequest): SpiritualDay

    @GET("spiritual/history")
    suspend fun spiritualHistory(@Query("page") page: Int, @Query("pageSize") pageSize: Int): Page<SpiritualHistoryDay>

    @PATCH("tasks/{id}")
    suspend fun updateTask(@Path("id") id: Int, @Body body: JsonObject): Task

    @PATCH("trackers/{id}")
    suspend fun updateTracker(@Path("id") id: Int, @Body body: JsonObject): Tracker
}
