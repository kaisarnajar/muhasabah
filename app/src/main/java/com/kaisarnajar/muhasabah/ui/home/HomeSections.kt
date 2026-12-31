package com.kaisarnajar.muhasabah.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.kaisarnajar.muhasabah.data.Dashboard
import com.kaisarnajar.muhasabah.data.Spending
import com.kaisarnajar.muhasabah.data.Task
import com.kaisarnajar.muhasabah.data.Tracker
import com.kaisarnajar.muhasabah.data.WeekendTask
import com.kaisarnajar.muhasabah.domain.UmarQuote
import com.kaisarnajar.muhasabah.domain.WeekStatus
import com.kaisarnajar.muhasabah.domain.monday
import com.kaisarnajar.muhasabah.domain.status
import com.kaisarnajar.muhasabah.ui.asMoney
import com.kaisarnajar.muhasabah.ui.components.CheckRow
import com.kaisarnajar.muhasabah.ui.components.GroupTitle
import com.kaisarnajar.muhasabah.ui.components.ItemRow
import com.kaisarnajar.muhasabah.ui.components.QuietText
import com.kaisarnajar.muhasabah.ui.components.SectionTitle
import com.kaisarnajar.muhasabah.ui.components.Sheet
import com.kaisarnajar.muhasabah.ui.nav.EventsRoute
import com.kaisarnajar.muhasabah.ui.nav.LocalNavigator
import com.kaisarnajar.muhasabah.ui.nav.MoneyRoute
import com.kaisarnajar.muhasabah.ui.nav.TasksRoute
import com.kaisarnajar.muhasabah.ui.relative
import com.kaisarnajar.muhasabah.ui.tasks.TaskView
import com.kaisarnajar.muhasabah.ui.tasks.isOverdue
import com.kaisarnajar.muhasabah.ui.theme.AppTheme
import com.kaisarnajar.muhasabah.ui.theme.Radius
import java.time.LocalDate

private const val WEEKEND_SHOWN = 4

/** One part of the day on a white sheet. */
@Composable
fun Panel(content: @Composable ColumnScope.() -> Unit) =
    Column(Modifier.fillMaxWidth().clip(Radius.panel).background(AppTheme.colors.surface).padding(horizontal = 20.dp, vertical = 16.dp), content = content)

/** The way from a part of the day to its own page. */
@Composable
fun Way(text: String, route: Any) {
    val navigator = LocalNavigator.current
    TextButton({ navigator.open(route) }, contentPadding = PaddingValues(start = 12.dp)) { Text(text, color = AppTheme.colors.quietText) }
}

@Composable
fun TodaysTasks(tasks: List<Task>, onToggle: (Int, Boolean) -> Unit) {
    Panel {
        SectionTitle("Today's tasks") { QuietText("${tasks.count { it.isCompleted }} of ${tasks.size}") }
        tasks.forEach { task -> CheckRow(task.title, task.isCompleted, { onToggle(task.id, it) }, strikeWhenDone = true) }
    }
}

/** What the weekend asks for, the open ones first. */
@Composable
fun ThisWeekend(tasks: List<WeekendTask>, today: LocalDate, onToggle: (Int, Boolean) -> Unit) {
    fun WeekendTask.isDone() = status(today.monday, today) == WeekStatus.DONE
    Panel {
        SectionTitle("This weekend") { Way("${tasks.count { it.isDone() }} of ${tasks.size} done", TasksRoute(TaskView.WEEKEND.name)) }
        tasks.sortedBy { it.isDone() }.take(WEEKEND_SHOWN).forEach { task ->
            CheckRow(task.title, task.isDone(), { onToggle(task.id, it) }, strikeWhenDone = true)
        }
    }
}

@Composable
fun SpentThisMonth(spending: Spending) {
    val navigator = LocalNavigator.current
    Panel {
        SectionTitle("Spent this month") { Way("See all", MoneyRoute()) }
        Text(
            spending.month.asMoney(),
            Modifier.fillMaxWidth().clickable(role = Role.Button, onClickLabel = "Open money") { navigator.open(MoneyRoute()) }.padding(vertical = 4.dp),
            style = AppTheme.type.figure,
        )
        ItemRow("This week") { Text(spending.week.asMoney(), style = AppTheme.type.amount) }
        ItemRow("Today") { Text(spending.today.asMoney(), style = AppTheme.type.amount) }
    }
}

private fun Dashboard.overdue(today: LocalDate): List<Tracker> = trackers.filter { it.isOverdue(today) }.sortedBy { it.lastDone }

fun Dashboard.hasAlerts(today: LocalDate) = upcomingIslamicEvents.isNotEmpty() || overdue(today).isNotEmpty()

/** What waits: regular care that is overdue, and the days of the Islamic year that are near. */
@Composable
fun Alerts(home: Dashboard, today: LocalDate, onDone: (Int) -> Unit, onClose: () -> Unit) {
    val navigator = LocalNavigator.current
    val overdue = home.overdue(today)
    val events = home.upcomingIslamicEvents
    Sheet("Alerts", onClose) {
        if (overdue.isEmpty() && events.isEmpty()) item { QuietText("Nothing needs you right now.") }
        if (events.isNotEmpty()) item { GroupTitle("Coming up") }
        events.forEach { event ->
            item(event.id) {
                ItemRow(event.title, details = "${event.status}, ${event.dayLabel}", onClick = { onClose(); navigator.open(EventsRoute) })
            }
        }
        if (overdue.isNotEmpty()) item { GroupTitle("Regular care") }
        overdue.forEach { tracker ->
            item(tracker.id) {
                ItemRow(tracker.title, details = "Last done ${tracker.lastDone?.relative(today)?.lowercase()}") {
                    TextButton({ onDone(tracker.id) }, Modifier.semantics { contentDescription = "Mark ${tracker.title} done today" }) {
                        Text("Done today")
                    }
                }
            }
        }
    }
}

/** The words the day begins with, on lime to stand out from the deep green. */
@Composable
fun Quote(modifier: Modifier = Modifier) {
    val colors = AppTheme.colors
    Column(
        modifier.fillMaxWidth().clip(Radius.panel).background(colors.lime).padding(horizontal = 18.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(UmarQuote.ARABIC, Modifier.fillMaxWidth(), color = colors.onLime, style = AppTheme.type.arabic, textAlign = TextAlign.Center)
        Text(UmarQuote.ENGLISH, color = colors.onLime, textAlign = TextAlign.Center)
        Text("${UmarQuote.AUTHOR} ${UmarQuote.HONORIFIC}", color = colors.onLime, style = AppTheme.type.label, textAlign = TextAlign.Center)
    }
}
