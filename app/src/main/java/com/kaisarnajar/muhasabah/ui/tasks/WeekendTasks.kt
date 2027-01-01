package com.kaisarnajar.muhasabah.ui.tasks

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kaisarnajar.muhasabah.data.WeekendTask
import com.kaisarnajar.muhasabah.domain.WeekStatus
import com.kaisarnajar.muhasabah.domain.monday
import com.kaisarnajar.muhasabah.domain.status
import com.kaisarnajar.muhasabah.ui.LocalContainer
import com.kaisarnajar.muhasabah.ui.Notices
import com.kaisarnajar.muhasabah.ui.OnVisible
import com.kaisarnajar.muhasabah.ui.components.card
import com.kaisarnajar.muhasabah.ui.components.MenuItem
import com.kaisarnajar.muhasabah.ui.components.MoreMenu
import com.kaisarnajar.muhasabah.ui.components.Page
import com.kaisarnajar.muhasabah.ui.components.QuietText
import com.kaisarnajar.muhasabah.ui.components.Tick
import com.kaisarnajar.muhasabah.ui.forms.Confirm
import com.kaisarnajar.muhasabah.ui.recordsViewModel
import com.kaisarnajar.muhasabah.ui.short
import com.kaisarnajar.muhasabah.ui.theme.AppTheme
import com.kaisarnajar.muhasabah.ui.theme.Radius
import com.kaisarnajar.muhasabah.ui.theme.isLargeText
import java.time.LocalDate

private val WeekStatus.label: String
    get() = when (this) {
        WeekStatus.DONE -> "Done"
        WeekStatus.UNDONE -> "Not done"
        WeekStatus.UNMARKED -> "Not marked"
    }

/** The weekend's chores against the weeks. The arrows go back as far as you like. */
@Composable
fun WeekendTasks(chips: @Composable () -> Unit) {
    val lists = LocalContainer.current.lists
    val model = recordsViewModel(lists.weekendTasks)
    val state by model.state.collectAsStateWithLifecycle()
    val today = lists.today()
    var back by rememberSaveable { mutableIntStateOf(0) }
    var adding by rememberSaveable { mutableStateOf(false) }
    var deleting by remember { mutableStateOf<WeekendTask?>(null) }
    val columns = if (isLargeText()) 2 else 4
    val weeks = (columns - 1 downTo 0).map { today.monday.minusWeeks((it + back * columns).toLong()) }
    Notices(model)
    OnVisible { model.refresh() }
    Page("Tasks", state, model::refresh, add = "Add weekend task" to { adding = true }, top = chips) { tasks ->
        item {
            Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Week of", style = AppTheme.type.heading)
                    QuietText("Tap a mark to change it")
                }
                IconButton({ back++ }) { Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, "Earlier weeks") }
                IconButton({ back-- }, enabled = back > 0) { Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, "Later weeks") }
            }
            Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                QuietText("${tasks.count { it.status(today.monday, today) == WeekStatus.DONE }} of ${tasks.size} this week", Modifier.weight(1f))
                weeks.forEach { week ->
                    Text(
                        week.short(today), Modifier.width(CELL), textAlign = TextAlign.Center, style = AppTheme.type.caption,
                        color = if (week == today.monday) AppTheme.colors.accent else AppTheme.colors.quietText,
                    )
                }
            }
        }
        items(tasks, { it.id }) { task ->
            Row(Modifier.fillMaxWidth().padding(vertical = 4.dp).card().heightIn(min = 56.dp).padding(start = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                    Text(task.title, Modifier.weight(1f))
                    MoreMenu(task.title, MenuItem("Delete", true) { deleting = task })
                }
                weeks.forEach { week ->
                    Mark(task.title, week, task.status(week, today), today) { model.change { lists.setWeekend(task.id, week, it.name) } }
                }
            }
        }
    }
    if (adding) TitleEditor("New weekend task", "Task", { adding = false }) { lists.weekendTasks.create(it) }
    deleting?.let { task ->
        Confirm("Delete “${task.title}”?", "Its marks for every week are deleted too.", "Delete", { deleting = null }) {
            model.change { lists.weekendTasks.delete(task.id) }
        }
    }
}

private val CELL = 48.dp

@Composable
private fun Mark(task: String, week: LocalDate, status: WeekStatus, today: LocalDate, onChange: (WeekStatus) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box(
        Modifier.size(CELL).clip(CircleShape).clickable(role = Role.Button) { open = true }
            .semantics { contentDescription = "$task, week of ${week.short(today)}, ${status.label}" },
        contentAlignment = Alignment.Center,
    ) {
        if (status == WeekStatus.UNDONE) Icon(Icons.Rounded.Close, null, Modifier.size(18.dp), tint = AppTheme.colors.quietText)
        else Tick(status == WeekStatus.DONE)
        DropdownMenu(open, { open = false }, shape = Radius.control, containerColor = AppTheme.colors.surface) {
            WeekStatus.entries.forEach {
                DropdownMenuItem(
                    { Text(if (it == WeekStatus.UNMARKED) "Clear mark" else it.label, color = if (it == status) AppTheme.colors.accent else AppTheme.colors.text) },
                    { open = false; if (it != status || it == WeekStatus.UNMARKED) onChange(it) },
                )
            }
        }
    }
}
