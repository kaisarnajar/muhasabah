package com.kaisarnajar.muhasabah.ui.deen

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.EditCalendar
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kaisarnajar.muhasabah.data.SpiritualHistoryDay
import com.kaisarnajar.muhasabah.domain.Memorization
import com.kaisarnajar.muhasabah.domain.Period
import com.kaisarnajar.muhasabah.domain.Prayer
import com.kaisarnajar.muhasabah.domain.PrayerCount
import com.kaisarnajar.muhasabah.domain.PrayerStatus
import com.kaisarnajar.muhasabah.domain.TAHAJJUD
import com.kaisarnajar.muhasabah.domain.prayerCounts
import com.kaisarnajar.muhasabah.domain.prayers
import com.kaisarnajar.muhasabah.domain.quranCount
import com.kaisarnajar.muhasabah.domain.quranText
import com.kaisarnajar.muhasabah.domain.status
import com.kaisarnajar.muhasabah.ui.LocalContainer
import com.kaisarnajar.muhasabah.ui.OnVisible
import com.kaisarnajar.muhasabah.ui.components.DayArch
import com.kaisarnajar.muhasabah.ui.components.Filter
import com.kaisarnajar.muhasabah.ui.components.ItemRow
import com.kaisarnajar.muhasabah.ui.components.Line
import com.kaisarnajar.muhasabah.ui.components.Message
import com.kaisarnajar.muhasabah.ui.components.Page
import com.kaisarnajar.muhasabah.ui.components.PeriodChips
import com.kaisarnajar.muhasabah.ui.components.ProgressLine
import com.kaisarnajar.muhasabah.ui.components.QuietText
import com.kaisarnajar.muhasabah.ui.components.SectionTitle
import com.kaisarnajar.muhasabah.ui.components.Sheet
import com.kaisarnajar.muhasabah.ui.components.SmallWindow
import com.kaisarnajar.muhasabah.ui.components.dayLight
import com.kaisarnajar.muhasabah.ui.components.label
import com.kaisarnajar.muhasabah.ui.components.sky
import com.kaisarnajar.muhasabah.ui.forms.PickDate
import com.kaisarnajar.muhasabah.ui.money.heading
import com.kaisarnajar.muhasabah.ui.nav.DeenRoute
import com.kaisarnajar.muhasabah.ui.nav.LocalNavigator
import com.kaisarnajar.muhasabah.ui.nav.RegisterRoute
import com.kaisarnajar.muhasabah.ui.resourceViewModel
import com.kaisarnajar.muhasabah.ui.theme.AppTheme
import com.kaisarnajar.muhasabah.ui.theme.Radius
import com.kaisarnajar.muhasabah.ui.theme.isLargeText
import java.time.LocalDate

/** A list of days with a few words each, opened from a number. */
private class Details(val title: String, val lines: List<Triple<LocalDate, String, PrayerStatus?>>)

private const val MATRIX_DAYS = 28

