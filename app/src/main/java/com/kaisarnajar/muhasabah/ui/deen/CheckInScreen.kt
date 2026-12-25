package com.kaisarnajar.muhasabah.ui.deen

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kaisarnajar.muhasabah.data.SpiritualDay
import com.kaisarnajar.muhasabah.data.SpiritualHistoryDay
import com.kaisarnajar.muhasabah.domain.Prayer
import com.kaisarnajar.muhasabah.domain.PrayerStatus
import com.kaisarnajar.muhasabah.domain.appDate
import com.kaisarnajar.muhasabah.domain.formatTime
import com.kaisarnajar.muhasabah.domain.prayerStatus
import com.kaisarnajar.muhasabah.domain.quranText
import com.kaisarnajar.muhasabah.domain.toHijri
import com.kaisarnajar.muhasabah.ui.LocalContainer
import com.kaisarnajar.muhasabah.ui.Notices
import com.kaisarnajar.muhasabah.ui.OnVisible
import com.kaisarnajar.muhasabah.ui.components.Arch
import com.kaisarnajar.muhasabah.ui.components.CheckRow
import com.kaisarnajar.muhasabah.ui.components.Field
import com.kaisarnajar.muhasabah.ui.components.Line
import com.kaisarnajar.muhasabah.ui.components.LoadingBlocks
import com.kaisarnajar.muhasabah.ui.components.Message
import com.kaisarnajar.muhasabah.ui.components.PrayerColumns
import com.kaisarnajar.muhasabah.ui.components.PrayerRow
import com.kaisarnajar.muhasabah.ui.components.QuietText
import com.kaisarnajar.muhasabah.ui.components.SavedNote
import com.kaisarnajar.muhasabah.ui.components.SectionTitle
import com.kaisarnajar.muhasabah.ui.factoryOf
import com.kaisarnajar.muhasabah.ui.long
import com.kaisarnajar.muhasabah.ui.nav.AzkaarRoute
import com.kaisarnajar.muhasabah.ui.nav.DuasRoute
import com.kaisarnajar.muhasabah.ui.nav.EventsRoute
import com.kaisarnajar.muhasabah.ui.nav.HabitsRoute
import com.kaisarnajar.muhasabah.ui.nav.LocalNavigator
import com.kaisarnajar.muhasabah.ui.nav.StatisticsRoute
import com.kaisarnajar.muhasabah.ui.relative
import com.kaisarnajar.muhasabah.ui.rememberNow
import com.kaisarnajar.muhasabah.ui.savedLabel
import com.kaisarnajar.muhasabah.ui.theme.AppTheme
import com.kaisarnajar.muhasabah.ui.theme.Radius
import com.kaisarnajar.muhasabah.ui.theme.Space
import com.kaisarnajar.muhasabah.ui.title
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

@Composable
fun CheckInScreen(
    start: LocalDate? = null,
    viewModel: CheckInViewModel = viewModel(factory = factoryOf { CheckInViewModel(it.home, it.clock, start) }),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val container = LocalContainer.current
    val session by container.session.session.collectAsStateWithLifecycle()
    val nowState = rememberNow(container.clock)
    val today by remember { derivedStateOf { nowState.value.appDate() } }
    Notices(viewModel)
    OnVisible { viewModel.refresh() }

    Column(
        Modifier.fillMaxSize().statusBarsPadding().imePadding().verticalScroll(rememberScrollState())
            .padding(bottom = Space.group),
    ) {
        Row(Modifier.fillMaxWidth().padding(start = Space.margin, end = 8.dp, top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                val near = state.date >= today.minusDays(1)
                Text(
                    if (near) state.date.relative(today) else state.date.title(),
                    Modifier.semantics { heading() }, style = AppTheme.type.title,
                )
                val hijri = state.date.toHijri(session?.user?.settings?.hijriOffset ?: 0)
                QuietText(if (near) "${state.date.long()}, $hijri" else "$hijri")
            }
            IconButton({ viewModel.open(state.date.minusDays(1)) }) { Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, "Previous day") }
            IconButton({ viewModel.open(state.date.plusDays(1)) }, enabled = state.date < today) {
                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, "Next day")
            }
        }
        Week(state, today, viewModel::open)
        Shortcuts()
        val day = state.day
        val error = state.error
        val savedAt = state.savedAt
        if (day != null && error != null && savedAt != null) {
            SavedNote(
                (if (error.isOffline) "Offline. " else "Couldn't refresh. ") + "Last updated ${savedAt.savedLabel(nowState.value)}",
                Modifier.padding(start = Space.margin, end = Space.margin, bottom = 16.dp),
            )
        }
        when {
            day != null -> Day(state, day, viewModel)
            error != null -> Message(
                Icons.Rounded.CloudOff, "This day couldn't be loaded", error.message,
                action = "Try again", onAction = viewModel::refresh,
            )
            else -> LoadingBlocks()
        }
    }
}

