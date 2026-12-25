package com.kaisarnajar.muhasabah.system

import android.Manifest
import android.annotation.SuppressLint
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationChannelCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.kaisarnajar.muhasabah.MainActivity
import com.kaisarnajar.muhasabah.R

/** Notifications never show money, journal or recovery data: only a prayer's name, or that the timer is done. */
class Notifier(private val context: Context) {
    private val manager = NotificationManagerCompat.from(context)

    val allowed: Boolean
        get() = manager.areNotificationsEnabled() && (
            Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
            )

    fun prayer(name: String, time: String) = show(1, PRAYERS, "Prayer times", "It's time for $name", "$time. Tap to check in.", true)

    fun focusDone(minutes: Int, sound: Boolean) = show(
        2, if (sound) FOCUS else FOCUS_SILENT, if (sound) "Focus timer" else "Focus timer, silent",
        "Focus session complete", "${if (minutes == 1) "1 minute" else "$minutes minutes"} well spent. Take a short break.", sound,
    )

    fun clear() = manager.cancelAll()

    @SuppressLint("MissingPermission") // Asked just above.
    private fun show(id: Int, channel: String, channelName: String, title: String, text: String, sound: Boolean) {
        if (!allowed) return
        val importance = if (sound) NotificationManagerCompat.IMPORTANCE_HIGH else NotificationManagerCompat.IMPORTANCE_LOW
        manager.createNotificationChannel(NotificationChannelCompat.Builder(channel, importance).setName(channelName).build())
        val open = PendingIntent.getActivity(
            context, id, Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK), PendingIntent.FLAG_IMMUTABLE,
        )
        manager.notify(
            id,
            NotificationCompat.Builder(context, channel)
                .setSmallIcon(R.drawable.ic_notification)
                .setContentTitle(title).setContentText(text)
                .setContentIntent(open).setAutoCancel(true)
                .setCategory(NotificationCompat.CATEGORY_REMINDER)
                .build(),
        )
    }

    private companion object {
        const val PRAYERS = "prayers"
        const val FOCUS = "focus"
        const val FOCUS_SILENT = "focus_silent"
    }
}
