package com.kaisarnajar.muhasabah.data.repo

import com.kaisarnajar.muhasabah.data.ApiResult
import com.kaisarnajar.muhasabah.data.Book
import com.kaisarnajar.muhasabah.data.Document
import com.kaisarnajar.muhasabah.data.Dua
import com.kaisarnajar.muhasabah.data.FitnessLog
import com.kaisarnajar.muhasabah.data.FocusSession
import com.kaisarnajar.muhasabah.data.Folder
import com.kaisarnajar.muhasabah.data.Goal
import com.kaisarnajar.muhasabah.data.JournalEntry
import com.kaisarnajar.muhasabah.data.MuhasabahApi
import com.kaisarnajar.muhasabah.data.Note
import com.kaisarnajar.muhasabah.data.Person
import com.kaisarnajar.muhasabah.data.RelapseLog
import com.kaisarnajar.muhasabah.data.SpiritualHabit
import com.kaisarnajar.muhasabah.data.Task
import com.kaisarnajar.muhasabah.data.Tracker
import com.kaisarnajar.muhasabah.data.Transaction
import com.kaisarnajar.muhasabah.data.WeekMark
import com.kaisarnajar.muhasabah.data.WeekendTask
import com.kaisarnajar.muhasabah.domain.AppClock
import kotlinx.serialization.json.JsonObject
import java.time.LocalDate

val PRIORITIES = listOf("LOW", "MEDIUM", "HIGH")

/** Every list of the account, sorted as the website sorts it. */
class Lists(api: MuhasabahApi, resources: Resources, private val clock: AppClock, onChange: () -> Unit) {
    val transactions = Records(
        api, "transactions", Transaction.serializer(), resources,
        order = compareByDescending<Transaction> { it.date }.thenByDescending { it.createdAt }.thenByDescending { it.id },
        onChange = onChange,
    )
    val people = Records(
        api, "people", Person.serializer(), resources,
        order = compareBy<Person> { it.name }.thenBy { it.id }, onChange = onChange,
    )
    val goals = Records(
        api, "goals", Goal.serializer(), resources,
        order = compareByDescending<Goal> { PRIORITIES.indexOf(it.priority) }.thenByDescending { it.createdAt }.thenByDescending { it.id },
        onChange = onChange,
    )
    val journal = Records(
        api, "journal", JournalEntry.serializer(), resources,
        order = compareByDescending<JournalEntry> { it.isPinned }.thenByDescending { it.date }.thenByDescending { it.createdAt }
            .thenByDescending { it.id },
        onChange = onChange,
    )
    val tasks = Records(
        api, "tasks", Task.serializer(), resources,
        order = compareByDescending<Task> { it.createdAt }.thenByDescending { it.id }, onChange = onChange,
    )
    val weekendTasks = Records(api, "weekend-tasks", WeekendTask.serializer(), resources, paged = false)
    val trackers = Records(
        api, "trackers", Tracker.serializer(), resources, paged = false, order = compareBy { it.title }, onChange = onChange,
    )
    val notes = Records(
        api, "notes", Note.serializer(), resources,
        order = compareByDescending<Note> { it.isPinned }.thenByDescending { it.updatedAt }.thenByDescending { it.id },
    )
    val books = Records(
        api, "books", Book.serializer(), resources,
        order = compareByDescending<Book> { it.createdAt }.thenByDescending { it.id },
    )
    val documents = Records(
        api, "documents", Document.serializer(), resources,
        order = compareByDescending<Document> { it.createdAt }.thenByDescending { it.id },
    )
    val noteFolders = folders(api, "notes", resources)
    val bookFolders = folders(api, "books", resources)
    val documentFolders = folders(api, "documents", resources)
    val duas = Records(
        api, "duas", Dua.serializer(), resources,
        order = compareByDescending<Dua> { it.createdAt }.thenByDescending { it.id },
    )
    val habits = Records(api, "spiritual/habits", SpiritualHabit.serializer(), resources, paged = false, onChange = onChange)
    val fitness = Records(
        api, "fitness", FitnessLog.serializer(), resources,
        order = compareByDescending<FitnessLog> { it.date }.thenByDescending { it.createdAt }.thenByDescending { it.id },
        onChange = onChange,
    )
    val relapses = Records(
        api, "relapse-logs", RelapseLog.serializer(), resources,
        order = compareByDescending<RelapseLog> { it.date }.thenByDescending { it.id }, onChange = onChange,
    )
    val focus = Records(
        api, "focus-sessions", FocusSession.serializer(), resources,
        order = compareByDescending<FocusSession> { it.completedAt }.thenByDescending { it.id },
    )

    private fun folders(api: MuhasabahApi, kind: String, resources: Resources) =
        Records(api, "$kind/folders", Folder.serializer(), resources, paged = false, order = compareBy { it.name })

    suspend fun setTaskDone(id: Int, done: Boolean) = tasks.changeNow(id, body("isCompleted" to done)) { it.copy(isCompleted = done) }

    suspend fun setTrackerDate(id: Int, date: LocalDate?) = trackers.changeNow(id, body("lastDone" to date)) { it.copy(lastDone = date) }

    /** [status] is DONE, UNDONE or UNMARKED. */
    suspend fun setWeekend(id: Int, monday: LocalDate, status: String) = weekendTasks.changeNow(
        id,
        change = { task ->
            val others = task.logs.filterNot { it.weekStartDate == monday }
            task.copy(logs = if (status == "UNMARKED") others else others + WeekMark(monday, status))
        },
        send = { it.replace("weekend-tasks/$id/weeks/$monday", body("status" to status)) },
    )

    suspend fun setGoalDone(id: Int, done: Boolean) =
        goals.changeNow(id, body("isCompleted" to done)) { it.copy(isCompleted = done, progress = if (done) 100 else it.progress) }

    suspend fun setTopGoal(body: JsonObject): ApiResult<Unit> = goals.changeAndReload { it.replace("goals/top", body) }

    suspend fun pinNote(id: Int, pinned: Boolean) = notes.changeNow(id, body("isPinned" to pinned)) { it.copy(isPinned = pinned) }
    suspend fun pinEntry(id: Int, pinned: Boolean) = journal.changeNow(id, body("isPinned" to pinned)) { it.copy(isPinned = pinned) }

    suspend fun addDebt(personId: Int, body: JsonObject) = people.changeAndReload { it.create("people/$personId/records", body) }
    suspend fun setDebtPaid(personId: Int, id: Int, paid: Boolean): ApiResult<Unit> =
        people.changeAndReload { it.change("people/$personId/records/$id", body("status" to if (paid) "PAID" else "PENDING")) }
    suspend fun deleteDebt(personId: Int, id: Int) = people.changeAndReload { it.remove("people/$personId/records/$id") }

    /** Deleting a folder keeps what was inside, so those records are read again. */
    suspend fun <T : com.kaisarnajar.muhasabah.data.Record> deleteFolder(folders: Records<Folder>, items: Records<T>, id: Int): ApiResult<Unit> {
        val result = folders.delete(id)
        if (result is ApiResult.Ok) items.list.refresh()
        return result
    }

    fun today(): LocalDate = clock.today()
}
