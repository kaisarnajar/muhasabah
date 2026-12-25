package com.kaisarnajar.muhasabah.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.kaisarnajar.muhasabah.data.SpiritualDay
import com.kaisarnajar.muhasabah.domain.DayTimes
import com.kaisarnajar.muhasabah.domain.Prayer
import com.kaisarnajar.muhasabah.domain.PrayerStatus
import com.kaisarnajar.muhasabah.domain.formatTime
import com.kaisarnajar.muhasabah.domain.prayerStatus
import com.kaisarnajar.muhasabah.ui.theme.AppTheme
import com.kaisarnajar.muhasabah.ui.theme.isLargeText

val PrayerStatus.label: String
    get() = when (this) {
        PrayerStatus.NONE -> "Not yet"
        PrayerStatus.INDIVIDUAL -> "Prayed alone"
        PrayerStatus.JAMAAT -> "With jama'at"
    }

private val LARGE_COLUMN = 124.dp

/**
 * The five prayers of a day as windows in the wall. A tap on one shows its three answers below. [first] is the window
 * that begins chosen, if any.
 */
@Composable
fun PrayerWindows(
    day: SpiritualDay,
    times: DayTimes?,
    first: Prayer?,
    onSelect: (habitId: Int, PrayerStatus) -> Unit,
    modifier: Modifier = Modifier,
) {
    val prayers = Prayer.entries.mapNotNull { p -> day.habits.find { it.name == p.habit }?.let { p to it } }
    var chosen by rememberSaveable(day.date.toString()) { mutableStateOf(first) }
    // At large text sizes the names need more room than the screen has, so the row scrolls.
    val large = isLargeText()
    val scroll = rememberScrollState()
    val column = with(LocalDensity.current) { LARGE_COLUMN.roundToPx() }
    LaunchedEffect(chosen, large, scroll.maxValue) {
        if (large) chosen?.let { scroll.animateScrollTo((it.ordinal - 1) * column) }
    }
    Column(modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Row((if (large) Modifier.horizontalScroll(scroll) else Modifier.fillMaxWidth()).selectableGroup()) {
            prayers.forEach { (prayer, habit) ->
                Window(
                    prayer, habit.prayerStatus, times?.time(prayer.timing)?.let(::formatTime), prayer == chosen,
                    if (large) Modifier.width(LARGE_COLUMN) else Modifier.weight(1f),
                ) { chosen = prayer }
            }
        }
        val habit = prayers.find { it.first == chosen }?.second
        if (habit != null) Answers(habit.name, habit.prayerStatus) { onSelect(habit.id, it) }
        else Text(
            "Tap a window to log that prayer", Modifier.heightIn(min = 56.dp).padding(16.dp),
            style = AppTheme.type.label, textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun Window(prayer: Prayer, status: PrayerStatus, time: String?, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val colors = AppTheme.colors
    Column(
        modifier
            .selectable(selected, role = Role.Tab, onClick = onClick)
            .semantics(mergeDescendants = true) {
                contentDescription = listOfNotNull(prayer.habit, time, status.label).joinToString(", ")
            }
            .padding(horizontal = 3.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        WindowArt(prayer, status, Modifier.fillMaxWidth().aspectRatio(100 / 276f))
        Column(Modifier.clearAndSetSemantics {}.padding(top = 10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(prayer.habit, style = AppTheme.type.window, maxLines = 1, softWrap = false)
            // Without AM or PM: each prayer has its own part of the day.
            if (time != null) Text(time.substringBefore(' '), style = AppTheme.type.caption)
            Box(Modifier.padding(top = 6.dp).size(24.dp, 3.dp).clip(CircleShape).background(if (selected) colors.text else colors.text.copy(alpha = 0f)))
        }
    }
}

/** The three answers for one prayer, so any of them is a single tap. */
@Composable
private fun Answers(prayer: String, status: PrayerStatus, onSelect: (PrayerStatus) -> Unit) {
    val colors = AppTheme.colors
    val haptics = LocalHapticFeedback.current
    FlowRow(
        Modifier.padding(top = 8.dp).selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
    ) {
        PrayerStatus.entries.forEach { option ->
            val selected = option == status
            Box(
                Modifier.heightIn(min = 48.dp).clip(CircleShape)
                    .background(if (selected) colors.text else colors.text.copy(alpha = 0f))
                    .semantics { contentDescription = "$prayer: ${option.label}" }
                    .selectable(selected, role = Role.RadioButton) {
                        if (!selected) {
                            haptics.performHapticFeedback(HapticFeedbackType.Confirm)
                            onSelect(option)
                        }
                    }
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                contentAlignment = Alignment.Center,
            ) { Text(option.label, style = AppTheme.type.label, color = if (selected) colors.background else colors.text) }
        }
    }
}
