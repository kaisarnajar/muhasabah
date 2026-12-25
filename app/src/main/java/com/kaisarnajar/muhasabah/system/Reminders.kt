package com.kaisarnajar.muhasabah.system

import android.content.Context
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.updateAll
import com.kaisarnajar.muhasabah.data.DeviceStore
import com.kaisarnajar.muhasabah.data.repo.HomeRepository
import com.kaisarnajar.muhasabah.domain.APP_ZONE
import com.kaisarnajar.muhasabah.domain.AppClock
import com.kaisarnajar.muhasabah.domain.NextPrayer
import com.kaisarnajar.muhasabah.domain.Prayer
import com.kaisarnajar.muhasabah.domain.PrayerSchedule
import com.kaisarnajar.muhasabah.domain.formatTime
import com.kaisarnajar.muhasabah.domain.toDayTimes
import com.kaisarnajar.muhasabah.widget.PrayerWidget
import java.time.Instant

/** What the next alarm is for. [announce] is false when only the widget changes then. */
data class NextAlarm(val at: Instant, val prayer: Prayer?, val announce: Boolean)

/** The next moment to wake: the next prayer that is to be announced, or anything that changes the widget. */
fun nextAlarm(schedule: PrayerSchedule, now: Instant, reminders: Set<Prayer>, widget: Boolean): NextAlarm? {
    val upcoming = generateSequence(schedule.next(now)) { schedule.next(it.at.toInstant()) }
    val prayer: NextPrayer? = upcoming.take(Prayer.entries.size + 1).firstOrNull { widget || it.prayer in reminders }
    val alarm = prayer?.let { NextAlarm(it.at.toInstant(), it.prayer, it.prayer in reminders) }
    if (!widget) return alarm
    val midnight = now.atZone(APP_ZONE).toLocalDate().plusDays(1).atStartOfDay(APP_ZONE).toInstant()
    return if (alarm == null || midnight < alarm.at) NextAlarm(midnight, null, false) else alarm
}

/** Prayer reminders and the widget, which both follow the prayer times. One alarm is set at a time. */
class Reminders(
    private val context: Context,
    private val store: DeviceStore,
    private val home: HomeRepository,
    private val clock: AppClock,
    private val alarms: Alarms,
    private val notifier: Notifier,
) {
    suspend fun schedule() {
        val times = home.prayerTimes.get()?.days?.map { it.toDayTimes() }.orEmpty()
        val widget = hasWidget()
        val reminders = store.get().reminders
        val next = nextAlarm(PrayerSchedule(times), clock.now(), reminders, widget)
        if (next == null) alarms.cancel(Alarm.PRAYER)
        else alarms.set(Alarm.PRAYER, next.at.toEpochMilli(), next.prayer?.name.takeIf { next.announce })
        if (widget || reminders.isNotEmpty()) DailyRefreshWorker.start(context) else DailyRefreshWorker.stop(context)
    }

    /** The alarm went off. [prayer] is set when it is one to announce. */
    suspend fun onAlarm(prayer: Prayer?) {
        if (prayer != null && prayer in store.get().reminders) {
            val today = home.prayerTimes.get()?.days?.map { it.toDayTimes() }?.find { it.date == clock.now().atZone(it.zone).toLocalDate() }
            notifier.prayer(prayer.habit, today?.time(prayer.timing)?.let(::formatTime) ?: "Now")
        }
        updateWidget()
        schedule()
    }

    suspend fun updateWidget() {
        if (hasWidget()) PrayerWidget().updateAll(context)
    }

    private suspend fun hasWidget() = runCatching { GlanceAppWidgetManager(context).getGlanceIds(PrayerWidget::class.java).isNotEmpty() }.getOrDefault(false)
}
