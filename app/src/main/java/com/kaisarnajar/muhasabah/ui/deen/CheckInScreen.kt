package com.kaisarnajar.muhasabah.ui.deen

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.CloudOff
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
import androidx.compose.ui.graphics.Color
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
import com.kaisarnajar.muhasabah.domain.appDate
import com.kaisarnajar.muhasabah.domain.quranText
import com.kaisarnajar.muhasabah.domain.toHijri
import com.kaisarnajar.muhasabah.ui.LocalContainer
import com.kaisarnajar.muhasabah.ui.Notices
import com.kaisarnajar.muhasabah.ui.OnVisible
import com.kaisarnajar.muhasabah.ui.components.Band
import com.kaisarnajar.muhasabah.ui.components.CheckRow
import com.kaisarnajar.muhasabah.ui.components.DeepStatusBar
import com.kaisarnajar.muhasabah.ui.components.Field
import com.kaisarnajar.muhasabah.ui.components.Kicker
import com.kaisarnajar.muhasabah.ui.components.LoadingBlocks
import com.kaisarnajar.muhasabah.ui.components.Message
import com.kaisarnajar.muhasabah.ui.components.Panel
import com.kaisarnajar.muhasabah.ui.components.PrayerTiles
import com.kaisarnajar.muhasabah.ui.components.ProgressRing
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
    val day = state.day
    val scroll = rememberScrollState()

    Column(
        Modifier.fillMaxSize().imePadding().verticalScroll(scroll).padding(bottom = Space.group),
    ) {
        Band {
            Row(Modifier.fillMaxWidth().padding(start = Space.margin, end = 8.dp, top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Kicker("Deen")
                    val near = state.date >= today.minusDays(1)
                    Text(
                        if (near) state.date.relative(today) else state.date.title(),
                        Modifier.semantics { heading() }, style = AppTheme.type.title,
                    )
                    val hijri = state.date.toHijri(session?.user?.settings?.hijriOffset ?: 0)
                    Text(if (near) "${state.date.long()}, $hijri" else "$hijri", style = AppTheme.type.label, color = AppTheme.colors.quietOnDeep)
                }
                IconButton({ viewModel.open(state.date.minusDays(1)) }) { Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, "Previous day") }
                IconButton({ viewModel.open(state.date.plusDays(1)) }, enabled = state.date < today) {
                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, "Next day")
                }
            }
            Week(state, today, viewModel::open)
        }
        Shortcuts()
        if (day != null) {
            Panel(Modifier.padding(horizontal = Space.margin).padding(bottom = 16.dp)) {
                SectionTitle("Prayers", Modifier.padding(bottom = 10.dp)) {
                    QuietText("${day.habits.count { it.isPrayer && it.isCompleted }} of ${Prayer.entries.size} prayed")
                }
                PrayerTiles(day, state.schedule?.day(state.date), first = null, viewModel::setPrayer)
            }
        }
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
            else -> LoadingBlocks(Modifier.padding(horizontal = Space.margin))
        }
    }
    DeepStatusBar(scroll)
}

/** The other parts of Deen. */
@Composable
private fun Shortcuts() {
    val navigator = LocalNavigator.current
    Row(
        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = Space.margin, vertical = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        listOf(
            "Azkaar" to AzkaarRoute(), "Duas" to DuasRoute, "Calendar" to EventsRoute, "Statistics" to StatisticsRoute,
        ).forEach { (label, route) ->
            Box(
                Modifier.clip(CircleShape).background(AppTheme.colors.surface).border(1.dp, AppTheme.colors.outline, CircleShape).clickable(role = Role.Button) { navigator.open(route) }
                    .heightIn(min = 48.dp).padding(horizontal = 18.dp),
                contentAlignment = Alignment.Center,
            ) { Text(label, style = AppTheme.type.label) }
        }
    }
}

/** Seven days, each with a ring that closes with its prayers. */
@Composable
private fun Week(state: CheckInState, today: LocalDate, open: (LocalDate) -> Unit) {
    val end = minOf(state.date.plusDays(3), today)
    val byDate = remember(state.history) { state.history.associateBy(SpiritualHistoryDay::date) }
    Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 14.dp).selectableGroup()) {
        (6L downTo 0L).map(end::minusDays).forEach { date ->
            val selected = date == state.date
            // The open day follows each tap; the history is only as new as the last refresh.
            val prayed = state.day?.takeIf { it.date == date }?.let { day -> day.habits.count { it.isPrayer && it.isCompleted } }
                ?: byDate[date]?.habits?.count { it.isCompleted && Prayer.ofHabit(it.name) != null } ?: 0
            Column(
                Modifier
                    .weight(1f)
                    .clip(Radius.control)
                    .background(if (selected) Color.White.copy(alpha = 0.14f) else Color.Transparent)
                    .selectable(selected, role = Role.Tab) { open(date) }
                    .semantics(mergeDescendants = true) { contentDescription = "${date.long()}, $prayed of 5 prayers" }
                    .padding(vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Column(Modifier.clearAndSetSemantics {}, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        date.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.ENGLISH), maxLines = 1, softWrap = false,
                        style = AppTheme.type.caption,
                    )
                    ProgressRing(prayed / Prayer.entries.size.toFloat())
                    Text("${date.dayOfMonth}", style = AppTheme.type.label)
                }
            }
        }
    }
}

@Composable
private fun Day(state: CheckInState, day: SpiritualDay, viewModel: CheckInViewModel) {
    val others = day.habits.filterNot { it.isPrayer }
    Column(Modifier.padding(horizontal = Space.margin), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        if (others.isNotEmpty()) {
            Panel {
                val navigator = LocalNavigator.current
                SectionTitle("Azkaar and habits") {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        QuietText("${others.count { it.isCompleted }} of ${others.size}")
                        TextButton({ navigator.open(HabitsRoute) }) { Text("Edit") }
                    }
                }
                others.forEach { habit ->
                    CheckRow(habit.name, habit.isCompleted, { viewModel.setHabit(habit.id, it) }) {
                        if (habit.isOptional) QuietText("Optional")
                    }
                }
            }
        }
        Panel {
            val surahs = rememberSurahs()
            var editing by rememberSaveable { mutableStateOf(false) }
            val memorized = quranText(day.quranMemorization, surahs)
            SectionTitle("Quran memorization") {
                TextButton({ editing = true }, enabled = surahs.isNotEmpty()) { Text(if (memorized == null) "Add" else "Change") }
            }
            if (memorized == null) QuietText("Nothing recorded for this day.") else Text(memorized)
            if (editing) QuranEditor(day.date, day.quranMemorization, surahs) { editing = false }
        }
        Panel { Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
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
        } }
    }
}
