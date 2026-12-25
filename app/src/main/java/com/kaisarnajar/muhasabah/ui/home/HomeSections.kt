package com.kaisarnajar.muhasabah.ui.home

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.kaisarnajar.muhasabah.data.Goal
import com.kaisarnajar.muhasabah.data.Ledger
import com.kaisarnajar.muhasabah.data.Recovery
import com.kaisarnajar.muhasabah.data.Spending
import com.kaisarnajar.muhasabah.data.SpiritualDay
import com.kaisarnajar.muhasabah.data.Task
import com.kaisarnajar.muhasabah.data.Timetable
import com.kaisarnajar.muhasabah.data.Tracker
import com.kaisarnajar.muhasabah.data.UpcomingEvent
import com.kaisarnajar.muhasabah.domain.DayTimes
import com.kaisarnajar.muhasabah.domain.Prayer
import com.kaisarnajar.muhasabah.domain.PrayerSchedule
import com.kaisarnajar.muhasabah.domain.PrayerStatus
import com.kaisarnajar.muhasabah.domain.Slot
import com.kaisarnajar.muhasabah.domain.UmarQuote
import com.kaisarnajar.muhasabah.domain.formatTime
import com.kaisarnajar.muhasabah.domain.nowAndNext
import com.kaisarnajar.muhasabah.domain.planDay
import com.kaisarnajar.muhasabah.domain.prayerStatus
import com.kaisarnajar.muhasabah.ui.asMoney
import com.kaisarnajar.muhasabah.ui.components.CheckRow
import com.kaisarnajar.muhasabah.ui.components.Line
import com.kaisarnajar.muhasabah.ui.components.Panel
import com.kaisarnajar.muhasabah.ui.components.PrayerArch
import com.kaisarnajar.muhasabah.ui.components.PrayerStatusPicker
import com.kaisarnajar.muhasabah.ui.components.ProgressLine
import com.kaisarnajar.muhasabah.ui.components.QuietText
import com.kaisarnajar.muhasabah.ui.components.SectionTitle
import com.kaisarnajar.muhasabah.ui.components.label
import com.kaisarnajar.muhasabah.ui.nav.GoalsRoute
import com.kaisarnajar.muhasabah.ui.nav.LocalNavigator
import com.kaisarnajar.muhasabah.ui.nav.MoneyRoute
import com.kaisarnajar.muhasabah.ui.nav.RecoveryRoute
import com.kaisarnajar.muhasabah.ui.nav.TasksRoute
import com.kaisarnajar.muhasabah.ui.nav.TimetableRoute
import com.kaisarnajar.muhasabah.ui.relative
import com.kaisarnajar.muhasabah.ui.short
import com.kaisarnajar.muhasabah.ui.theme.AppTheme
import com.kaisarnajar.muhasabah.ui.theme.Radius
import com.kaisarnajar.muhasabah.ui.theme.isLargeText
import java.time.Instant
import java.time.LocalDate

private val LARGE_COLUMN = 112.dp

@Composable
fun PrayerSection(
    day: SpiritualDay,
    schedule: PrayerSchedule?,
    now: Instant,
    today: LocalDate,
    onSelect: (Int, PrayerStatus) -> Unit,
    openDay: (LocalDate?) -> Unit,
) {
    val prayers = Prayer.entries.mapNotNull { p -> day.habits.find { it.name == p.habit }?.let { p to it } }
    if (prayers.isEmpty()) return
    val started = if (schedule == null) prayers.first().first else schedule.latestStarted(now, today)
    var picked by rememberSaveable(today) { mutableStateOf<Prayer?>(null) }
    val (selected, habit) = prayers.find { it.first == (picked ?: started ?: Prayer.FAJR) } ?: prayers.first()
    // At large text sizes the row is wider than the screen, and scrolls to the selected prayer.
    val large = isLargeText()
    val scroll = rememberScrollState()
    val column = with(LocalDensity.current) { LARGE_COLUMN.roundToPx() }
    LaunchedEffect(selected, large, scroll.maxValue) { if (large) scroll.animateScrollTo((selected.ordinal - 1) * column) }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        SectionTitle("Today's prayers") {
            TextButton({ openDay(null) }, Modifier.semantics { onClick("Open the whole day", null) }) {
                Text("${prayers.count { it.second.isCompleted }} of ${prayers.size}")
                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, Modifier.size(20.dp))
            }
        }
        Row(if (large) Modifier.horizontalScroll(scroll) else Modifier) {
            prayers.forEach { (prayer, item) ->
                val isSelected = prayer == selected
                val time = schedule?.day(today)?.time(prayer.timing)?.let(::formatTime)
                Column(
                    (if (large) Modifier.width(LARGE_COLUMN) else Modifier.weight(1f))
                        .clip(Radius.control)
                        .background(if (isSelected) AppTheme.colors.surface else AppTheme.colors.background)
                        .border(1.dp, if (isSelected) AppTheme.colors.line else AppTheme.colors.background, Radius.control)
                        .selectable(isSelected, role = Role.Tab) { picked = prayer }
                        .semantics(mergeDescendants = true) {
                            contentDescription = listOfNotNull(prayer.habit, time, item.prayerStatus.label).joinToString(", ")
                        }
                        .padding(vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    PrayerArch(item.prayerStatus, width = 44.dp, highlighted = isSelected)
                    Column(Modifier.clearAndSetSemantics {}.padding(top = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            prayer.habit, style = AppTheme.type.label,
                            color = if (isSelected) AppTheme.colors.text else AppTheme.colors.quietText,
                        )
                        if (time != null) {
                            Text(time.substringBefore(' '), style = AppTheme.type.caption, color = AppTheme.colors.quietText)
                        }
                    }
                }
            }
        }
        PrayerStatusPicker(selected.habit, habit.prayerStatus, { onSelect(habit.id, it) })
        if (started == null) {
            TextButton({ openDay(today.minusDays(1)) }) { Text("Still to log yesterday's Isha?") }
        }
    }
}

