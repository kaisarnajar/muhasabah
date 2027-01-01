package com.kaisarnajar.muhasabah.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DateRangePicker
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDateRangePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.kaisarnajar.muhasabah.domain.DateRange
import com.kaisarnajar.muhasabah.domain.Period
import com.kaisarnajar.muhasabah.domain.range
import com.kaisarnajar.muhasabah.ui.short
import com.kaisarnajar.muhasabah.ui.theme.AppTheme
import com.kaisarnajar.muhasabah.ui.theme.Space
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

/** One choice out of a few, in a row that scrolls when it is too long. */
@Composable
fun <T> Chips(
    options: List<T>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    /** 0 where the page already has its margin. */
    inset: Dp = Space.margin,
    label: (T) -> String,
) {
    val colors = AppTheme.colors
    val deep = LocalOnDeep.current
    val scroll = rememberScrollState()
    // Where the chosen chip lies in the row. Only the row scrolls to it, never the page around it.
    var chosen by remember { mutableStateOf<IntRange?>(null) }
    val margins = with(LocalDensity.current) { (inset * 2).roundToPx() }
    LaunchedEffect(chosen, scroll.viewportSize) {
        val chip = chosen ?: return@LaunchedEffect
        if (chip.first < scroll.value) scroll.animateScrollTo(chip.first)
        else if (chip.last + margins > scroll.value + scroll.viewportSize) scroll.animateScrollTo(chip.last + margins - scroll.viewportSize)
    }
    Row(
        modifier.fillMaxWidth().horizontalScroll(scroll).padding(horizontal = inset).selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        options.forEach { option ->
            val on = option == selected
            Box(
                Modifier
                    .onPlaced { if (on) chosen = it.positionInParent().x.toInt().let { x -> x..x + it.size.width } }
                    .heightIn(min = 48.dp)
                    .padding(vertical = 5.dp)
                    .clip(CircleShape)
                    .background(
                        when {
                            on -> if (deep) colors.gold else colors.deep
                            deep -> Color.White.copy(alpha = 0.12f)
                            else -> colors.surface
                        },
                    )
                    .then(if (on || deep) Modifier else Modifier.border(1.dp, colors.outline, CircleShape))
                    .selectable(on, role = Role.Tab) { onSelect(option) }
                    .padding(horizontal = 16.dp, vertical = 9.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    label(option), style = AppTheme.type.label, maxLines = 1,
                    color = if (on) (if (deep) colors.onGold else colors.onDeep) else LocalContentColor.current,
                )
            }
        }
    }
}

/** What a list is narrowed to: one of the periods, or one earlier year. */
data class Filter(val period: Period = Period.ALL, val custom: DateRange = DateRange(), val year: Int? = null) {
    fun range(today: LocalDate): DateRange =
        if (year != null) DateRange(LocalDate.of(year, 1, 1), LocalDate.of(year, 12, 31)) else period.range(today, custom)

    fun label(today: LocalDate): String = when {
        year != null -> "$year"
        period == Period.CUSTOM -> listOfNotNull(custom.from?.short(today), custom.to?.short(today)).joinToString(" to ")
        else -> period.label
    }
}

private val listPeriods = Period.entries - Period.QUARTER

/** The periods as chips. [years] adds earlier years that have something in them. */
@Composable
fun PeriodChips(
    filter: Filter,
    today: LocalDate,
    onChange: (Filter) -> Unit,
    modifier: Modifier = Modifier,
    periods: List<Period> = listPeriods,
    years: Collection<Int> = emptyList(),
    inset: Dp = Space.margin,
) {
    var picking by remember { mutableStateOf(false) }
    val options = periods.map { Filter(it) } + years.filter { it != today.year }.distinct().sortedDescending().map { Filter(year = it) }
    Chips(
        options, options.find { it.period == filter.period && it.year == filter.year } ?: options.first(),
        { if (it.period == Period.CUSTOM) picking = true else onChange(it) }, modifier, inset,
    ) { if (it.period == Period.CUSTOM && filter.period == Period.CUSTOM) filter.label(today) else it.label(today) }
    if (picking) {
        RangeDialog(filter.custom, { picking = false }) {
            picking = false
            onChange(Filter(Period.CUSTOM, it))
        }
    }
}

fun Long.toPickedDate(): LocalDate = Instant.ofEpochMilli(this).atZone(ZoneOffset.UTC).toLocalDate()
fun LocalDate.toPicker(): Long = atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()

@Composable
private fun RangeDialog(initial: DateRange, onClose: () -> Unit, onPick: (DateRange) -> Unit) {
    val state = rememberDateRangePickerState(initial.from?.toPicker(), initial.to?.toPicker())
    val from = state.selectedStartDateMillis
    DatePickerDialog(
        onClose,
        confirmButton = {
            TextButton(
                { onPick(DateRange(from?.toPickedDate(), (state.selectedEndDateMillis ?: from)?.toPickedDate())) },
                enabled = from != null,
            ) { Text("Show") }
        },
        dismissButton = { TextButton(onClose) { Text("Cancel") } },
    ) {
        DateRangePicker(state, Modifier.weight(1f), title = { Text("Choose the days", Modifier.padding(start = 24.dp, top = 20.dp)) })
    }
}

@Composable
fun SearchField(value: String, onChange: (String) -> Unit, label: String, modifier: Modifier = Modifier) = Field(
    value, onChange, label, modifier, search = true,
    trailing = {
        if (value.isEmpty()) Icon(Icons.Rounded.Search, null)
        else IconButton({ onChange("") }) { Icon(Icons.Rounded.Close, "Clear search") }
    },
)

/** Two answers side by side. [second] tells which one is chosen. */
@Composable
fun TwoWay(first: String, other: String, second: Boolean, modifier: Modifier = Modifier, onChange: (Boolean) -> Unit) {
    val colors = AppTheme.colors
    val deep = LocalOnDeep.current
    Row(modifier.fillMaxWidth().clip(CircleShape).background(if (deep) Color.White.copy(alpha = 0.12f) else colors.sunken).padding(4.dp).selectableGroup()) {
        listOf(first to false, other to true).forEach { (label, value) ->
            val on = value == second
            Box(
                Modifier.weight(1f).heightIn(min = 48.dp).clip(CircleShape).background(if (!on) Color.Transparent else if (deep) colors.gold else colors.deep)
                    .selectable(on, role = Role.RadioButton) { onChange(value) }.padding(8.dp),
                contentAlignment = Alignment.Center,
            ) { Text(label, style = AppTheme.type.label, color = if (on) (if (deep) colors.onGold else colors.onDeep) else LocalContentColor.current) }
        }
    }
}
