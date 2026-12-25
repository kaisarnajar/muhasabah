package com.kaisarnajar.muhasabah.ui.timetable

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Edit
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
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kaisarnajar.muhasabah.data.Timetable
import com.kaisarnajar.muhasabah.data.repo.body
import com.kaisarnajar.muhasabah.domain.APP_ZONE
import com.kaisarnajar.muhasabah.domain.CALCULATION_METHODS
import com.kaisarnajar.muhasabah.domain.GYM_TIMES
import com.kaisarnajar.muhasabah.domain.Prayer
import com.kaisarnajar.muhasabah.domain.PrayerStatus
import com.kaisarnajar.muhasabah.domain.Slot
import com.kaisarnajar.muhasabah.domain.SlotKind
import com.kaisarnajar.muhasabah.domain.formatTime
import com.kaisarnajar.muhasabah.domain.minuteOfDay
import com.kaisarnajar.muhasabah.domain.planDay
import com.kaisarnajar.muhasabah.domain.toDayTimes
import com.kaisarnajar.muhasabah.ui.LocalContainer
import com.kaisarnajar.muhasabah.ui.OnVisible
import com.kaisarnajar.muhasabah.ui.components.Field
import com.kaisarnajar.muhasabah.ui.components.Page
import com.kaisarnajar.muhasabah.ui.components.QuietText
import com.kaisarnajar.muhasabah.ui.components.SmallWindow
import com.kaisarnajar.muhasabah.ui.forms.ChoiceField
import com.kaisarnajar.muhasabah.ui.forms.Editor
import com.kaisarnajar.muhasabah.ui.forms.Sentences
import com.kaisarnajar.muhasabah.ui.forms.TimeField
import com.kaisarnajar.muhasabah.ui.forms.rememberSaver
import com.kaisarnajar.muhasabah.ui.nav.LocalNavigator
import com.kaisarnajar.muhasabah.ui.rememberNow
import com.kaisarnajar.muhasabah.ui.resourceViewModel
import com.kaisarnajar.muhasabah.ui.settings.PrayerSettingsEditor
import com.kaisarnajar.muhasabah.ui.theme.AppTheme
import com.kaisarnajar.muhasabah.ui.theme.Space
import com.kaisarnajar.muhasabah.ui.theme.isLargeText
import java.time.LocalTime

@Composable
fun TimetableScreen() {
    val container = LocalContainer.current
    val model = resourceViewModel("timetable") { it.account.timetable }
    val times = resourceViewModel("prayer-times") { it.home.prayerTimes }
    val state by model.state.collectAsStateWithLifecycle()
    val prayerTimes by times.state.collectAsStateWithLifecycle()
    val session by container.session.session.collectAsStateWithLifecycle()
    val now by rememberNow(container.clock)
    var editing by rememberSaveable { mutableStateOf(false) }
    var editingTimes by rememberSaveable { mutableStateOf(false) }
    val list = rememberLazyListState()
    OnVisible { model.refresh(); times.refresh() }

    val day = remember(prayerTimes.value, now.epochSecond / 60) {
        val days = prayerTimes.value?.days?.map { it.toDayTimes() }.orEmpty()
        days.find { it.date == now.atZone(it.zone).toLocalDate() }
    }
    val minute = now.atZone(day?.zone ?: APP_ZONE).toLocalTime().minuteOfDay
    Page(
        "Timetable", state, { model.refresh(); times.refresh() }, LocalNavigator.current.back, listState = list,
        actions = { if (state.value != null) IconButton({ editing = true }) { Icon(Icons.Rounded.Edit, "Edit timetable") } },
    ) { timetable ->
        item("prayers") {
            Column(Modifier.padding(top = 12.dp, bottom = Space.group), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                val settings = session?.user?.settings
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Prayer times", style = AppTheme.type.section)
                        QuietText(
                            if (settings?.latitude == null) "Set your location to see them."
                            else listOfNotNull(settings.locationName, CALCULATION_METHODS[settings.calculationMethod]).joinToString("\n"),
                        )
                    }
                    TextButton({ editingTimes = true }) { Text(if (settings?.latitude == null) "Set" else "Change") }
                }
                if (day != null) {
                    val rows = Prayer.entries.chunked(if (isLargeText()) 1 else 5)
                    rows.forEach { row ->
                        Row {
                            row.forEach { prayer ->
                                Column(Modifier.weight(1f).semantics(mergeDescendants = true) {}) {
                                    if (row.size > 1) SmallWindow(prayer, PrayerStatus.INDIVIDUAL, 44.dp, Modifier.padding(bottom = 6.dp))
                                    QuietText(prayer.habit)
                                    // Without AM or PM: each prayer has its own part of the day, and five fit side by side.
                                    Text(day.time(prayer.timing)?.let(::formatTime)?.dropLast(3) ?: "–", style = AppTheme.type.label)
                                }
                            }
                        }
                    }
                }
            }
        }
        val slots = planDay(timetable, day).sortedWith(compareBy({ dayOrder(it, timetable) }, { it.end }))
        val current = slots.indexOfFirst { minute >= it.start && minute < it.end }
        val marker = if (current >= 0) current else slots.indexOfFirst { it.start > minute }
        itemsIndexed(slots, { i, slot -> "$i-${slot.title}" }) { i, slot ->
            if (current < 0 && i == marker) NowMarker(minute)
            SlotLine(slot, i == current, minute, last = i == slots.lastIndex)
        }
    }
    state.value?.let { if (editing) TimetableEditor(it) { editing = false } }
    if (editingTimes) PrayerSettingsEditor { editingTimes = false }
}