@Composable
fun StatisticsScreen() {
    val container = LocalContainer.current
    val navigator = LocalNavigator.current
    val model = resourceViewModel("history") { it.home.history }
    val state by model.state.collectAsStateWithLifecycle()
    val today = container.clock.today()
    val surahs = rememberSurahs()
    var filter by remember { mutableStateOf(Filter(Period.MONTH)) }
    var details by remember { mutableStateOf<Details?>(null) }
    OnVisible { model.refresh() }
    Page(
        "Statistics", state, model::refresh, navigator.back,
        actions = { IconButton({ navigator.open(RegisterRoute) }) { Icon(Icons.Rounded.CalendarToday, "Every day") } },
        top = { PeriodChips(filter, today, { filter = it }) },
        spacing = 28.dp,
    ) { history ->
        val range = filter.range(today)
        val days = history.filter { it.date in range && it.date <= today }.sortedByDescending { it.date }
        val counts = prayerCounts(history, range, today)
        item("whole") {
            val five = counts.filter { it.prayer != TAHAJJUD }
            val prayed = five.sumOf { it.completed }
            val total = five.sumOf { it.total }
            Row(Modifier.padding(top = 20.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f).semantics(mergeDescendants = true) {}) {
                    QuietText("Prayed, ${filter.label(today).lowercase()}")
                    Text("${if (total == 0) 0 else prayed * 100 / total}%", style = AppTheme.type.display)
                    QuietText("$prayed of $total prayers, ${five.sumOf { it.jamaat }} with jama'at")
                }
                DayArch(if (total == 0) 0f else prayed / total.toFloat(), 64.dp)
            }
        }
        item("matrix") { Matrix(history, today) }
        item("prayers") {
            Column {
                SectionTitle("Each prayer")
                counts.forEachIndexed { i, count ->
                    if (i > 0) Line()
                    PrayerLine(count) {
                        details = Details(count.prayer, days.map { day -> Triple(day.date, day.status(count.prayer).label, day.status(count.prayer)) })
                    }
                }
            }
        }
        item("quran") {
            val quran = quranCount(days)
            Column(
                Modifier.clickable(role = Role.Button, onClickLabel = "Show days") {
                    details = Details("Quran memorization", days.filter { Memorization.parse(it.quranMemorization) != null }
                        .map { Triple(it.date, quranText(it.quranMemorization, surahs).orEmpty(), null) })
                },
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                SectionTitle("Quran memorization")
                Row {
                    listOf(quran.days to "days", quran.verses to "verses", quran.surahs to "surahs").forEach { (n, label) ->
                        Column(Modifier.weight(1f).semantics(mergeDescendants = true) {}) {
                            Text("$n", style = AppTheme.type.figure)
                            QuietText(label)
                        }
                    }
                }
            }
        }
        listOf(
            "Good deeds" to days.filterNot { it.otherActivities.isNullOrBlank() }.map { Triple(it.date, it.otherActivities!!, null) },
            "Shortcomings" to days.filterNot { it.shortcomings.isNullOrBlank() }.map { Triple(it.date, it.shortcomings!!, null) },
        ).forEach { (title, lines) ->
            item(title) {
                Column {
                    SectionTitle(title) { if (lines.size > 3) TextButton({ details = Details(title, lines) }) { Text("All ${lines.size}") } }
                    if (lines.isEmpty()) QuietText("Nothing written in this period.", Modifier.padding(top = 8.dp))
                    lines.take(3).forEach { (day, text) -> ItemRow(text, details = day.heading(today), maxLines = 3) }
                }
            }
        }
    }
    details?.let { shown ->
        Sheet(shown.title, { details = null }) {
            if (shown.lines.isEmpty()) item { QuietText("Nothing in this period.") }
            items(shown.lines) { (day, text, status) ->
                ItemRow(day.heading(today), details = text, onClick = { details = null; navigator.open(DeenRoute(day.toString())) }) {
                    val prayer = Prayer.ofHabit(shown.title)
                    if (status != null && prayer != null) SmallWindow(prayer, status, 26.dp)
                }
            }
        }
    }
}

@Composable
private fun PrayerLine(count: PrayerCount, onClick: () -> Unit) {
    Column(
        Modifier.fillMaxWidth().clip(Radius.control).clickable(role = Role.Button, onClickLabel = "Show days", onClick = onClick)
            .heightIn(min = 64.dp).padding(vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(count.prayer)
                QuietText("${count.completed} of ${count.total} days" + if (count.prayer != TAHAJJUD) ", ${count.jamaat} with jama'at" else ", optional")
            }
            Text("${count.percent}%", style = AppTheme.type.amount)
        }
        ProgressLine(count.completed / count.total.toFloat(), brush = Prayer.ofHabit(count.prayer)?.let { Brush.horizontalGradient(it.sky.marks(AppTheme.colors.isDark)) }, height = 10.dp)
    }
}

