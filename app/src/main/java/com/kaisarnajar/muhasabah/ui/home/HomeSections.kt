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
import com.kaisarnajar.muhasabah.data.Goal
import com.kaisarnajar.muhasabah.data.Spending
import com.kaisarnajar.muhasabah.data.Task
import com.kaisarnajar.muhasabah.data.Timetable
import com.kaisarnajar.muhasabah.data.Tracker
import com.kaisarnajar.muhasabah.data.WeekendTask
import com.kaisarnajar.muhasabah.domain.DayTimes
import com.kaisarnajar.muhasabah.domain.UmarQuote
import com.kaisarnajar.muhasabah.domain.WeekStatus
import com.kaisarnajar.muhasabah.domain.formatTime
import com.kaisarnajar.muhasabah.domain.monday
import com.kaisarnajar.muhasabah.domain.planDay
import com.kaisarnajar.muhasabah.domain.status
import com.kaisarnajar.muhasabah.ui.asMoney
import com.kaisarnajar.muhasabah.ui.components.CheckRow
import com.kaisarnajar.muhasabah.ui.components.GOAL_LEAVES
import com.kaisarnajar.muhasabah.ui.components.GroupTitle
import com.kaisarnajar.muhasabah.ui.components.ItemRow
import com.kaisarnajar.muhasabah.ui.components.QuietText
import com.kaisarnajar.muhasabah.ui.components.SectionTitle
import com.kaisarnajar.muhasabah.ui.components.Sheet
import com.kaisarnajar.muhasabah.ui.components.Sprout
import com.kaisarnajar.muhasabah.ui.nav.EventsRoute
import com.kaisarnajar.muhasabah.ui.nav.GoalsRoute
import com.kaisarnajar.muhasabah.ui.nav.LocalNavigator
import com.kaisarnajar.muhasabah.ui.nav.MoneyRoute
import com.kaisarnajar.muhasabah.ui.nav.TasksRoute
import com.kaisarnajar.muhasabah.ui.nav.TimetableRoute
import com.kaisarnajar.muhasabah.ui.relative
import com.kaisarnajar.muhasabah.ui.tasks.TaskView
import com.kaisarnajar.muhasabah.ui.tasks.isOverdue
import com.kaisarnajar.muhasabah.ui.theme.AppTheme
import com.kaisarnajar.muhasabah.ui.theme.Radius
import java.time.LocalDate
import kotlin.math.roundToInt

private const val NEXT_SLOTS = 3

private const val WEEKEND_SHOWN = 4
private const val GOALS_SHOWN = 4

/** One part of the day on a white sheet. */
@Composable
private fun Panel(content: @Composable ColumnScope.() -> Unit) =
    Column(Modifier.fillMaxWidth().clip(Radius.panel).background(AppTheme.colors.surface).padding(horizontal = 20.dp, vertical = 16.dp), content = content)

/** The way from a part of the day to its own page. */
@Composable
private fun Way(text: String, route: Any) {
    val navigator = LocalNavigator.current
    TextButton({ navigator.open(route) }, contentPadding = PaddingValues(start = 12.dp)) { Text(text, color = AppTheme.colors.quietText) }
}

/** What the timetable has now and next. */
@Composable
fun NextToday(timetable: Timetable, day: DayTimes?, minute: Int) {
    val navigator = LocalNavigator.current
    val slots = planDay(timetable, day).filter { it.end > minute && it.end > it.start }.sortedBy { it.start }.take(NEXT_SLOTS)
    if (slots.isEmpty()) return
    Panel {
        SectionTitle("Next today") { Way("Whole day", TimetableRoute) }
        slots.forEach { slot ->
            ItemRow(slot.title, onClick = { navigator.open(TimetableRoute) }) {
                QuietText(if (slot.start <= minute) "until ${formatTime(slot.end)}" else formatTime(slot.start))
            }
        }
    }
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
fun OtherGoals(goals: List<Goal>) {
    val navigator = LocalNavigator.current
    Column {
        SectionTitle("Other goals") { Way("All goals", GoalsRoute) }
        goals.take(GOALS_SHOWN).forEach { goal ->
            ItemRow(
                goal.title, details = "${goal.progress}%", onClick = { navigator.open(GoalsRoute) },
                leading = { Sprout((goal.progress * GOAL_LEAVES / 100f).roundToInt()) },
            )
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

@Composable
fun Quote() {
    Column(
        Modifier.fillMaxWidth().padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(UmarQuote.ARABIC, Modifier.fillMaxWidth(), style = AppTheme.type.arabic, textAlign = TextAlign.Center)
        Text(UmarQuote.ENGLISH, textAlign = TextAlign.Center)
        QuietText(UmarQuote.AUTHOR)
        Text(UmarQuote.HONORIFIC, style = AppTheme.type.arabic.copy(fontSize = AppTheme.type.heading.fontSize, lineHeight = AppTheme.type.title.lineHeight), color = AppTheme.colors.quietText)
    }
}