/** The day begins when you wake up, or at Fajr, so what comes after midnight belongs at the end. */
private fun dayOrder(slot: Slot, timetable: Timetable): Int {
    val wake = LocalTime.parse(timetable.wakeUpTime.take(5)).minuteOfDay
    val late = slot.kind == SlotKind.ISHA_END || slot.kind == SlotKind.SLEEP || slot.kind == SlotKind.NIGHT
    return if (late && slot.start < wake) slot.start + 24 * 60 else slot.start
}

@Composable
private fun NowMarker(minute: Int) = Row(
    Modifier.fillMaxWidth().padding(bottom = 16.dp).semantics(mergeDescendants = true) {},
    Arrangement.spacedBy(12.dp), Alignment.CenterVertically,
) {
    Text("Now ${formatTime(minute)}", style = AppTheme.type.caption, color = AppTheme.colors.accent)
    Box(Modifier.weight(1f).height(2.dp).background(AppTheme.colors.accent))
}

@Composable
private fun SlotLine(slot: Slot, live: Boolean, minute: Int, last: Boolean) {
    val colors = AppTheme.colors
    val prayer = slot.kind == SlotKind.PRAYER
    Row(
        Modifier.fillMaxWidth().height(IntrinsicSize.Min).semantics(mergeDescendants = true) { if (live) stateDescription = "Now" },
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Column(Modifier.width(16.dp).fillMaxHeight(), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                Modifier.padding(top = 5.dp).size(if (prayer || live) 14.dp else 10.dp).clip(CircleShape)
                    .background(if (live || prayer) colors.accent else colors.background)
                    .border(2.dp, if (live || prayer) colors.accent else colors.quietText.copy(alpha = 0.5f), CircleShape),
            )
            if (!last) Box(Modifier.width(2.dp).weight(1f).background(colors.line))
        }
        Column(Modifier.weight(1f).padding(bottom = 22.dp)) {
            if (live) Text("Now, ${formatTime(minute)}", style = AppTheme.type.caption, color = colors.accent)
            Text(slot.title, style = if (live || prayer) AppTheme.type.heading else AppTheme.type.body)
            QuietText(slot.time)
            if (slot.detail.isNotBlank()) Text(slot.detail, Modifier.padding(top = 2.dp))
        }
    }
}

@Composable
private fun TimetableEditor(before: Timetable, onClose: () -> Unit) {
    val account = LocalContainer.current.account
    val saver = rememberSaver()
    fun time(text: String): LocalTime = LocalTime.parse(text.take(5))
    var wake by rememberSaveable { mutableStateOf(time(before.wakeUpTime)) }
    var leave by rememberSaveable { mutableStateOf(time(before.officeDeparture)) }
    var back by rememberSaveable { mutableStateOf(time(before.officeReturn)) }
    var sleep by rememberSaveable { mutableStateOf(time(before.sleepTime)) }
    var gym by rememberSaveable { mutableStateOf(before.gymPreference) }
    var tillSunrise by rememberSaveable { mutableStateOf(before.tillSunrise) }
    var morning by rememberSaveable { mutableStateOf(before.sunriseTillOffice) }
    var evening by rememberSaveable { mutableStateOf(before.maghribToIsha) }
    var night by rememberSaveable { mutableStateOf(before.ishaTillSleep) }
    val now = Timetable("$wake", tillSunrise, morning, "$leave", "$back", gym, evening, night, "$sleep")
    Editor("Edit timetable", saver, now != before, {
        saver.save(onClose) {
            account.saveTimetable(
                body(
                    "wakeUpTime" to wake, "tillSunrise" to tillSunrise, "sunriseTillOffice" to morning, "officeDeparture" to leave,
                    "officeReturn" to back, "gymPreference" to gym, "maghribToIsha" to evening, "ishaTillSleep" to night, "sleepTime" to sleep,
                ),
            )
        }
    }, onClose) {
        TimeField(wake, { wake = it }, "Wake Up Time", error = saver.problem("wakeUpTime"))
        TimeField(leave, { leave = it }, "Leave for Office", error = saver.problem("officeDeparture"))
        TimeField(back, { back = it }, "Return from Office", error = saver.problem("officeReturn"))
        TimeField(sleep, { sleep = it }, "Sleep Time", error = saver.problem("sleepTime"))
        ChoiceField(gym, GYM_TIMES.keys.toList(), { gym = it }, "Gym Preference") { GYM_TIMES[it] ?: it }
        Field(tillSunrise, { tillSunrise = it }, "Till sunrise", hint = "Quran recitation, morning adhkar", error = saver.problem("tillSunrise"), minLines = 2, keyboard = Sentences)
        Field(morning, { morning = it }, "From sunrise till leaving", hint = "Reading, breakfast, getting ready", error = saver.problem("sunriseTillOffice"), minLines = 2, keyboard = Sentences)
        Field(evening, { evening = it }, "From Maghrib to Isha", hint = "Quran recitation, family time", error = saver.problem("maghribToIsha"), minLines = 2, keyboard = Sentences)
        Field(night, { night = it }, "From Isha till sleep", hint = "Dinner, reading, family time", error = saver.problem("ishaTillSleep"), minLines = 2, keyboard = Sentences)
    }
}
