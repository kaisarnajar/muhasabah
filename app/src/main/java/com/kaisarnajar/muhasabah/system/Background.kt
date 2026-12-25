package com.kaisarnajar.muhasabah.system

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.kaisarnajar.muhasabah.AppContainer
import com.kaisarnajar.muhasabah.MuhasabahApp
import com.kaisarnajar.muhasabah.data.ApiResult
import com.kaisarnajar.muhasabah.domain.Prayer
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import java.util.concurrent.TimeUnit

/** The app's container, once it knows who is signed in. */
private suspend fun Context.container(): AppContainer = (applicationContext as MuhasabahApp).container.also { it.ready.first { ready -> ready } }

/** Does a short piece of work for a broadcast before Android puts the app to sleep again. */
private fun BroadcastReceiver.work(context: Context, block: suspend (AppContainer) -> Unit) {
    val pending = goAsync()
    (context.applicationContext as MuhasabahApp).container.scope.launch {
        try {
            withTimeoutOrNull(8_000) { block(context.container()) }
        } finally {
            pending.finish()
        }
    }
}

class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) = work(context) { app ->
        if (app.session.session.value == null) return@work
        when (intent.action) {
            Alarm.PRAYER.name -> app.reminders.onAlarm(Prayer.entries.find { it.name == intent.getStringExtra(Alarms.EXTRA) })
            Alarm.FOCUS.name -> app.focus.finishIfDue()
        }
    }
}

/** Android forgets alarms on a restart, and they are wrong after the time or the time zone changes. */
class SystemReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action !in ACTIONS) return
        work(context) { app ->
            if (app.session.session.value == null) return@work
            app.reminders.updateWidget()
            app.reminders.schedule()
            app.focus.wakeAgain()
        }
    }

    private companion object {
        val ACTIONS = setOf(
            Intent.ACTION_BOOT_COMPLETED, Intent.ACTION_MY_PACKAGE_REPLACED, Intent.ACTION_TIME_CHANGED, Intent.ACTION_TIMEZONE_CHANGED,
            "android.app.action.SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED",
        )
    }
}

private val online = Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()

/** Fetches the coming month of prayer times once a day, so reminders and the widget stay right without opening the app. */
class DailyRefreshWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val app = applicationContext.container()
        if (app.session.session.value == null) return Result.success()
        app.session.renewIfNeeded()
        val result = app.home.prayerTimes.refresh()
        app.home.dashboard.refresh()
        app.reminders.updateWidget()
        app.reminders.schedule()
        return if ((result as? ApiResult.Err)?.isOffline == true) Result.retry() else Result.success()
    }

    companion object {
        private const val NAME = "daily-refresh"

        fun start(context: Context) {
            val request = PeriodicWorkRequestBuilder<DailyRefreshWorker>(1, TimeUnit.DAYS).setConstraints(online).build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(NAME, ExistingPeriodicWorkPolicy.KEEP, request)
        }

        fun stop(context: Context) {
            WorkManager.getInstance(context).cancelUniqueWork(NAME)
        }
    }
}

/** Saves a focus session that ended without a connection. */
class SaveFocusWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val app = applicationContext.container()
        if (app.session.session.value == null) return Result.success()
        return if (app.focus.save()) Result.success() else Result.retry()
    }

    companion object {
        fun start(context: Context) {
            // KEEP: this is also called from inside the running worker, which retries by itself.
            WorkManager.getInstance(context).enqueueUniqueWork(
                "save-focus", ExistingWorkPolicy.KEEP, OneTimeWorkRequestBuilder<SaveFocusWorker>().setConstraints(online).build(),
            )
        }
    }
}
