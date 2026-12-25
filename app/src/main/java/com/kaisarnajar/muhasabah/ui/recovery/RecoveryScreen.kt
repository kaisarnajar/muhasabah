package com.kaisarnajar.muhasabah.ui.recovery

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kaisarnajar.muhasabah.data.RelapseLog
import com.kaisarnajar.muhasabah.data.repo.body
import com.kaisarnajar.muhasabah.domain.APP_ZONE
import com.kaisarnajar.muhasabah.domain.appDate
import com.kaisarnajar.muhasabah.domain.formatTime
import com.kaisarnajar.muhasabah.domain.streakDays
import com.kaisarnajar.muhasabah.ui.LocalContainer
import com.kaisarnajar.muhasabah.ui.Notices
import com.kaisarnajar.muhasabah.ui.OnVisible
import com.kaisarnajar.muhasabah.ui.components.Chips
import com.kaisarnajar.muhasabah.ui.components.Field
import com.kaisarnajar.muhasabah.ui.components.Filter
import com.kaisarnajar.muhasabah.ui.components.ItemRow
import com.kaisarnajar.muhasabah.ui.components.Line
import com.kaisarnajar.muhasabah.ui.components.MenuItem
import com.kaisarnajar.muhasabah.ui.components.MoreMenu
import com.kaisarnajar.muhasabah.ui.components.Page
import com.kaisarnajar.muhasabah.ui.components.PeriodChips
import com.kaisarnajar.muhasabah.ui.components.QuietText
import com.kaisarnajar.muhasabah.ui.components.SectionTitle
import com.kaisarnajar.muhasabah.ui.forms.Confirm
import com.kaisarnajar.muhasabah.ui.forms.DateField
import com.kaisarnajar.muhasabah.ui.forms.Editor
import com.kaisarnajar.muhasabah.ui.forms.Sentences
import com.kaisarnajar.muhasabah.ui.forms.TimeField
import com.kaisarnajar.muhasabah.ui.forms.rememberSaver
import com.kaisarnajar.muhasabah.ui.money.heading
import com.kaisarnajar.muhasabah.ui.nav.LocalNavigator
import com.kaisarnajar.muhasabah.ui.recordsViewModel
import com.kaisarnajar.muhasabah.ui.theme.AppTheme
import com.kaisarnajar.muhasabah.ui.theme.Radius
import com.kaisarnajar.muhasabah.ui.theme.Space
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.TextStyle
import java.time.temporal.ChronoUnit
import java.util.Locale

@Composable
fun RecoveryScreen() {
    val container = LocalContainer.current
    val lists = container.lists
    val model = recordsViewModel(lists.relapses)
    val state by model.state.collectAsStateWithLifecycle()
    val today = lists.today()
    var filter by remember { mutableStateOf(Filter()) }
    var year by rememberSaveable { mutableIntStateOf(today.year) }
    var adding by rememberSaveable { mutableStateOf(false) }
    var editing by remember { mutableStateOf<RelapseLog?>(null) }
    var deleting by remember { mutableStateOf<RelapseLog?>(null) }
    Notices(model)
    OnVisible { model.refresh() }
    Page("Recovery", state, model::refresh, LocalNavigator.current.back, add = "Add log" to { adding = true }) { logs ->
        val days = streakDays(logs, container.clock.now())
        val byDay = logs.groupBy { it.date.appDate() }
        val years = (byDay.keys.map { it.year } + today.year).distinct().sortedDescending()
        item {
            Column(
                Modifier.fillMaxWidth().clip(Radius.panel).background(AppTheme.colors.positiveSoft).padding(24.dp).semantics(mergeDescendants = true) {},
            ) {
                if (days != null) Text("$days", style = AppTheme.type.display, color = AppTheme.colors.positive)
                Text(
                    when (days) {
                        null -> "A quiet place for you"
                        1 -> "day of recovery"
                        else -> "days of recovery"
                    },
                    style = AppTheme.type.heading,
                )
                Text(
                    when (days) {
                        null -> "Nothing is logged. If a hard moment comes, you can write about it here. Only you can see it."
                        0 -> "Today is a new beginning. Be kind to yourself."
                        else -> "One day at a time. Every day counts, and none of them is lost."
                    },
                    Modifier.padding(top = 4.dp),
                )
            }
        }
        item {
            Column(Modifier.padding(top = Space.group), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SectionTitle("The year") { QuietText("${byDay.filterKeys { it.year == year }.values.sumOf { it.size }} logged") }
                if (years.size > 1) Chips(years, year, { year = it }, inset = 0.dp) { "$it" }
                Heatmap(year, today, byDay.mapValues { it.value.size })
                QuietText("A square with a dot is a day with a log.")
            }
        }
        item {
            SectionTitle("Logs", Modifier.padding(top = Space.group))
            PeriodChips(filter, today, { filter = it }, years = years, inset = 0.dp)
        }
        val shown = logs.filter { it.date.appDate() in filter.range(today) }
        item { QuietText(if (shown.size == 1) "1 log in this period" else "${shown.size} logs in this period", Modifier.padding(vertical = 8.dp)) }
        items(shown, { it.id }) { log ->
            val at = log.date.atZone(APP_ZONE)
            val label = "${at.toLocalDate().heading(today)}, ${formatTime(at.toLocalTime())}"
            Line()
            ItemRow(label, Modifier.animateItem(), log.notes, { editing = log }) {
                MoreMenu(label, MenuItem("Edit") { editing = log }, MenuItem("Delete", true) { deleting = log })
            }
        }
    }
    if (adding) LogEditor(null) { adding = false }
    editing?.let { LogEditor(it) { editing = null } }
    deleting?.let { log ->
        Confirm("Delete this log?", "The log and what you wrote are deleted, and your days are counted again.", "Delete", { deleting = null }) { model.change { lists.relapses.delete(log.id) } }
    }
}

