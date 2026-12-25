package com.kaisarnajar.muhasabah.ui.tasks

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kaisarnajar.muhasabah.data.Task
import com.kaisarnajar.muhasabah.data.Tracker
import com.kaisarnajar.muhasabah.domain.flexible
import com.kaisarnajar.muhasabah.ui.LocalContainer
import com.kaisarnajar.muhasabah.ui.Notices
import com.kaisarnajar.muhasabah.ui.OnVisible
import com.kaisarnajar.muhasabah.ui.components.CheckRow
import com.kaisarnajar.muhasabah.ui.components.Chips
import com.kaisarnajar.muhasabah.ui.components.Filter
import com.kaisarnajar.muhasabah.ui.components.GroupTitle
import com.kaisarnajar.muhasabah.ui.components.ItemRow
import com.kaisarnajar.muhasabah.ui.components.MenuItem
import com.kaisarnajar.muhasabah.ui.components.Message
import com.kaisarnajar.muhasabah.ui.components.MoreMenu
import com.kaisarnajar.muhasabah.ui.components.Page
import com.kaisarnajar.muhasabah.ui.components.PeriodChips
import com.kaisarnajar.muhasabah.ui.components.QuietText
import com.kaisarnajar.muhasabah.ui.forms.Confirm
import com.kaisarnajar.muhasabah.ui.forms.PickDate
import com.kaisarnajar.muhasabah.ui.recordsViewModel
import com.kaisarnajar.muhasabah.ui.relative
import com.kaisarnajar.muhasabah.ui.short
import com.kaisarnajar.muhasabah.ui.title
import java.time.LocalDate

enum class TaskView(val label: String) {
    TODAY("Today"), FLEXIBLE("Flexible"), WEEKEND("Weekend"), CARE("Regular care"), HISTORY("History")
}

@Composable
fun TasksScreen(start: String?) {
    var view by rememberSaveable { mutableStateOf(TaskView.entries.find { it.name == start } ?: TaskView.TODAY) }
    val chips = @Composable { Chips(TaskView.entries, view, { view = it }, Modifier.padding(bottom = 4.dp)) { it.label } }
    when (view) {
        TaskView.WEEKEND -> WeekendTasks(chips)
        TaskView.CARE -> CareList(chips)
        else -> TaskList(view, chips)
    }
}

@Composable
private fun TaskList(view: TaskView, chips: @Composable () -> Unit) {
    val lists = LocalContainer.current.lists
    val model = recordsViewModel(lists.tasks)
    val state by model.state.collectAsStateWithLifecycle()
    val today = lists.today()
    var adding by rememberSaveable { mutableStateOf(false) }
    var deleting by remember { mutableStateOf<Task?>(null) }
    var filter by remember { mutableStateOf(Filter()) }
    Notices(model)
    OnVisible { model.refresh() }
    val toggle = { id: Int, done: Boolean -> model.change { lists.setTaskDone(id, done) } }

    Page(
        "Tasks", state, model::refresh, add = "Add task" to { adding = true },
        top = {
            chips()
            if (view == TaskView.HISTORY) {
                PeriodChips(filter, today, { filter = it }, years = state.value.orEmpty().mapNotNull { it.targetDate?.year })
            }
        },
    ) { tasks ->
        fun group(title: String, group: List<Task>, showDay: Boolean = false) = taskGroup(title, group, toggle, { deleting = it }) { task ->
            if (showDay) task.targetDate?.short(today) else null
        }
        when (view) {
            TaskView.TODAY -> {
                val now = tasks.filter { it.targetDate == today }
                val tomorrow = tasks.filter { it.targetDate == today.plusDays(1) }
                if (now.isEmpty() && tomorrow.isEmpty()) {
                    item { Message(Icons.Rounded.TaskAlt, "Nothing planned", "Add what you want to get done today.", action = "Add task") { adding = true } }
                }
                group("Today", now)
                group("Tomorrow", tomorrow)
            }
            TaskView.FLEXIBLE -> {
                val groups = tasks.flexible(today)
                if (listOf(groups.upcoming, groups.later, groups.someday, groups.undated).all { it.isEmpty() }) {
                    item { Message(Icons.Rounded.TaskAlt, "Nothing waiting", "Tasks for later, someday or without a day appear here.") }
                }
                group("Upcoming", groups.upcoming, showDay = true)
                group("Later", groups.later)
                group("Someday", groups.someday)
                group("No date", groups.undated)
            }
            else -> {
                val range = filter.range(today)
                val days = tasks.filter { it.targetDate != null && it.targetDate in range }.groupBy { it.targetDate!! }.toSortedMap(reverseOrder())
                if (days.isEmpty()) item { Message(Icons.Rounded.TaskAlt, "No tasks here", "Try another period.") }
                days.forEach { (day, items) -> group(if (day >= today.minusDays(1) && day <= today.plusDays(1)) day.relative(today) else day.title() + if (day.year != today.year) " ${day.year}" else "", items) }
            }
        }
    }
    if (adding) TaskEditor { adding = false }
    deleting?.let { task ->
        Confirm("Delete this task?", "“${task.title}” will be deleted.", "Delete", { deleting = null }) { model.change { lists.tasks.delete(task.id) } }
    }
}

