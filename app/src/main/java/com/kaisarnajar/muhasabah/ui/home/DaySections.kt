package com.kaisarnajar.muhasabah.ui.home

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import com.kaisarnajar.muhasabah.domain.DayTimes
import com.kaisarnajar.muhasabah.domain.HijriDate
import com.kaisarnajar.muhasabah.domain.ISLAMIC_MONTHS
import com.kaisarnajar.muhasabah.domain.Slot
import com.kaisarnajar.muhasabah.domain.planDay
import com.kaisarnajar.muhasabah.ui.components.Panel
import com.kaisarnajar.muhasabah.ui.components.QuietText
import com.kaisarnajar.muhasabah.ui.components.SectionTitle
import com.kaisarnajar.muhasabah.ui.nav.EventsRoute
import com.kaisarnajar.muhasabah.ui.theme.AppTheme
import com.kaisarnajar.muhasabah.ui.theme.Radius
import com.kaisarnajar.muhasabah.ui.theme.isLargeText

/** The whole fixed day from top to bottom, with the present moment marked. */
@Composable
fun MyDay(day: DayTimes?, minute: Int) {
    val slots = planDay(day)
    val current = slots.indexOfLast { it.start <= minute }
    Panel {
        SectionTitle("My day", Modifier.padding(bottom = 14.dp), Icons.Rounded.Schedule)
        slots.forEachIndexed { i, slot -> SlotLine(slot, live = i == current, last = i == slots.lastIndex) }
    }
}

@Composable
private fun SlotLine(slot: Slot, live: Boolean, last: Boolean) {
    val colors = AppTheme.colors
    val marked = live || slot.isPrayer
    Row(
        Modifier.fillMaxWidth().height(IntrinsicSize.Min).semantics(mergeDescendants = true) { if (live) stateDescription = "Now" },
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Column(Modifier.width(16.dp).fillMaxHeight(), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                Modifier.padding(top = 5.dp).size(if (marked) 14.dp else 10.dp).clip(CircleShape)
                    .background(if (live) colors.gold else if (marked) colors.accent else colors.surface)
                    .border(2.dp, if (live) colors.gold else if (marked) colors.accent else colors.outline, CircleShape),
            )
            if (!last) Box(Modifier.width(2.dp).weight(1f).background(colors.line))
        }
        Column(Modifier.weight(1f).padding(bottom = if (last) 0.dp else 18.dp)) {
            Text(
                slot.title, style = if (slot.isPrayer) AppTheme.type.heading else AppTheme.type.body,
                color = if (live) colors.goldText else colors.text,
            )
            QuietText(if (live) "Now, ${slot.time}" else slot.time)
            if (slot.detail.isNotEmpty()) Text(slot.detail, Modifier.padding(top = 2.dp))
        }
    }
}

/** Today's Hijri date among the months of its year. */
@Composable
fun HijriMonths(today: HijriDate) {
    val colors = AppTheme.colors
    Panel {
        SectionTitle("$today", icon = Icons.Rounded.CalendarToday) { Way("Events", EventsRoute) }
        ISLAMIC_MONTHS.withIndex().chunked(if (isLargeText()) 1 else 2).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                row.forEach { (i, name) ->
                    val current = i + 1 == today.month
                    Row(
                        Modifier.weight(1f).clip(Radius.control).background(if (current) colors.deep else colors.surface).padding(horizontal = 10.dp, vertical = 8.dp).semantics(mergeDescendants = true) { if (current) stateDescription = "This month" },
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text("${i + 1}", Modifier.width(20.dp), style = AppTheme.type.label, color = if (current) colors.goldLight else colors.quietText)
                        Text(name, style = AppTheme.type.label, color = if (current) colors.onDeep else colors.text)
                    }
                }
            }
        }
    }
}
