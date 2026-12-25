package com.kaisarnajar.muhasabah.ui

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import com.kaisarnajar.muhasabah.data.ApiResult
import com.kaisarnajar.muhasabah.data.Book
import com.kaisarnajar.muhasabah.data.Document
import com.kaisarnajar.muhasabah.data.Folder
import com.kaisarnajar.muhasabah.data.Note
import com.kaisarnajar.muhasabah.data.Record
import com.kaisarnajar.muhasabah.data.SpiritualDay
import com.kaisarnajar.muhasabah.data.repo.Records
import com.kaisarnajar.muhasabah.domain.CALCULATION_METHODS
import com.kaisarnajar.muhasabah.domain.monday
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeNotNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Adds, changes and deletes one of everything through the real API, and reads it back. It only runs against a web
 * server on this computer with seeded test data: `LOCAL_SERVER=http://127.0.0.1:3000 ./gradlew testDebugUnitTest`.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(application = android.app.Application::class, sdk = [35], qualifiers = "w411dp-h891dp-xhdpi")
class LocalServerTest : AppTest() {
    private val name = "Test ${System.nanoTime()}"
    private val lists get() = container.lists

    @Before
    fun setUp() {
        val server = System.getenv("LOCAL_SERVER")
        assumeNotNull(server)
        check(server.startsWith("http://127.0.0.1:") || server.startsWith("http://localhost:")) { "Only for a server on this computer" }
        open(server)
        signIn("test2@example.com", "password123")
        waitFor(hasContentDescription("Alerts", substring = true))
    }

    /** What the server has now, not what the phone thinks. */
    private fun <T : Record> Records<T>.server(): List<T> = runBlocking {
        assertTrue("$path could not be read", list.refresh() is ApiResult.Ok)
        list.get()!!
    }
    private fun <T : Record> Records<T>.waitFor(match: (T) -> Boolean): T {
        until { server().any(match) }
        return server().first(match)
    }
    private fun <T : Record> Records<T>.waitGone(match: (T) -> Boolean) = until { server().none(match) }

    /** Saves, and waits for the form to close, as what is behind it can't be pressed before. */
    private fun save() {
        press("Save")
        until { !shown(button("Save")) && !shown(button("Saving")) }
    }

    private fun more(screen: String) {
        press("More")
        find(button(screen))
        press(screen)
    }
    private fun option(about: String, item: String) {
        find(hasContentDescription("Options for $about"))
        pressIcon("Options for $about")
        press(item)
    }
    private fun delete(about: String, item: String = "Delete") {
        option(about, item)
        press("Delete")
    }

    @Test
    fun transactions() {
        press("Money")
        pressIcon("Add transaction")
        type("Amount", "12.50")
        type("What for", name)
        save()
        assertEquals("12.50", lists.transactions.waitFor { it.description == name }.amount.setScale(2).toPlainString())
        find(button(name))
        press(name)
        type("Amount", "0.99")
        save()
        lists.transactions.waitFor { it.description == name && it.amount.toPlainString() == "0.99" }
        press(name)
        pressIcon("Delete")
        press("Delete")
        lists.transactions.waitGone { it.description == name }
    }

    @Test
    fun ledger() {
        press("Money")
        press("Ledger")
        pressIcon("Add person")
        type("Name", name)
        save()
        lists.people.waitFor { it.name == name }
        find(button(name))
        press(name)
        pressIcon("Add record")
        type("Amount", "40")
        save()
        val record = lists.people.waitFor { it.name == name && it.records.size == 1 }.records.single()
        press(hasContentDescription("Options for", substring = true))
        press("Mark as paid")
        lists.people.waitFor { it.name == name && it.records.single() != record }
        press(hasContentDescription("Options for", substring = true))
        press("Delete")
        press("Delete")
        lists.people.waitFor { it.name == name && it.records.isEmpty() }
        pressIcon("Delete $name")
        press("Delete")
        lists.people.waitGone { it.name == name }
    }

    @Test
    fun tasks() {
        press("Tasks")
        pressIcon("Add task")
        type("Task", name)
        save()
        lists.tasks.waitFor { it.title == name }
        find(hasText(name))
        press(name)
        lists.tasks.waitFor { it.title == name && it.isCompleted }
        delete(name)
        lists.tasks.waitGone { it.title == name }
    }