/** Four weeks as a mosaic: a column for each day, a row for each prayer. */
@Composable
private fun Matrix(history: List<SpiritualHistoryDay>, today: LocalDate) {
    val colors = AppTheme.colors
    val days = (MATRIX_DAYS - 1L downTo 0L).map(today::minusDays)
    val byDate = history.associateBy { it.date }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SectionTitle("Last four weeks")
        val large = isLargeText()
        val row = if (large) 36.dp else 24.dp
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Column(Modifier.width(if (large) 116.dp else 60.dp)) {
                Prayer.entries.forEach { Column(Modifier.height(row), Arrangement.Center) { QuietText(it.habit) } }
            }
            Canvas(
                Modifier.weight(1f).height(row * Prayer.entries.size).semantics {
                    contentDescription = Prayer.entries.joinToString(prefix = "Last four weeks. ") { p ->
                        "${p.habit} on ${days.count { (byDate[it]?.status(p.habit) ?: PrayerStatus.NONE) != PrayerStatus.NONE }} days"
                    }
                },
            ) {
                val step = size.width / MATRIX_DAYS
                val w = step * 0.72f
                val h = 16.dp.toPx()
                val radius = CornerRadius(3.dp.toPx())
                days.forEachIndexed { x, day ->
                    Prayer.entries.forEachIndexed { y, prayer ->
                        val at = Offset(x * step, y * row.toPx() + (row.toPx() - h) / 2)
                        val sky = Brush.verticalGradient(prayer.sky.marks(colors.isDark), at.y, at.y + h)
                        when (byDate[day]?.status(prayer.habit) ?: PrayerStatus.NONE) {
                            PrayerStatus.JAMAAT -> drawRoundRect(sky, at, Size(w, h), radius)
                            PrayerStatus.INDIVIDUAL -> drawRoundRect(sky, at + Offset(0f, h * 0.45f), Size(w, h * 0.55f), radius)
                            PrayerStatus.NONE -> drawRoundRect(colors.line, at + Offset(0.5f, 0.5f), Size(w, h), radius, Stroke(1.dp.toPx()))
                        }
                    }
                }
            }
        }
        QuietText("A full mark is with jama'at, a half mark is prayed alone, and an outline is not prayed.")
    }
}

/** The register: every day on record, newest first. Any day can be opened and corrected. */
@Composable
fun RegisterScreen() {
    val container = LocalContainer.current
    val navigator = LocalNavigator.current
    val model = resourceViewModel("history") { it.home.history }
    val state by model.state.collectAsStateWithLifecycle()
    val today = container.clock.today()
    val surahs = rememberSurahs()
    var filter by remember { mutableStateOf(Filter()) }
    var picking by rememberSaveable { mutableStateOf(false) }
    OnVisible { model.refresh() }
    Page(
        "Every day", state, model::refresh, navigator.back,
        actions = { IconButton({ picking = true }) { Icon(Icons.Rounded.EditCalendar, "Open a past day") } },
        top = { PeriodChips(filter, today, { filter = it }, years = state.value.orEmpty().map { it.date.year }) },
    ) { history ->
        val range = filter.range(today)
        val days = history.filter { it.date in range }.sortedByDescending { it.date }
        if (days.isEmpty()) {
            item { Message(Icons.Rounded.CalendarToday, "No days here", "Open a past day to fill it in.", action = "Choose a day") { picking = true } }
        }
        items(days, { it.date.toString() }) { day ->
            val others = day.habits.count { it.isCompleted } - day.prayers
            ItemRow(
                day.date.heading(today),
                details = listOfNotNull(
                    "${day.prayers} of 5 prayers", if (others == 1) "1 other habit" else "$others other habits".takeIf { others > 0 }, quranText(day.quranMemorization, surahs),
                    day.otherActivities?.takeIf { it.isNotBlank() },
                    day.shortcomings?.takeIf { it.isNotBlank() }?.let { "Shortcomings: $it" },
                ).joinToString("\n"),
                onClick = { navigator.open(DeenRoute(day.date.toString())) },
            ) { DayArch(dayLight(day.prayers), 24.dp) }
        }
    }
    if (picking) PickDate(today.minusDays(1), today, { picking = false }) { picking = false; navigator.open(DeenRoute(it.toString())) }
}