@Composable
fun NowSection(timetable: Timetable, day: DayTimes?, minute: Int) {
    val (now, next) = planDay(timetable, day).nowAndNext(minute)
    if (now == null && next == null) return
    val navigator = LocalNavigator.current
    Panel(onClick = { navigator.open(TimetableRoute) }) {
        Column(Modifier.fillMaxWidth()) {
            if (now != null) SlotRow("Now", now, live = true, last = next == null)
            if (next != null) SlotRow("Next", next, live = false, last = true)
        }
    }
}

@Composable
private fun SlotRow(label: String, slot: Slot, live: Boolean, last: Boolean) {
    val colors = AppTheme.colors
    Row(Modifier.height(IntrinsicSize.Min).semantics(mergeDescendants = true) {}, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        Canvas(Modifier.width(12.dp).fillMaxHeight()) {
            val y = 11.dp.toPx()
            if (!last) drawLine(colors.line, Offset(center.x, y), Offset(center.x, size.height + y), 2.dp.toPx())
            if (live) drawCircle(colors.goldSoft, 9.dp.toPx(), Offset(center.x, y))
            drawCircle(if (live) colors.gold else colors.quietText, (if (live) 5 else 4).dp.toPx(), Offset(center.x, y))
        }
        Column(Modifier.weight(1f).padding(bottom = if (last) 0.dp else 20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(slot.title, Modifier.weight(1f), style = AppTheme.type.heading)
                QuietText(if (live) "until ${formatTime(slot.end)}" else formatTime(slot.start))
            }
            QuietText(if (slot.detail.isBlank()) label else "$label: ${slot.detail}")
        }
    }
}

@Composable
fun TaskSection(tasks: List<Task>, onToggle: (Int, Boolean) -> Unit) {
    Column {
        val left = tasks.count { !it.isCompleted }
        SectionTitle("Today's tasks") {
            val navigator = LocalNavigator.current
            TextButton({ navigator.open(TasksRoute()) }) { Text(if (tasks.isEmpty()) "All tasks" else if (left == 0) "All done" else "$left left") }
        }
        if (tasks.isEmpty()) QuietText("Nothing planned for today.")
        tasks.forEachIndexed { i, task ->
            if (i > 0) Line(Modifier.padding(start = 38.dp))
            CheckRow(task.title, task.isCompleted, { onToggle(task.id, it) }, strikeWhenDone = true)
        }
    }
}

@Composable
fun MoneySection(spending: Spending, ledger: Ledger) {
    val colors = AppTheme.colors
    val navigator = LocalNavigator.current
    Panel(onClick = { navigator.open(MoneyRoute()) }) {
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Column(Modifier.semantics(mergeDescendants = true) {}) {
                QuietText("Spent this month")
                Text(spending.month.asMoney(), style = AppTheme.type.figure)
            }
            Row {
                Amount("Today", spending.today.asMoney())
                Amount("This week", spending.week.asMoney())
            }
            Line()
            Row {
                Amount("Owed to you", ledger.theyOweMe.asMoney(), colors.positive)
                Amount("You owe", ledger.iOweThem.asMoney(), colors.negative)
            }
        }
    }
}