private fun LazyListScope.taskGroup(
    title: String,
    tasks: List<Task>,
    onToggle: (Int, Boolean) -> Unit,
    onDelete: (Task) -> Unit,
    details: (Task) -> String?,
) {
    if (tasks.isEmpty()) return
    item("title-$title") { GroupTitle(title, trailing = "${tasks.count { it.isCompleted }} of ${tasks.size}") }
    items(tasks, { "$title-${it.id}" }) { task ->
        CheckRow(task.title, task.isCompleted, { onToggle(task.id, it) }, Modifier.animateItem(), strikeWhenDone = true) {
            details(task)?.let { QuietText(it) }
            MoreMenu(task.title, MenuItem("Delete", true) { onDelete(task) })
        }
    }
}

private const val CARE_DAYS = 35L

fun Tracker.isOverdue(today: LocalDate): Boolean = lastDone != null && lastDone < today.minusDays(CARE_DAYS)

@Composable
private fun CareList(chips: @Composable () -> Unit) {
    val lists = LocalContainer.current.lists
    val model = recordsViewModel(lists.trackers)
    val state by model.state.collectAsStateWithLifecycle()
    val today = lists.today()
    var adding by rememberSaveable { mutableStateOf(false) }
    var deleting by remember { mutableStateOf<Tracker?>(null) }
    var dating by remember { mutableStateOf<Tracker?>(null) }
    Notices(model)
    OnVisible { model.refresh() }
    Page("Tasks", state, model::refresh, add = "Add tracker" to { adding = true }, top = chips) { trackers ->
        item { QuietText("Things that come round again. After $CARE_DAYS days they count as overdue.", Modifier.padding(vertical = 12.dp)) }
        items(trackers, { it.id }) { tracker ->
            val last = tracker.lastDone
            ItemRow(tracker.title, details = (last?.relative(today) ?: "Not done yet") + if (tracker.isOverdue(today)) ", overdue" else "") {
                if (last != today) {
                    TextButton(
                        { model.change { lists.setTrackerDate(tracker.id, today) } },
                        Modifier.semantics { contentDescription = "Mark ${tracker.title} done today" },
                    ) { Text("Done today") }
                }
                MoreMenu(
                    tracker.title,
                    MenuItem("Change date") { dating = tracker },
                    if (last != null) MenuItem("Clear date") { model.change { lists.setTrackerDate(tracker.id, null) } } else null,
                    MenuItem("Delete", true) { deleting = tracker },
                )
            }
        }
    }
    if (adding) TitleEditor("New tracker", "What comes round again?", { adding = false }) { lists.trackers.create(it) }
    dating?.let { tracker ->
        PickDate(tracker.lastDone ?: today, today, { dating = null }) { dating = null; model.change { lists.setTrackerDate(tracker.id, it) } }
    }
    deleting?.let { tracker ->
        Confirm("Delete “${tracker.title}”?", "Its last date is deleted with it.", "Delete", { deleting = null }) {
            model.change { lists.trackers.delete(tracker.id) }
        }
    }
}