/** The other parts of Deen. */
@Composable
private fun Shortcuts() {
    val navigator = LocalNavigator.current
    Row(
        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = Space.margin).padding(bottom = 24.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        listOf(
            Triple("Azkaar", Icons.Rounded.WbTwilight, AzkaarRoute()),
            Triple("Duas", Icons.Rounded.AutoStories, DuasRoute),
            Triple("Calendar", Icons.Rounded.Event, EventsRoute),
            Triple("Statistics", Icons.Rounded.Insights, StatisticsRoute),
        ).forEach { (label, icon, route) ->
            Column(
                Modifier.clip(Radius.control).background(AppTheme.colors.surface).clickable(role = Role.Button) { navigator.open(route) }
                    .widthIn(min = 84.dp).padding(horizontal = 12.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(icon, null, tint = AppTheme.colors.goldText)
                Text(label, style = AppTheme.type.caption)
            }
        }
    }
}

/** Seven small arches, each as full of light as the day had prayers. */
@Composable
private fun Week(state: CheckInState, today: LocalDate, open: (LocalDate) -> Unit) {
    val colors = AppTheme.colors
    val end = minOf(state.date.plusDays(3), today)
    val byDate = remember(state.history) { state.history.associateBy(SpiritualHistoryDay::date) }
    Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 16.dp).selectableGroup()) {
        (6L downTo 0L).map(end::minusDays).forEach { date ->
            val selected = date == state.date
            // The open day follows each tap; the history is only as new as the last refresh.
            val prayed = state.day?.takeIf { it.date == date }?.let { day -> day.habits.count { it.isPrayer && it.isCompleted } }
                ?: byDate[date]?.habits?.count { it.isCompleted && Prayer.ofHabit(it.name) != null } ?: 0
            Column(
                Modifier
                    .weight(1f)
                    .clip(Radius.control)
                    .background(if (selected) colors.surface else colors.background)
                    .border(1.dp, if (selected) colors.line else colors.background, Radius.control)
                    .selectable(selected, role = Role.Tab) { open(date) }
                    .semantics(mergeDescendants = true) { contentDescription = "${date.long()}, $prayed of 5 prayers" }
                    .padding(vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Column(Modifier.clearAndSetSemantics {}, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        date.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.ENGLISH), maxLines = 1, softWrap = false,
                        style = AppTheme.type.caption, color = if (selected) colors.text else colors.quietText,
                    )
                    // Only a whole day fills the tip: the arch is narrow there, so 4 of 5 would look the same.
                    Arch(if (prayed == 5) 1f else prayed * 0.16f, width = 24.dp)
                    Text("${date.dayOfMonth}", style = AppTheme.type.label, color = if (selected) colors.text else colors.quietText)
                }
            }
        }
    }
}

@Composable
private fun Day(state: CheckInState, day: SpiritualDay, viewModel: CheckInViewModel) {
    val prayers = Prayer.entries.mapNotNull { p -> day.habits.find { it.name == p.habit }?.let { p to it } }
    val others = day.habits.filterNot { it.isPrayer }
    val times = state.schedule?.day(state.date)
    Column(Modifier.padding(horizontal = Space.margin), verticalArrangement = Arrangement.spacedBy(Space.group)) {
        Column {
            val done = prayers.count { it.second.isCompleted }
            val jamaat = prayers.count { it.second.prayerStatus == PrayerStatus.JAMAAT }
            SectionTitle("Prayers") { QuietText("$done of ${prayers.size}" + if (jamaat > 0) ", $jamaat in jamaat" else "") }
            PrayerColumns(Modifier.padding(top = 8.dp))
            prayers.forEachIndexed { i, (prayer, habit) ->
                if (i > 0) Line()
                PrayerRow(
                    prayer.habit, times?.time(prayer.timing)?.let(::formatTime), habit.prayerStatus,
                    { viewModel.setPrayer(habit.id, it) },
                )
            }
        }
        if (others.isNotEmpty()) {
            Column {
                val navigator = LocalNavigator.current
                SectionTitle("Azkaar and habits") {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        QuietText("${others.count { it.isCompleted }} of ${others.size}")
                        TextButton({ navigator.open(HabitsRoute) }) { Text("Edit") }
                    }
                }
                others.forEachIndexed { i, habit ->
                    if (i > 0) Line(Modifier.padding(start = 38.dp))
                    CheckRow(habit.name, habit.isCompleted, { viewModel.setHabit(habit.id, it) }) {
                        if (habit.isOptional) QuietText("Optional")
                    }
                }
            }
        }
        Column {
            val surahs = rememberSurahs()
            var editing by rememberSaveable { mutableStateOf(false) }
            val memorized = quranText(day.quranMemorization, surahs)
            SectionTitle("Quran memorization") {
                TextButton({ editing = true }, enabled = surahs.isNotEmpty()) { Text(if (memorized == null) "Add" else "Change") }
            }
            if (memorized == null) QuietText("Nothing recorded for this day.") else Text(memorized)
            if (editing) QuranEditor(day.date, day.quranMemorization, surahs) { editing = false }
        }
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            SectionTitle("Reflection")
            Note.entries.forEach { note ->
                val draft = state.drafts[note]
                Field(
                    draft?.text ?: note.of(day), { viewModel.edit(note, it) }, note.label,
                    error = draft?.error, hint = note.hint, minLines = 2,
                )
                if (draft != null && (draft.text != note.of(day) || draft.error != null)) {
                    TextButton({ viewModel.save(note) }, Modifier.align(Alignment.End), enabled = !draft.saving) {
                        Text(
                            when {
                                draft.saving -> "Saving"
                                draft.error != null -> "Try again"
                                else -> "Save"
                            },
                        )
                    }
                }
            }
        }
    }
}