@Composable
private fun RowScope.Amount(label: String, amount: String, color: androidx.compose.ui.graphics.Color = AppTheme.colors.text) {
    Column(Modifier.weight(1f).semantics(mergeDescendants = true) {}) {
        QuietText(label)
        Text(amount, color = color, style = AppTheme.type.amount)
    }
}

@Composable
fun GoalAndRecovery(goal: Goal?, recovery: Recovery, today: LocalDate) {
    val navigator = LocalNavigator.current
    Column(verticalArrangement = Arrangement.spacedBy(28.dp)) {
        if (goal != null) {
            Column(
                Modifier.clip(Radius.control).clickable(role = Role.Button, onClickLabel = "Open goals") { navigator.open(GoalsRoute) },
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                SectionTitle("Top goal") { QuietText("${goal.progress}%") }
                Text(goal.title)
                ProgressLine(goal.progress / 100f)
                goal.targetDate?.let { QuietText((if (it < today) "Was due " else "By ") + it.short(today)) }
            }
        }
        Row(
            Modifier.fillMaxWidth().clip(Radius.panel).background(AppTheme.colors.positiveSoft)
                .clickable(role = Role.Button, onClickLabel = "Open recovery") { navigator.open(RecoveryRoute) }.padding(20.dp)
                .semantics(mergeDescendants = true) {},
            horizontalArrangement = Arrangement.spacedBy(20.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val days = recovery.streakDays
            if (days != null) {
                Text("$days", color = AppTheme.colors.positive, style = AppTheme.type.display)
            }
            Column(Modifier.weight(1f)) {
                Text(
                    when (days) {
                        null -> "Recovery"
                        1 -> "day of recovery"
                        else -> "days of recovery"
                    },
                    style = AppTheme.type.heading,
                )
                Text(
                    when (days) {
                        null -> "Nothing logged. It's here if you need it."
                        0 -> "Today is a new beginning."
                        else -> "One day at a time."
                    },
                    style = AppTheme.type.label,
                )
            }
        }
    }
}

@Composable
fun TrackerSection(trackers: List<Tracker>, today: LocalDate, onDone: (Int) -> Unit) {
    var showAll by rememberSaveable { mutableStateOf(false) }
    // The ones that have waited longest. Decided once, so a row doesn't vanish when it is marked done.
    val longest = remember(trackers.size) {
        trackers.sortedBy { it.lastDone ?: LocalDate.MIN }.take(SHOWN_TRACKERS).map { it.id }
    }
    Column {
        SectionTitle("Regular care")
        trackers.filter { showAll || it.id in longest }.forEachIndexed { i, tracker ->
            if (i > 0) Line()
            Row(Modifier.fillMaxWidth().heightIn(min = 60.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(tracker.title)
                    val last = tracker.lastDone
                    val overdue = last != null && last < today.minusDays(35)
                    Text(
                        (last?.relative(today) ?: "Not done yet") + if (overdue) ", overdue" else "",
                        style = AppTheme.type.label,
                        color = if (overdue) AppTheme.colors.negative else AppTheme.colors.quietText,
                    )
                }
                if (tracker.lastDone != today) {
                    TextButton({ onDone(tracker.id) }, Modifier.semantics { contentDescription = "Mark ${tracker.title} done today" }) {
                        Text("Done today")
                    }
                }
            }
        }
        if (trackers.size > SHOWN_TRACKERS) {
            TextButton({ showAll = !showAll }) { Text(if (showAll) "Show fewer" else "Show all ${trackers.size}") }
        }
    }
}

private const val SHOWN_TRACKERS = 4

@Composable
fun EventSection(events: List<UpcomingEvent>) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SectionTitle("Coming up")
        events.forEach { event ->
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                Box(Modifier.padding(top = 8.dp).size(6.dp).clip(CircleShape).background(AppTheme.colors.gold))
                Column {
                    Text(event.title, style = AppTheme.type.heading)
                    QuietText("${event.status}, ${event.dayLabel}")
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
        Text(UmarQuote.ARABIC, Modifier.fillMaxWidth(), style = AppTheme.type.arabic, color = AppTheme.colors.goldText, textAlign = TextAlign.Center)
        Text(UmarQuote.ENGLISH, textAlign = TextAlign.Center)
        QuietText(UmarQuote.AUTHOR)
        Text(UmarQuote.HONORIFIC, style = AppTheme.type.arabic.copy(fontSize = AppTheme.type.heading.fontSize, lineHeight = AppTheme.type.title.lineHeight), color = AppTheme.colors.quietText)
    }
}
