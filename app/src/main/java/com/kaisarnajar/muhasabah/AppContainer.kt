package com.kaisarnajar.muhasabah

import android.content.Context
import androidx.datastore.preferences.preferencesDataStore
import androidx.room.Room
import com.kaisarnajar.muhasabah.data.KeystoreTokenCipher
import com.kaisarnajar.muhasabah.data.MuhasabahApi
import com.kaisarnajar.muhasabah.data.SessionStore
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
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.serialization.KSerializer

private val Context.sessionDataStore by preferencesDataStore(name = "session")

/** The app's dependencies, made once. */
class AppContainer(context: Context) {
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    val clock = AppClock()

    private val sessionStore = SessionStore(context.sessionDataStore, KeystoreTokenCipher())
    private val database = Room.databaseBuilder(context, CacheDatabase::class.java, "cache.db")
        // Only copies of what the server has, so a new version may simply start over.
        .fallbackToDestructiveMigration(dropAllTables = true)
        .build()

    private val api: MuhasabahApi = createApi(
        baseUrl = BuildConfig.BASE_URL,
        token = { sessionStore.session.value?.token },
        onUnauthorized = { refused -> scope.launch { session.expire(refused) } },
    )

    private val resources = object : Resources {
        override fun <T : Any> create(key: String, serializer: KSerializer<T>, fetch: suspend () -> T) =
            CachedResource(key, serializer, database.cache(), sessionStore.session, clock::now, fetch)
    }

    val session: SessionRepository = SessionRepository(api, sessionStore, clock, clearAccountData = { database.cache().clear() })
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

    /** False until it is known whether someone is signed in. */
    val ready = MutableStateFlow(false)

    suspend fun start() {
        sessionStore.load(clock.now())
        ready.value = true
        scope.launch { session.renewIfNeeded() }
    }
}
