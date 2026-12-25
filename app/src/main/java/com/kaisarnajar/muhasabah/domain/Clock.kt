package com.kaisarnajar.muhasabah.domain

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/** The website counts days in India time, wherever you are. The app does the same, so both agree on "today". */
val APP_ZONE: ZoneId = ZoneId.of("Asia/Kolkata")

fun Instant.appDate(): LocalDate = atZone(APP_ZONE).toLocalDate()

/** The current time. Debug builds can move it to look at another part of the day. */
class AppClock(private val source: () -> Instant = Instant::now) {
    @Volatile
    private var offsetMillis = 0L

    fun now(): Instant = source().plusMillis(offsetMillis)
    fun today(): LocalDate = now().appDate()

    fun moveTo(instant: Instant) {
        offsetMillis = instant.toEpochMilli() - source().toEpochMilli()
    }
}
