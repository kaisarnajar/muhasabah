package com.kaisarnajar.muhasabah.ui.deen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kaisarnajar.muhasabah.data.IslamicCalendar
import com.kaisarnajar.muhasabah.data.IslamicEvent
import com.kaisarnajar.muhasabah.data.IslamicMonth
import com.kaisarnajar.muhasabah.domain.toHijri
import com.kaisarnajar.muhasabah.ui.Loaded
import com.kaisarnajar.muhasabah.ui.LocalContainer
import com.kaisarnajar.muhasabah.ui.components.Chips
import com.kaisarnajar.muhasabah.ui.components.Line
import com.kaisarnajar.muhasabah.ui.components.Message
import com.kaisarnajar.muhasabah.ui.components.Page
import com.kaisarnajar.muhasabah.ui.components.Panel
import com.kaisarnajar.muhasabah.ui.components.QuietText
import com.kaisarnajar.muhasabah.ui.components.SearchField
import com.kaisarnajar.muhasabah.ui.nav.LocalNavigator
import com.kaisarnajar.muhasabah.ui.theme.AppTheme
import com.kaisarnajar.muhasabah.ui.theme.Space
import com.kaisarnajar.muhasabah.ui.theme.isLargeText

private enum class EventKind(val key: String?, val filter: String, val label: String) {
    ALL(null, "All events", ""),
    FAST("SUNNAH_FAST", "Sunnah fasts", "Sunnah fasting"),
    EID("EID", "Major Eids", "Major Eid"),
    NIGHT("SPECIAL_NIGHT", "Nights of worship", "Night of worship"),
    HISTORY("HISTORICAL", "Historical events", "Historical event"),
    SACRED("SACRED_MONTH", "Sacred months", "Sacred month"),
}

/** The events of the Islamic year, beginning with the month we are in. */
@Composable
fun EventsScreen() {
    val container = LocalContainer.current
    val session by container.session.session.collectAsStateWithLifecycle()
    val today = container.clock.today().toHijri(session?.user?.settings?.hijriOffset ?: 0)
    val calendar by produceState<IslamicCalendar?>(null) { value = container.content.calendar() }
    var kind by rememberSaveable { mutableStateOf(EventKind.ALL) }
    var search by rememberSaveable { mutableStateOf("") }
    Page(
        "Islamic calendar", Loaded(calendar), {}, LocalNavigator.current.back,
        top = {
            SearchField(search, { search = it }, "Search events", Modifier.padding(horizontal = Space.margin))
            Chips(EventKind.entries, kind, { kind = it }, Modifier.padding(top = 8.dp)) { it.filter }
        },
        spacing = 24.dp,
    ) { all ->
        val words = search.trim()
        val shown = all.events.filter { event ->
            (kind.key == null || event.category == kind.key) &&
                (words.isEmpty() || listOf(event.title, event.description, event.monthName, event.dayLabel).any { it.contains(words, true) })
        }.groupBy { it.monthNum }
        val narrowed = words.isNotEmpty() || kind != EventKind.ALL
        val months = all.months.sortedBy { (it.monthNum - today.month + 12) % 12 }.filter { !narrowed || it.monthNum in shown }
        item {
            Column(Modifier.padding(top = 12.dp)) {
                QuietText("Today")
                Text("$today", style = AppTheme.type.title)
            }
        }
        if (months.isEmpty()) item { Message(Icons.Rounded.Event, "Nothing found", "Try other words or another kind of event.") }
        months.forEach { month ->
            item(month.monthNum) {
                if (month.monthNum == today.month) Panel { Month(month, shown[month.monthNum].orEmpty(), true, today.day) }
                else Month(month, shown[month.monthNum].orEmpty(), false, 0)
            }
        }
    }
}

@Composable
private fun Month(month: IslamicMonth, events: List<IslamicEvent>, current: Boolean, day: Int) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(month.name, Modifier.semantics { heading() }, style = AppTheme.type.heading)
        val notes = listOfNotNull("This month".takeIf { current }, "Sacred month".takeIf { month.isSacred })
        if (notes.isNotEmpty()) Text(notes.joinToString(", "), style = AppTheme.type.label, color = AppTheme.colors.goldText)
        QuietText(month.overview)
        events.forEach { event ->
            Line()
            val now = current && day in event.dayStart..(event.dayEnd ?: event.dayStart)
            val content = @Composable {
                Text(event.dayLabel, Modifier.width(92.dp), style = AppTheme.type.label, color = if (now) AppTheme.colors.goldText else AppTheme.colors.text)
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(event.title, style = AppTheme.type.label)
                    QuietText((if (now) "Today. " else "") + EventKind.entries.first { it.key == event.category }.label)
                    Text(event.description)
                    event.notes?.let { QuietText(it) }
                }
            }
            if (isLargeText()) Column(Modifier.padding(vertical = 8.dp)) { content() }
            else Row(Modifier.padding(vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) { content() }
        }
    }
}
