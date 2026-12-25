package com.kaisarnajar.muhasabah.system

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.AlarmManagerCompat
import androidx.core.content.getSystemService

enum class Alarm { PRAYER, FOCUS }

/** Wakes the app at a moment. Without the exact alarm permission Android may be up to an hour late. */
class Alarms(private val context: Context) {
    private val manager = context.getSystemService<AlarmManager>()

    val canBeExact: Boolean get() = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || manager?.canScheduleExactAlarms() == true

    fun set(alarm: Alarm, atMillis: Long, extra: String? = null) {
        val intent = pending(alarm, extra)
        val alarms = manager ?: return
        if (canBeExact) {
            // The permission can be taken away between the question and the answer.
            val set = runCatching { AlarmManagerCompat.setExactAndAllowWhileIdle(alarms, AlarmManager.RTC_WAKEUP, atMillis, intent) }
            if (set.isSuccess) return
        }
        AlarmManagerCompat.setAndAllowWhileIdle(alarms, AlarmManager.RTC_WAKEUP, atMillis, intent)
    }

    fun cancel(alarm: Alarm) {
        manager?.cancel(pending(alarm, null))
    }

    private fun pending(alarm: Alarm, extra: String?): PendingIntent = PendingIntent.getBroadcast(
        context, alarm.ordinal,
        Intent(context, AlarmReceiver::class.java).setAction(alarm.name).putExtra(EXTRA, extra),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    companion object {
        const val EXTRA = "extra"
    }
}
