package com.kaisarnajar.muhasabah.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Done
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.kaisarnajar.muhasabah.data.SpiritualDay
import com.kaisarnajar.muhasabah.domain.DayTimes
import com.kaisarnajar.muhasabah.domain.Prayer
import com.kaisarnajar.muhasabah.domain.PrayerStatus
import com.kaisarnajar.muhasabah.domain.formatTime
import com.kaisarnajar.muhasabah.domain.prayerStatus
import com.kaisarnajar.muhasabah.ui.theme.AppTheme
import com.kaisarnajar.muhasabah.ui.theme.Radius
import com.kaisarnajar.muhasabah.ui.theme.halfDone

private val GAP = 5.dp

val PrayerStatus.label: String
    get() = when (this) {
        PrayerStatus.NONE -> "Not yet"
        PrayerStatus.INDIVIDUAL -> "Prayed alone"
        PrayerStatus.JAMAAT -> "With jama'at"
    }

/** The five prayers of a day. A tap on one shows its three answers below. [first] is the one that begins chosen, if any. */
@Composable
fun PrayerTiles(
    day: SpiritualDay,
    times: DayTimes?,
    first: Prayer?,
    onSelect: (habitId: Int, PrayerStatus) -> Unit,
    modifier: Modifier = Modifier,
) {
    val prayers = Prayer.entries.mapNotNull { p -> day.habits.find { it.name == p.habit }?.let { p to it } }
    var chosen by rememberSaveable(day.date.toString()) { mutableStateOf(first) }
    val scroll = rememberScrollState()
    val measurer = rememberTextMeasurer()
    val style = AppTheme.type.tile
    val name = Prayer.entries.maxOf { measurer.measure(it.habit, style).size.width }
    Column(modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        BoxWithConstraints {
            // On a narrow screen or at a large text size the names need more room than there is, so the row scrolls.
            val room = with(LocalDensity.current) { (GAP + 2.dp).roundToPx() }
            val scrolls = (name + room) * prayers.size > constraints.maxWidth
            val column = name + room * 2
            LaunchedEffect(chosen, scrolls, scroll.maxValue) {
                if (scrolls) chosen?.let { scroll.animateScrollTo((it.ordinal - 1) * column) }
            }
            Row(
                (if (scrolls) Modifier.horizontalScroll(scroll) else Modifier.fillMaxWidth()).selectableGroup(),
                horizontalArrangement = Arrangement.spacedBy(GAP),
            ) {
                prayers.forEach { (prayer, habit) ->
                    Tile(
                        prayer, habit.prayerStatus, times?.time(prayer.timing)?.let(::formatTime), prayer == chosen,
                        if (scrolls) Modifier.width(with(LocalDensity.current) { column.toDp() }) else Modifier.weight(1f),
                    ) { chosen = prayer }
                }
            }
        }
        val habit = prayers.find { it.first == chosen }?.second
        if (habit != null) Answers(habit.name, habit.prayerStatus) { onSelect(habit.id, it) }
        else Text(
            "Tap a prayer to log it", Modifier.heightIn(min = 56.dp).padding(16.dp),
            style = AppTheme.type.label, color = AppTheme.colors.quietText, textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun Tile(prayer: Prayer, status: PrayerStatus, time: String?, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val colors = AppTheme.colors
    val fillOf = when (status) {
        PrayerStatus.NONE -> colors.surface
        PrayerStatus.INDIVIDUAL -> colors.soft
        PrayerStatus.JAMAAT -> colors.done
    }
    val fill by animateColorAsState(fillOf, if (AppTheme.reducedMotion) snap() else tween(300), label = "tile")
    val content = when (status) {
        PrayerStatus.NONE -> colors.text
        PrayerStatus.INDIVIDUAL -> colors.onSoft
        PrayerStatus.JAMAAT -> colors.onDone
    }
    Column(
        modifier.clip(Radius.control).background(fill)
            .border(if (selected) 2.dp else 1.dp, if (selected) colors.gold else if (status == PrayerStatus.NONE) colors.line else Color.Transparent, Radius.control)
            .selectable(selected, role = Role.Tab, onClick = onClick)
            .semantics(mergeDescendants = true) {
                contentDescription = listOfNotNull(prayer.habit, time, status.label).joinToString(", ")
            }
            .padding(horizontal = 2.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(
            Modifier.clearAndSetSemantics {}, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(prayer.habit, style = AppTheme.type.tile, color = content, maxLines = 1, softWrap = false)
            // Without AM or PM: each prayer has its own part of the day.
            if (time != null) Text(time.substringBefore(' '), style = AppTheme.type.label, color = content)
            Box(Modifier.size(20.dp)) {
                // One tick alone, two with others, so the colour isn't the only sign.
                if (status != PrayerStatus.NONE) {
                    Icon(if (status == PrayerStatus.JAMAAT) Icons.Rounded.DoneAll else Icons.Rounded.Done, null, tint = if (status == PrayerStatus.JAMAAT) colors.goldLight else content)
                }
            }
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
                    .background(if (selected) colors.deep else Color.Transparent)
                    .semantics { contentDescription = "$prayer: ${option.label}" }
                    .selectable(selected, role = Role.RadioButton) {
                        if (!selected) {
                            haptics.performHapticFeedback(HapticFeedbackType.Confirm)
                            onSelect(option)
                        }
                    }
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                contentAlignment = Alignment.Center,
            ) { Text(option.label, style = AppTheme.type.label, color = if (selected) colors.onDeep else colors.text) }
        }
    }
}

/** The five prayers of a day as dots, for a line of a list. */
@Composable
fun DayDots(statuses: List<PrayerStatus>, modifier: Modifier = Modifier) {
    val ring = AppTheme.colors.quietText.copy(alpha = 0.6f)
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        statuses.forEach { status ->
            val dot = Modifier.size(12.dp)
            when (status) {
                PrayerStatus.NONE -> Box(dot.border(1.5.dp, ring, CircleShape))
                PrayerStatus.INDIVIDUAL -> Box(dot.background(AppTheme.colors.halfDone, CircleShape))
                PrayerStatus.JAMAAT -> Box(dot.background(AppTheme.colors.accent, CircleShape))
            }
        }
    }
}
