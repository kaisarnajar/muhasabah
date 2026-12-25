package com.kaisarnajar.muhasabah.ui.home

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.kaisarnajar.muhasabah.data.Dashboard
import com.kaisarnajar.muhasabah.data.Goal
import com.kaisarnajar.muhasabah.data.Spending
import com.kaisarnajar.muhasabah.data.Task
import com.kaisarnajar.muhasabah.data.Timetable
import com.kaisarnajar.muhasabah.data.Tracker
import com.kaisarnajar.muhasabah.domain.DayTimes
import com.kaisarnajar.muhasabah.domain.UmarQuote
import com.kaisarnajar.muhasabah.domain.formatTime
import com.kaisarnajar.muhasabah.domain.planDay
import com.kaisarnajar.muhasabah.ui.asMoney
import com.kaisarnajar.muhasabah.ui.components.CheckRow
import com.kaisarnajar.muhasabah.ui.components.GroupTitle
import com.kaisarnajar.muhasabah.ui.components.ItemRow
import com.kaisarnajar.muhasabah.ui.components.ProgressLine
import com.kaisarnajar.muhasabah.ui.components.QuietText
import com.kaisarnajar.muhasabah.ui.components.SectionTitle
import com.kaisarnajar.muhasabah.ui.components.Sheet
import com.kaisarnajar.muhasabah.ui.nav.EventsRoute
import com.kaisarnajar.muhasabah.ui.nav.GoalsRoute
import com.kaisarnajar.muhasabah.ui.nav.LocalNavigator
import com.kaisarnajar.muhasabah.ui.nav.MoneyRoute
import com.kaisarnajar.muhasabah.ui.nav.TimetableRoute
import com.kaisarnajar.muhasabah.ui.relative
import com.kaisarnajar.muhasabah.ui.tasks.isOverdue
import com.kaisarnajar.muhasabah.ui.theme.AppTheme
import java.time.LocalDate

private const val NEXT_SLOTS = 3

/** A link on the wall, where the accent colour would be hard to read. */
@Composable
fun BandLink(text: String, onClick: () -> Unit) = TextButton(onClick, Modifier.padding(horizontal = 12.dp)) {
    Text(text, color = AppTheme.colors.text, textDecoration = TextDecoration.Underline)
}

/** What the timetable has now and next. */
@Composable
fun NextToday(timetable: Timetable, day: DayTimes?, minute: Int) {
    val navigator = LocalNavigator.current
    val slots = planDay(timetable, day).filter { it.end > minute && it.end > it.start }.sortedBy { it.start }.take(NEXT_SLOTS)
    if (slots.isEmpty()) return
    Column {
        SectionTitle("Next today")
        slots.forEach { slot ->
            ItemRow(slot.title, onClick = { navigator.open(TimetableRoute) }) {
                QuietText(if (slot.start <= minute) "until ${formatTime(slot.end)}" else formatTime(slot.start))
            }
        }
    }
}

@Composable
fun TodaysTasks(tasks: List<Task>, onToggle: (Int, Boolean) -> Unit) {
    Column {
        SectionTitle("Today's tasks") { QuietText("${tasks.count { it.isCompleted }} of ${tasks.size}") }
        tasks.forEach { task -> CheckRow(task.title, task.isCompleted, { onToggle(task.id, it) }, strikeWhenDone = true) }
    }
}

@Composable
fun TopGoal(goal: Goal) {
    val navigator = LocalNavigator.current
    Column(
        Modifier.clickable(role = Role.Button, onClickLabel = "Open goals") { navigator.open(GoalsRoute) },
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        SectionTitle("Top goal") { QuietText("${goal.progress}%") }
        Text(goal.title, style = AppTheme.type.heading)
        ProgressLine(goal.progress / 100f, height = 10.dp)
    }
}

@Composable
fun SpentThisMonth(spending: Spending) {
    val navigator = LocalNavigator.current
    Column {
        SectionTitle("Spent this month")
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