    @Test
    fun weekendTasks() {
        press("Tasks")
        press("Weekend")
        pressIcon("Add weekend task")
        type("Task", name)
        save()
        val id = lists.weekendTasks.waitFor { it.title == name }.id
        val monday = lists.today().monday.minusWeeks(1)
        val mark = hasContentDescription("$name, week of ${monday.short(lists.today())}", substring = true)
        find(mark)
        for ((choice, status) in listOf("Done" to "DONE", "Not done" to "UNDONE", "Clear mark" to null)) {
            press(mark)
            press(choice)
            lists.weekendTasks.waitFor { task -> task.id == id && task.logs.find { it.weekStartDate == monday }?.status == status }
        }
        delete(name)
        lists.weekendTasks.waitGone { it.title == name }
    }

    @Test
    fun trackers() {
        press("Tasks")
        press("Regular care")
        pressIcon("Add tracker")
        type("What comes round again?", name)
        save()
        val id = lists.trackers.waitFor { it.title == name }.id
        runBlocking { assertTrue(lists.setTrackerDate(id, lists.today()) is ApiResult.Ok) }
        assertEquals(lists.today(), lists.trackers.waitFor { it.id == id }.lastDone)
        option(name, "Clear date")
        lists.trackers.waitFor { it.id == id && it.lastDone == null }
        delete(name)
        lists.trackers.waitGone { it.id == id }
    }

    @Test
    fun goals() {
        more("Goals")
        pressIcon("Add goal")
        type("Goal", name)
        save()
        val id = lists.goals.waitFor { it.title == name }.id
        option(name, "Edit")
        type("Progress in percent", "40")
        save()
        lists.goals.waitFor { it.id == id && it.progress == 40 }
        option(name, "Make main goal")
        lists.goals.waitFor { it.id == id && it.isTopGoal }
        runBlocking { assertTrue(lists.setGoalDone(id, true) is ApiResult.Ok) }
        lists.goals.waitFor { it.id == id && it.isCompleted }
        delete(name)
        lists.goals.waitGone { it.id == id }
    }

    @Test
    fun journal() {
        more("Journal")
        pressIcon("Write entry")
        type("Project (optional)", name)
        type("What happened", "It worked.")
        save()
        val id = lists.journal.waitFor { it.content == "It worked." }.id
        press(hasContentDescription("Options for", substring = true))
        press("Pin to top")
        lists.journal.waitFor { it.id == id && it.isPinned }
        press(hasContentDescription("Options for", substring = true))
        press("Edit")
        type("What happened", "It worked twice.")
        save()
        lists.journal.waitFor { it.id == id && it.content == "It worked twice." && it.isPinned }
        runBlocking { assertTrue(lists.journal.delete(id) is ApiResult.Ok) }
        lists.journal.waitGone { it.id == id }
    }

    private fun library(screen: String, one: String, items: Records<*>, folders: Records<Folder>, link: String?, title: (Record) -> String) {
        more(screen)
        pressIcon("New folder")
        type("Name", "Folder $name")
        save()
        folders.waitFor { it.name == "Folder $name" }
        pressIcon("Add $one")
        type("Title", name)
        if (link != null) type(link, "https://example.com/a") else type("Note", "test text")
        save()
        items.waitFor { title(it) == name }
        option(name, "Edit")
        type("Title", "$name changed")
        save()
        items.waitFor { title(it) == "$name changed" }
        delete("$name changed")
        items.waitGone { title(it) == "$name changed" }
        option("Folder $name", "Rename")
        type("Name", "Shelf $name")
        save()
        folders.waitFor { it.name == "Shelf $name" }
        delete("Shelf $name", "Delete folder")
        folders.waitGone { it.name == "Shelf $name" }
    }

    @Test
    fun notes() = library("Notes", "note", lists.notes, lists.noteFolders, null) { (it as Note).title }

    @Test
    fun books() = library("Books", "book", lists.books, lists.bookFolders, "Link (optional)") { (it as Book).title }

    @Test
    fun documents() = library("Documents", "document", lists.documents, lists.documentFolders, "Link") { (it as Document).title }

