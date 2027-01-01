package com.kaisarnajar.muhasabah.ui.home

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Weekend
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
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
import com.kaisarnajar.muhasabah.ui.components.Panel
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
import com.kaisarnajar.muhasabah.ui.theme.ArabicFont
import com.kaisarnajar.muhasabah.ui.theme.Radius
import java.time.LocalDate

private const val WEEKEND_SHOWN = 4

/** The way from a part of the day to its own page. */
@Composable
fun Way(text: String, route: Any) {
    val navigator = LocalNavigator.current
    TextButton({ navigator.open(route) }, contentPadding = PaddingValues(start = 12.dp)) { Text(text, color = AppTheme.colors.quietText) }
}

@Composable
fun TodaysTasks(tasks: List<Task>, onToggle: (Int, Boolean) -> Unit) {
    Panel {
        SectionTitle("Today's tasks", icon = Icons.Rounded.TaskAlt) { QuietText("${tasks.count { it.isCompleted }} of ${tasks.size}") }
        tasks.forEach { task -> CheckRow(task.title, task.isCompleted, { onToggle(task.id, it) }, strikeWhenDone = true) }
    }
}

/** What the weekend asks for, the open ones first. */
@Composable
fun ThisWeekend(tasks: List<WeekendTask>, today: LocalDate, onToggle: (Int, Boolean) -> Unit) {
    fun WeekendTask.isDone() = status(today.monday, today) == WeekStatus.DONE
    Panel {
        SectionTitle("This weekend", icon = Icons.Outlined.Weekend) { Way("${tasks.count { it.isDone() }} of ${tasks.size} done", TasksRoute(TaskView.WEEKEND.name)) }
        tasks.sortedBy { it.isDone() }.take(WEEKEND_SHOWN).forEach { task ->
            CheckRow(task.title, task.isDone(), { onToggle(task.id, it) }, strikeWhenDone = true)
        }
    }
}

@Composable
fun SpentThisMonth(spending: Spending) {
    val navigator = LocalNavigator.current
    Panel {
        SectionTitle("Spent this month", icon = Icons.Rounded.Payments) { Way("See all", MoneyRoute()) }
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

/** The words the day begins with, on an emerald card with a gold edge. */
@Composable
fun Quote(modifier: Modifier = Modifier) {
    val colors = AppTheme.colors
    Column(
        modifier.fillMaxWidth().clip(Radius.quote).background(Brush.linearGradient(listOf(colors.deepRaised, colors.deep, colors.deepEnd)))
            .border(1.dp, colors.gold.copy(alpha = 0.45f), Radius.quote)
            .drawWithContent {
                drawContent()
                drawRect(Brush.horizontalGradient(listOf(colors.gold.copy(alpha = 0.25f), colors.goldLight, colors.gold.copy(alpha = 0.25f))), size = Size(size.width, 5.dp.toPx()))
            }
            .padding(horizontal = 18.dp).padding(top = 20.dp, bottom = 18.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(UmarQuote.ARABIC, Modifier.fillMaxWidth(), color = colors.onDeep, style = AppTheme.type.arabic, textAlign = TextAlign.Center)
        Divider()
        Text("“${UmarQuote.ENGLISH}”", color = colors.onDeep, style = AppTheme.type.quote, textAlign = TextAlign.Center)
        Text(
            buildAnnotatedString {
                append("${UmarQuote.AUTHOR} ")
                withStyle(SpanStyle(fontFamily = ArabicFont, fontWeight = FontWeight.Normal, fontSize = 1.25.em)) { append(UmarQuote.HONORIFIC) }
            },
            color = colors.goldLight, style = AppTheme.type.label, textAlign = TextAlign.Center,
        )
    }
}

/** A gold diamond between two short lines. */
@Composable
private fun Divider() {
    val gold = AppTheme.colors.goldLight
    Canvas(Modifier.size(124.dp, 12.dp)) {
        val side = 8.dp.toPx()
        rotate(45f) { drawRect(gold, center - Offset(side / 2, side / 2), Size(side, side)) }
        listOf(0f, size.width - 48.dp.toPx()).forEach { x ->
            drawLine(gold.copy(alpha = 0.45f), Offset(x, center.y), Offset(x + 48.dp.toPx(), center.y), 1.dp.toPx())
        }
    }
}
