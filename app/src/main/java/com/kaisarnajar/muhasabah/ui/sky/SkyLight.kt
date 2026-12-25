package com.kaisarnajar.muhasabah.ui.sky

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import com.kaisarnajar.muhasabah.domain.DAY_MINUTES
import com.kaisarnajar.muhasabah.domain.DayTimes
import com.kaisarnajar.muhasabah.domain.Prayer
import com.kaisarnajar.muhasabah.domain.minuteOfDay

/** The sky at one moment. Text sits between [top] and [middle], so those two stay dark enough for light text. */
data class SkyLight(
    val top: Color,
    val middle: Color,
    val horizon: Color,
    val glow: Color,
    /** 0 by day, 1 in the night. */
    val stars: Float,
)

private val Night = SkyLight(Color(0xFF060912), Color(0xFF0D1428), Color(0xFF1D2A4B), Color(0xFFE9DFC3), 1f)
private val Dawn = SkyLight(Color(0xFF10163A), Color(0xFF34356F), Color(0xFFDB9482), Color(0xFFFFD0A3), 0.45f)
private val Sunrise = SkyLight(Color(0xFF223F74), Color(0xFF5F6090), Color(0xFFF7C08F), Color(0xFFFFE2B0), 0f)
private val Morning = SkyLight(Color(0xFF1D5189), Color(0xFF3A74A8), Color(0xFFBBD9E6), Color(0xFFFFF3D2), 0f)
private val Noon = SkyLight(Color(0xFF165089), Color(0xFF3476AC), Color(0xFFA9D2E8), Color(0xFFFFFAE8), 0f)
private val Afternoon = SkyLight(Color(0xFF4E4450), Color(0xFF96622F), Color(0xFFF1BE68), Color(0xFFFFE3A0), 0f)
private val Sunset = SkyLight(Color(0xFF35204D), Color(0xFF8C3A50), Color(0xFFF0915A), Color(0xFFFFC48A), 0f)
private val Dusk = SkyLight(Color(0xFF151735), Color(0xFF3F2A56), Color(0xFFA8566A), Color(0xFFF3B9A0), 0.4f)

/** When things happen in the day, in minutes after midnight. */
data class DayShape(val fajr: Int, val sunrise: Int, val zuhur: Int, val asr: Int, val maghrib: Int, val isha: Int) {
    fun of(prayer: Prayer): Int = when (prayer) {
        Prayer.FAJR -> fajr
        Prayer.ZUHUR -> zuhur
        Prayer.ASR -> asr
        Prayer.MAGHRIB -> maghrib
        Prayer.ISHA -> isha
    }

    companion object {
        /** An ordinary day near the equator, for when no location is set. */
        val Default = DayShape(5 * 60, 6 * 60 + 20, 12 * 60 + 20, 15 * 60 + 40, 18 * 60 + 20, 19 * 60 + 35)

        /** Null when the times are missing or out of order, as they can be far north. */
        fun of(day: DayTimes): DayShape? {
            val minutes = listOf("Fajr", "Sunrise", "Dhuhr", "Asr", "Maghrib", "Isha").map {
                day.time(it)?.minuteOfDay ?: return null
            }
            if (minutes.zipWithNext().any { (a, b) -> a >= b }) return null
            return DayShape(minutes[0], minutes[1], minutes[2], minutes[3], minutes[4], minutes[5])
        }
    }
}

/** The sky at [minute] of the day. It passes evenly from one light to the next, so it never jumps. */
fun skyAt(minute: Float, day: DayShape): SkyLight {
    val middleOf = { a: Int, b: Int -> (a + b) / 2f }
    val lights = listOf(
        0f to Night,
        (day.fajr - 25f) to Night,
        (day.fajr + 20f) to Dawn,
        day.sunrise.toFloat() to Sunrise,
        middleOf(day.sunrise, day.zuhur) to Morning,
        day.zuhur.toFloat() to Noon,
        middleOf(day.zuhur, day.asr) to Noon,
        (day.asr + 15f) to Afternoon,
        middleOf(day.asr, day.maghrib) to Afternoon,
        day.maghrib.toFloat() to Sunset,
        middleOf(day.maghrib, day.isha) to Dusk,
        (day.isha + 15f) to Night,
        DAY_MINUTES.toFloat() to Night,
    ).sortedBy { it.first }
    val after = lights.indexOfFirst { it.first > minute }
    if (after <= 0) return Night
    val (startAt, start) = lights[after - 1]
    val (endAt, end) = lights[after]
    val t = (minute - startAt) / (endAt - startAt)
    return SkyLight(
        lerp(start.top, end.top, t),
        lerp(start.middle, end.middle, t),
        lerp(start.horizon, end.horizon, t),
        lerp(start.glow, end.glow, t),
        start.stars + (end.stars - start.stars) * t,
    )
}