    @Test
    fun fitness() {
        more("Fitness")
        pressIcon("Add workout")
        type("Minutes", "31")
        type("Notes (optional)", name)
        save()
        val log = lists.fitness.waitFor { it.notes == name }
        assertEquals(31, log.duration)
        find(hasContentDescription("Options for ${log.activity}", substring = true))
        press(hasContentDescription("Options for ${log.activity}", substring = true))
        press("Edit")
        type("Minutes", "32")
        save()
        until { lists.fitness.server().any { it.duration == 32 } }
        runBlocking { assertTrue(lists.fitness.delete(log.id) is ApiResult.Ok) }
        lists.fitness.waitGone { it.id == log.id }
    }

    @Test
    fun recovery() {
        more("Recovery")
        pressIcon("Add log")
        type("Notes (optional)", name)
        save()
        val log = lists.relapses.waitFor { it.notes == name }
        find(hasContentDescription("Options for", substring = true))
        press(hasContentDescription("Options for", substring = true))
        press("Edit")
        type("Notes (optional)", "$name changed")
        save()
        lists.relapses.waitFor { it.id == log.id && it.notes == "$name changed" && it.date == log.date }
        runBlocking { assertTrue(lists.relapses.delete(log.id) is ApiResult.Ok) }
        lists.relapses.waitGone { it.id == log.id }
    }

    @Test
    fun duas() {
        press("Deen")
        press("Duas")
        pressIcon("Add dua")
        type("Title", name)
        type("Dua", "test text")
        save()
        lists.duas.waitFor { it.title == name }
        option(name, "Edit")
        type("Translation (optional)", "changed")
        save()
        lists.duas.waitFor { it.title == name && it.translation == "changed" }
        delete(name)
        lists.duas.waitGone { it.title == name }
    }

    @Test
    fun habits() {
        press("Deen")
        find(button("Edit"))
        press("Edit")
        pressIcon("Add habit")
        type("Habit", name)
        save()
        lists.habits.waitFor { it.name == name }
        delete(name)
        lists.habits.waitGone { it.name == name }
    }

    private fun day(): SpiritualDay = runBlocking {
        val day = container.home.day(lists.today())
        assertTrue(day.refresh() is ApiResult.Ok)
        day.get()!!
    }

    @Test
    fun checkIn() {
        press("Deen")
        press(hasContentDescription("Fajr", substring = true) and SemanticsMatcher.keyIsDefined(SemanticsActions.OnClick))
        press(hasContentDescription("Fajr: With jama'at"))
        until { day().habits.first { it.name == "Fajr" }.let { it.isCompleted && it.prayedWithJamaat } }
        press(hasContentDescription("Fajr: Not yet"))
        until { !day().habits.first { it.name == "Fajr" }.isCompleted }
        press(hasText("Add") or hasText("Change"))
        type("To verse", "3")
        save()
        until { day().quranMemorization.contains("\"toVerse\":3") }
        press("Change")
        press("Clear")
        until { !shown(field("To verse")) }
        until { day().quranMemorization.isEmpty() }
        type("Shortcomings", name)
        save()
        until { day().shortcomings == name }
    }

    @Test
    fun prayerSettings() {
        more("Settings")
        press(hasText(CALCULATION_METHODS.values.first(), substring = true))
        type("Name of the place", name)
        type("Latitude", "34.0837")
        type("Longitude", "74.7973")
        save()
        until { runBlocking { container.account.refreshUser() }; container.session.session.value?.user?.settings?.locationName == name }
        assertEquals(34.0837, container.session.session.value!!.user.settings.latitude!!, 0.0)
        until { runBlocking { container.home.prayerTimes.refresh() is ApiResult.Ok } }
    }

    @Test
    fun timetable() {
        more("Timetable")
        pressIcon("Edit timetable")
        type("From Isha till sleep", name)
        save()
        until { runBlocking { container.account.timetable.refresh(); container.account.timetable.get()?.toString().orEmpty().contains(name) } }
    }

    @Test
    fun settings() {
        more("Settings")
        press(hasText("test2@example.com", substring = true))
        type("Name", name)
        save()
        until { runBlocking { container.account.refreshUser() }; container.session.session.value?.user?.name == name }
        assertNotNull(container.session.session.value)
        find(button("Sign out"))
        press("Sign out")
        waitFor(hasText("Sign out?"))
        press("Sign out")
        waitFor(hasText("Email") and hasSetTextAction())
        assertNull(container.session.session.value)
    }
}
