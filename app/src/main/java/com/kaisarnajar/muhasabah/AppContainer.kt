package com.kaisarnajar.muhasabah

import android.content.Context
import androidx.datastore.preferences.preferencesDataStore
import androidx.room.Room
import com.kaisarnajar.muhasabah.data.DeviceStore
import com.kaisarnajar.muhasabah.data.KeystoreTokenCipher
import com.kaisarnajar.muhasabah.data.MuhasabahApi
import com.kaisarnajar.muhasabah.data.SessionStore
import com.kaisarnajar.muhasabah.data.TokenCipher
import com.kaisarnajar.muhasabah.data.StaticContent
import com.kaisarnajar.muhasabah.data.cache.CacheDatabase
import com.kaisarnajar.muhasabah.data.cache.CachedResource
import com.kaisarnajar.muhasabah.data.createApi
import com.kaisarnajar.muhasabah.data.repo.AccountRepository
import com.kaisarnajar.muhasabah.data.repo.HomeRepository
import com.kaisarnajar.muhasabah.data.repo.Lists
import com.kaisarnajar.muhasabah.data.repo.Resources
import com.kaisarnajar.muhasabah.data.repo.SessionRepository
import com.kaisarnajar.muhasabah.domain.AppClock
import com.kaisarnajar.muhasabah.system.Alarm
import com.kaisarnajar.muhasabah.system.Alarms
import com.kaisarnajar.muhasabah.system.AndroidFocusEffects
import com.kaisarnajar.muhasabah.system.FocusTimer
import com.kaisarnajar.muhasabah.system.Notifier
import com.kaisarnajar.muhasabah.system.Reminders
import com.kaisarnajar.muhasabah.ui.lock.AppLock
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.serialization.KSerializer

private val Context.sessionDataStore by preferencesDataStore(name = "session")
private val Context.deviceDataStore by preferencesDataStore(name = "device")

/** The app's dependencies, made once. */
/** The server and the cipher are only given by tests. */
class AppContainer(context: Context, baseUrl: String = BuildConfig.BASE_URL, cipher: TokenCipher = KeystoreTokenCipher()) {
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    val clock = AppClock()

    private val sessionStore = SessionStore(context.sessionDataStore, cipher)
    private val database = Room.databaseBuilder(context, CacheDatabase::class.java, "cache.db")
        // Only copies of what the server has, so a new version may simply start over.
        .fallbackToDestructiveMigration(dropAllTables = true)
        .build()

    private val api: MuhasabahApi = createApi(
        baseUrl = baseUrl,
        token = { sessionStore.session.value?.token },
        onUnauthorized = { refused -> scope.launch { session.expire(refused) } },
    )

    private val resources = object : Resources {
        override fun <T : Any> create(key: String, serializer: KSerializer<T>, fetch: suspend () -> T) =
            CachedResource(key, serializer, database.cache(), sessionStore.session, clock::now, fetch)
    }

    val session: SessionRepository = SessionRepository(api, sessionStore, clock, clearAccountData = ::clearAccountData)
    val home = HomeRepository(api, resources, clock)
    // Home shows a part of every list, so it follows each change.
    val lists = Lists(api, resources, clock) { scope.launch { home.dashboard.refresh() } }
    val account = AccountRepository(api, sessionStore, resources) {
        scope.launch {
            home.prayerTimes.refresh()
            home.dashboard.refresh()
        }
    }
    val content = StaticContent(context.assets)

    val device = DeviceStore(context.deviceDataStore)
    val notifier = Notifier(context)
    val alarms = Alarms(context)
    val reminders = Reminders(context, device, home, clock, alarms, notifier)
    val focus = FocusTimer(device, lists, AndroidFocusEffects(context, alarms, notifier))
    val lock = AppLock()

    /** False until it is known whether someone is signed in. */
    val ready = MutableStateFlow(false)

    suspend fun start() {
        sessionStore.load(clock.now())
        ready.value = true
        scope.launch { session.renewIfNeeded() }
        // The widget and the next alarm follow whatever the app learns.
        scope.launch {
            combine(home.dashboard.data.map { it?.value?.spiritual }, home.prayerTimes.data, session.session) { day, times, session ->
                Triple(day, times?.value, session?.user?.id)
            }.distinctUntilChanged().collectLatest {
                delay(500)
                reminders.updateWidget()
                if (it.third != null) reminders.schedule()
            }
        }
    }

    fun scheduleReminders() {
        scope.launch { reminders.schedule() }
    }

    private suspend fun clearAccountData() {
        database.cache().clear()
        device.clear()
        Alarm.entries.forEach(alarms::cancel)
        notifier.clear()
        reminders.updateWidget()
        reminders.schedule()
    }
}
