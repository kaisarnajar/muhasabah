package com.kaisarnajar.muhasabah.ui.forms

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.kaisarnajar.muhasabah.domain.formatTime
import com.kaisarnajar.muhasabah.ui.components.Field
import com.kaisarnajar.muhasabah.ui.components.toPickedDate
import com.kaisarnajar.muhasabah.ui.components.toPicker
import com.kaisarnajar.muhasabah.ui.components.untilEdited
import com.kaisarnajar.muhasabah.ui.theme.AppTheme
import com.kaisarnajar.muhasabah.ui.theme.Radius
import java.math.BigDecimal
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

private val fullDate = DateTimeFormatter.ofPattern("EEE, d MMM yyyy", Locale.ENGLISH)

val Sentences = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences)
val Numbers = KeyboardOptions(keyboardType = KeyboardType.Number)
val Decimals = KeyboardOptions(keyboardType = KeyboardType.Decimal)

/** What the server takes: up to 8 digits and at most 2 decimals, above 0. Null when it isn't that. */
fun parseAmount(text: String): BigDecimal? =
    text.trim().replace(",", "").takeIf { Regex("""\d{1,8}(\.\d{1,2})?""").matches(it) }?.toBigDecimal()?.takeIf { it.signum() > 0 }

/** A field that opens something when tapped. It looks like the others, and TalkBack says it is a button. */
@Composable
private fun OpeningField(value: String, label: String, icon: ImageVector, modifier: Modifier, error: String?, onOpen: () -> Unit) {
    val problem = untilEdited(value, error)
    val touches = remember { MutableInteractionSource() }
    val open by rememberUpdatedState(onOpen)
    LaunchedEffect(touches) { touches.interactions.collect { if (it is PressInteraction.Release) open() } }
    val colors = AppTheme.colors
    OutlinedTextField(
        value, {},
        modifier.fillMaxWidth().semantics {
            role = Role.Button
            onClick("Change") { open(); true }
        },
        readOnly = true,
        label = { Text(label) },
        isError = problem != null,
        supportingText = problem?.let { { Text(it) } },
        trailingIcon = { Icon(icon, null) },
        shape = Radius.control,
        interactionSource = touches,
        singleLine = true,
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = colors.surface,
            unfocusedContainerColor = colors.surface,
            errorContainerColor = colors.surface,
            unfocusedBorderColor = colors.quietText.copy(alpha = 0.55f),
            focusedBorderColor = colors.gold,
        ),
    )
}

@Composable
fun <T> ChoiceField(
    value: T,
    options: List<T>,
    onChange: (T) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    error: String? = null,
    text: (T) -> String = { it.toString() },
) {
    var open by remember { mutableStateOf(false) }
    Box(modifier) {
        OpeningField(text(value), label, Icons.Rounded.KeyboardArrowDown, Modifier, error) { open = true }
        DropdownMenu(open, { open = false }, Modifier.heightIn(max = 420.dp), shape = Radius.control, containerColor = AppTheme.colors.surface) {
            options.forEach { option ->
                DropdownMenuItem(
                    { Text(text(option), color = if (option == value) AppTheme.colors.goldText else AppTheme.colors.text) },
                    { open = false; onChange(option) },
                )
            }
        }
    }
}

@Composable
fun DateField(
    value: LocalDate?,
    onChange: (LocalDate) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    error: String? = null,
    latest: LocalDate? = null,
) {
    var open by remember { mutableStateOf(false) }
    OpeningField(value?.format(fullDate) ?: "Not set", label, Icons.Rounded.CalendarToday, modifier, error) { open = true }
    if (open) PickDate(value ?: latest, latest, { open = false }) { open = false; onChange(it) }
}

@Composable
fun PickDate(value: LocalDate?, latest: LocalDate?, onClose: () -> Unit, onPick: (LocalDate) -> Unit) {
    val state = rememberDatePickerState(
        value?.toPicker(),
        selectableDates = object : SelectableDates {
            override fun isSelectableDate(utcTimeMillis: Long) = latest == null || utcTimeMillis <= latest.toPicker()
            override fun isSelectableYear(year: Int) = latest == null || year <= latest.year
        },
    )
    DatePickerDialog(
        onClose,
        confirmButton = {
            TextButton({ state.selectedDateMillis?.let { onPick(it.toPickedDate()) } }, enabled = state.selectedDateMillis != null) { Text("OK") }
        },
        dismissButton = { TextButton(onClose) { Text("Cancel") } },
    ) { DatePicker(state) }
}

@Composable
fun TimeField(value: LocalTime, onChange: (LocalTime) -> Unit, label: String, modifier: Modifier = Modifier, error: String? = null) {
    var open by remember { mutableStateOf(false) }
    OpeningField(formatTime(value), label, Icons.Rounded.Schedule, modifier, error) { open = true }
    if (open) {
        val state = rememberTimePickerState(value.hour, value.minute, is24Hour = false)
        AlertDialog(
            { open = false },
            title = { Text(label, style = AppTheme.type.heading) },
            text = { TimePicker(state) },
            confirmButton = { TextButton({ open = false; onChange(LocalTime.of(state.hour, state.minute)) }) { Text("OK") } },
            dismissButton = { TextButton({ open = false }) { Text("Cancel") } },
            containerColor = AppTheme.colors.surface,
        )
    }
}

@Composable
fun AmountField(value: String, onChange: (String) -> Unit, error: String?, modifier: Modifier = Modifier, label: String = "Amount") =
    Field(value, onChange, label, modifier, error = error, keyboard = Decimals)
