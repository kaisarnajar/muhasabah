package com.kaisarnajar.muhasabah.data

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.kaisarnajar.muhasabah.data.cache.CacheDatabase
import com.kaisarnajar.muhasabah.data.cache.CachedResource
import com.kaisarnajar.muhasabah.data.repo.HomeRepository
import com.kaisarnajar.muhasabah.data.repo.Resources
import com.kaisarnajar.muhasabah.data.repo.SessionRepository
import com.kaisarnajar.muhasabah.domain.AppClock
import com.kaisarnajar.muhasabah.domain.PrayerStatus
import com.kaisarnajar.muhasabah.domain.prayerStatus
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.KSerializer
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.time.Duration
import java.time.Instant

/** The repositories with a real cache and real HTTP; only the server is scripted. */
@RunWith(RobolectricTestRunner::class)
@Config(application = android.app.Application::class, sdk = [35])
class RepositoryTest {
    @get:Rule val folder = TemporaryFolder()

    private val server = MockWebServer()
    private val now = Instant.parse("2026-12-25T06:00:00Z")
    private val clock = AppClock { now }
    private val dashboard = javaClass.getResource("/dashboard.json")!!.readText()
    private val home = AppJson.decodeFromString<Dashboard>(dashboard)
    private val fajr = home.spiritual.habits.first { it.name == "Fajr" }

    private val reversing = object : TokenCipher {
        override fun encrypt(text: String) = text.reversed()
        override fun decrypt(text: String) = text.reversed()
    }
    private lateinit var tokenFile: File
    private lateinit var database: CacheDatabase
    private lateinit var store: SessionStore
    private lateinit var session: SessionRepository
    private lateinit var repo: HomeRepository
    private var refused: String? = null

    @Before
    fun setUp() = runBlocking {
        server.start()
        tokenFile = File(folder.root, "session.preferences_pb")
        database = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), CacheDatabase::class.java).build()
        store = SessionStore(PreferenceDataStoreFactory.create { tokenFile }, reversing)
        val api = createApi(server.url("/").toString(), { store.session.value?.token }, { refused = it })
        session = SessionRepository(api, store, clock) { database.cache().clear() }
        val resources = object : Resources {
            override fun <T : Any> create(key: String, serializer: KSerializer<T>, fetch: suspend () -> T) =
                CachedResource(key, serializer, database.cache(), store.session, clock::now, fetch)
        }
        repo = HomeRepository(api, resources, clock)
        store.save(Session("secret-token", now + Duration.ofDays(30), home.user))
    }

    @After
    fun tearDown() {
        database.close()
        server.close()
    }

    private fun answer(code: Int, body: String) = server.enqueue(MockResponse(code, body = body))
    private suspend fun shown() = repo.dashboard.data.first()!!.value.spiritual.habits.first { it.id == fajr.id }.prayerStatus

    @Test
    fun `a saved prayer is shown and sent to the server`() = runBlocking {
        repo.dashboard.save(home)
        val saved = home.spiritual.copy(habits = home.spiritual.habits.map { if (it.id == fajr.id) it.copy(isCompleted = true, prayedWithJamaat = true) else it })
        answer(200, AppJson.encodeToString(saved))
        assertTrue(repo.setPrayer(home.date, fajr.id, PrayerStatus.JAMAAT) is ApiResult.Ok)
        assertEquals(PrayerStatus.JAMAAT, shown())
        val request = server.takeRequest()
        assertEquals("PUT", request.method)
        assertEquals("/api/v1/spiritual/days/${home.date}/habits/${fajr.id}", request.url.encodedPath)
        assertEquals("""{"status":"JAMAAT"}""", request.body?.utf8())
        assertEquals("Bearer secret-token", request.headers["Authorization"])
    }

    @Test
    fun `a prayer that couldn't be saved goes back to what it was`() = runBlocking {
        repo.dashboard.save(home)
        val before = shown()
        answer(500, """{"error":{"code":"INTERNAL","message":"Try later"}}""")
        val result = repo.setPrayer(home.date, fajr.id, if (before == PrayerStatus.NONE) PrayerStatus.JAMAAT else PrayerStatus.NONE)
        assertEquals("Try later", (result as ApiResult.Err).message)
        assertEquals(before, shown())
    }

    @Test
    fun `a task that couldn't be saved goes back to what it was`() = runBlocking {
        repo.dashboard.save(home)
        val task = home.tasks.first()
        server.close()
        val result = repo.setTaskDone(task.id, !task.isCompleted)
        assertTrue((result as ApiResult.Err).isOffline)
        assertEquals(task, repo.dashboard.get()!!.tasks.first())
    }

    @Test
    fun `saved data stays when a refresh fails`() = runBlocking {
        answer(200, dashboard)
        repo.dashboard.refresh()
        answer(503, "")
        assertTrue(repo.dashboard.refresh() is ApiResult.Err)
        assertEquals(home, repo.dashboard.data.first()!!.value)
        assertEquals(now, repo.dashboard.data.first()!!.savedAt)
    }

    @Test
    fun `a refused token is reported, and ends only its own session`() = runBlocking {
        answer(401, """{"error":{"code":"UNAUTHORIZED","message":"Sign in"}}""")
        repo.dashboard.refresh()
        assertEquals("secret-token", refused)
        session.expire("an-older-token")
        assertNotNull(store.session.value)
        session.expire("secret-token")
        assertNull(store.session.value)
    }

    @Test
    fun `signing out leaves nothing on the phone`() = runBlocking {
        repo.dashboard.save(home)
        session.signOut()
        assertNull(repo.dashboard.get())
        store.load(now)
        assertNull(store.session.value)
        assertFalse(tokenFile.readText(Charsets.ISO_8859_1).contains("secret-token".reversed()))
    }

    @Test
    fun `a session survives a restart, encrypted, until it expires`() = runBlocking {
        assertFalse(tokenFile.readText(Charsets.ISO_8859_1).contains("secret-token"))
        store.load(now)
        assertEquals("secret-token", store.session.value?.token)
        store.load(now + Duration.ofDays(30))
        assertNull(store.session.value)
    }

    @Test
    fun `only a token older than a week is renewed`() = runBlocking {
        session.renewIfNeeded()
        assertEquals(0, server.requestCount)
        store.save(Session("old", now + Duration.ofDays(20), home.user))
        answer(200, AppJson.encodeToString(LoginResponse("new", now + Duration.ofDays(30), home.user)))
        session.renewIfNeeded()
        assertEquals("new", store.session.value?.token)
    }
}