/** The year as weeks of small squares. */
@Composable
private fun Heatmap(year: Int, today: LocalDate, counts: Map<LocalDate, Int>) {
    val colors = AppTheme.colors
    val measurer = rememberTextMeasurer()
    val monthStyle = AppTheme.type.caption.copy(color = colors.quietText)
    val first = LocalDate.of(year, 1, 1)
    val origin = first.minusDays((first.dayOfWeek.value % 7).toLong())
    val length = first.lengthOfYear()
    val weeks = (ChronoUnit.DAYS.between(origin, first).toInt() + length + 6) / 7
    val scroll = rememberScrollState()
    LaunchedEffect(year, scroll.maxValue) {
        if (year == today.year && scroll.maxValue != Int.MAX_VALUE) scroll.scrollTo((scroll.maxValue * today.dayOfYear / length.toFloat()).toInt())
    }
    val logged = counts.filterKeys { it.year == year }
    Row(
        Modifier.horizontalScroll(scroll).semantics {
            contentDescription = "$year: " + if (logged.isEmpty()) "no logs" else "logs on ${logged.size} days"
        },
    ) {
        Canvas(Modifier.width((weeks * 15).dp).height(130.dp)) {
            val step = 15.dp.toPx()
            val cell = Size(11.dp.toPx(), 11.dp.toPx())
            val corner = CornerRadius(3.dp.toPx())
            val top = 24.dp.toPx()
            repeat(length) { i ->
                val day = first.plusDays(i.toLong())
                val position = ChronoUnit.DAYS.between(origin, day).toInt()
                val at = Offset(position / 7 * step, top + position % 7 * step)
                val count = counts[day] ?: 0
                when {
                    count > 0 -> {
                        drawRoundRect(colors.info.copy(alpha = if (count == 1) 0.65f else 1f), at, cell, corner)
                        drawCircle(colors.background, 2.2f.dp.toPx(), at + Offset(cell.width / 2, cell.height / 2))
                    }
                    day > today -> drawRoundRect(colors.line.copy(alpha = 0.6f), at, cell, corner, Stroke(1.dp.toPx()))
                    else -> drawRoundRect(colors.positive.copy(alpha = 0.22f), at, cell, corner)
                }
                if (day.dayOfMonth == 1) {
                    drawText(measurer, day.month.getDisplayName(TextStyle.SHORT, Locale.ENGLISH), Offset(at.x, 0f), monthStyle, softWrap = false)
                }
            }
        }
    }
}

@Composable
private fun LogEditor(existing: RelapseLog?, onClose: () -> Unit) {
    val container = LocalContainer.current
    val logs = container.lists.relapses
    val saver = rememberSaver()
    val start = remember { (existing?.date ?: container.clock.now()).atZone(APP_ZONE) }
    var date by rememberSaveable { mutableStateOf<LocalDate>(start.toLocalDate()) }
    var time by rememberSaveable { mutableStateOf<LocalTime>(start.toLocalTime().withSecond(0).withNano(0)) }
    var notes by rememberSaveable { mutableStateOf(existing?.notes.orEmpty()) }
    val moved = date != start.toLocalDate() || time != start.toLocalTime().withSecond(0).withNano(0)
    Editor(if (existing == null) "New log" else "Edit log", saver, moved || notes != existing?.notes.orEmpty(), {
        val moment = if (existing != null && !moved) existing.date else date.atTime(time).atZone(APP_ZONE).toInstant()
        saver.save(onClose) {
            val body = body("date" to moment, "notes" to notes)
            if (existing == null) logs.create(body) else logs.replace(existing.id, body)
        }
    }, onClose) {
        QuietText("Being honest with yourself takes courage. Only you can see this.")
        DateField(date, { date = it }, "Day", error = saver.problem("date"), latest = container.clock.today())
        TimeField(time, { time = it }, "Time")
        Field(
            notes, { notes = it }, "Notes (optional)", hint = "What led to it, and what might help next time", error = saver.problem("notes"),
            minLines = 5, keyboard = Sentences,
        )
    }
}
