package com.kaisarnajar.muhasabah.ui

import com.kaisarnajar.muhasabah.domain.APP_ZONE
import java.math.BigDecimal
import java.math.RoundingMode
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

/** The website shows every amount in rupees. */
private const val CURRENCY = "₹"

fun BigDecimal.asMoney(): String {
    val format = DecimalFormat("#,##0.00", DecimalFormatSymbols(Locale.ENGLISH))
    val text = format.format(abs().setScale(2, RoundingMode.HALF_UP))
    return if (signum() < 0) "−$CURRENCY$text" else "$CURRENCY$text"
}

private val longDay = DateTimeFormatter.ofPattern("EEEE, d MMMM", Locale.ENGLISH)
private val titleDay = DateTimeFormatter.ofPattern("EEE, d MMMM", Locale.ENGLISH)
private val shortDay = DateTimeFormatter.ofPattern("d MMM", Locale.ENGLISH)
private val shortDayYear = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH)
private val clockTime = DateTimeFormatter.ofPattern("h:mm a", Locale.ENGLISH)

/** "Wed, 23 December", for titles. */
fun LocalDate.title(): String = format(titleDay)
fun LocalDate.long(): String = format(longDay)
fun LocalDate.short(today: LocalDate): String = format(if (year == today.year) shortDay else shortDayYear)

fun LocalDate.relative(today: LocalDate): String = when (val days = ChronoUnit.DAYS.between(this, today)) {
    0L -> "Today"
    1L -> "Yesterday"
    -1L -> "Tomorrow"
    in 2..60 -> "$days days ago"
    else -> short(today)
}

fun Instant.savedLabel(now: Instant): String {
    val local = atZone(ZoneId.systemDefault())
    val time = local.format(clockTime)
    return if (atZone(APP_ZONE).toLocalDate() == now.atZone(APP_ZONE).toLocalDate()) time else "${local.format(shortDay)}, $time"
}

/** "3h 24m", and with seconds in the last hour: "24m 08s". */
fun Duration.countdown(): String {
    val seconds = seconds
    return if (seconds >= 3600) "${seconds / 3600}h ${String.format(Locale.ENGLISH, "%02d", seconds % 3600 / 60)}m"
    else "${seconds / 60}m ${String.format(Locale.ENGLISH, "%02d", seconds % 60)}s"
}

/** "6h 57m", without the seconds, for a title. */
fun Duration.brief(): String = listOfNotNull("${toHours()}h".takeIf { toHours() > 0 }, "${toMinutes() % 60}m").joinToString(" ")

/** The countdown as TalkBack should say it. It leaves out the seconds, which would never stop changing. */
fun Duration.spoken(): String {
    val hours = toHours()
    val minutes = toMinutes() % 60
    return listOfNotNull(
        "$hours ${if (hours == 1L) "hour" else "hours"}".takeIf { hours > 0 },
        "$minutes ${if (minutes == 1L) "minute" else "minutes"}",
    ).joinToString(" ")
}

fun String.sentenceCase(): String = lowercase(Locale.ENGLISH).replaceFirstChar { it.titlecase(Locale.ENGLISH) }
