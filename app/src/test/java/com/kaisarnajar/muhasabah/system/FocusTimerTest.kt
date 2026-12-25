package com.kaisarnajar.muhasabah.system

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.kaisarnajar.muhasabah.data.AppJson
import com.kaisarnajar.muhasabah.data.Dashboard
import com.kaisarnajar.muhasabah.data.DeviceStore
import com.kaisarnajar.muhasabah.data.Session
import com.kaisarnajar.muhasabah.data.cache.CacheDatabase
import com.kaisarnajar.muhasabah.data.cache.CachedResource
import com.kaisarnajar.muhasabah.data.createApi
import com.kaisarnajar.muhasabah.data.repo.Lists
import com.kaisarnajar.muhasabah.data.repo.Resources
import com.kaisarnajar.muhasabah.data.repo.body
import com.kaisarnajar.muhasabah.domain.AppClock
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.KSerializer
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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

/** The timer and the lists it saves to, with a moved clock and a scripted server. */
@RunWith(RobolectricTestRunner::class)
@Config(application = android.app.Application::class, sdk = [35])
class FocusTimerTest {
    @get:Rule val folder = TemporaryFolder()

    private var now = 1_000_000L
    private val events = mutableListOf<String>()
    private val server = MockWebServer()
    private lateinit var database: CacheDatabase
    private lateinit var store: DeviceStore
    private lateinit var lists: Lists
    private lateinit var timer: FocusTimer

    private val effects = object : FocusEffects {
        override fun wakeAt(millis: Long) { events += "wake $millis" }
        override fun stopWaking() { events += "stop" }
        override fun finished(minutes: Int, sound: Boolean) { events += "finished $minutes" }
        override fun saveLater() { events += "later" }
    }

    @Before
    fun setUp() {
        server.start()
        database = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), CacheDatabase::class.java).build()
        val user = AppJson.decodeFromString<Dashboard>(javaClass.getResource("/dashboard.json")!!.readText()).user
        val session = MutableStateFlow<Session?>(Session("t", Instant.EPOCH + Duration.ofDays(99_999), user))
        val resources = object : Resources {
            override fun <T : Any> create(key: String, serializer: KSerializer<T>, fetch: suspend () -> T) =
                CachedResource(key, serializer, database.cache(), session, Instant::now, fetch)
        }
        lists = Lists(createApi(server.url("/").toString(), { "t" }, {}), resources, AppClock { Instant.ofEpochMilli(now) }) {}
        store = DeviceStore(PreferenceDataStoreFactory.create { File(folder.root, "device.preferences_pb") })
        timer = FocusTimer(store, lists, effects) { now }
    }

    @After
    fun tearDown() {
        database.close()
        server.close()
    }

    private suspend fun focus() = store.get().focus
    private fun pass(minutes: Int) { now += minutes * 60_000L }
    private fun saved(id: Int, minutes: Int, label: String = "Read") =
        server.enqueue(MockResponse(201, body = """{"id":$id,"duration":$minutes,"label":"$label","completedAt":"2026-12-25T06:00:00Z"}"""))

    @Test
    fun `a session ends by the clock, is saved once and announced once`() = runBlocking {
        lists.focus.list.save(emptyList())
        timer.edit(minutes = 15, label = " Read ")
        timer.start()
        pass(14)
        timer.finishIfDue()
        assertTrue(focus().active)
        pass(60)
        saved(1, 15)
        timer.finishIfDue()
        timer.finishIfDue()
        assertEquals(1, events.count { it == "finished 15" })
        assertEquals("""{"duration":15,"label":"Read"}""", server.takeRequest().body?.utf8())
        assertEquals(1, server.requestCount)
        assertEquals(listOf(15), lists.focus.list.get()?.map { it.duration })
    }

    @Test
    fun `time stands still while paused`() = runBlocking {
        timer.start()
        pass(10)
        timer.pause()
        pass(500)
        timer.finishIfDue()
        assertEquals(15 * 60_000L, focus().left(now))
        timer.start()
        assertEquals("wake ${now + 15 * 60_000L}", events.last())
    }

    @Test
    fun `the length is fixed while it runs`() = runBlocking {
        timer.start()
        timer.edit(minutes = 60)
        assertEquals(25, focus().minutes)
    }

    @Test
    fun `finishing early saves the minutes so far, and at least one`() = runBlocking {
        timer.start()
        pass(7)
        saved(1, 7)
        timer.finishEarly()
        timer.start()
        saved(2, 1)
        timer.finishEarly()
        assertEquals(listOf(7, 1), listOf(server.takeRequest(), server.takeRequest()).map { Regex("\\d+").find(it.body!!.utf8())!!.value.toInt() })
    }

    @Test
    fun `a session that can't be sent stays on the phone until it can`() = runBlocking {
        timer.start()
        pass(25)
        server.enqueue(MockResponse(503))
        timer.finishIfDue()
        assertEquals("later", events.last())
        assertEquals(1, focus().unsaved.size)
        saved(1, 25)
        assertTrue(timer.save())
        assertEquals(0, focus().unsaved.size)
    }

    @Test
    fun `after a restart of the phone the alarm is set again`() = runBlocking {
        timer.start()
        events.clear()
        timer.wakeAgain()
        assertEquals(listOf("wake ${focus().endsAt}"), events)
    }

    @Test
    fun `a record that is gone on the server is gone here too, one that can't be reached stays`() = runBlocking {
        lists.focus.list.save(emptyList())
        saved(5, 25)
        lists.focus.create(body("duration" to 25))
        server.enqueue(MockResponse(500))
        lists.focus.delete(5)
        assertFalse(lists.focus.list.get().isNullOrEmpty())
        server.enqueue(MockResponse(404))
        lists.focus.delete(5)
        assertTrue(lists.focus.list.get().isNullOrEmpty())
    }
}
