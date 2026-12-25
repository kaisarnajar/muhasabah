package com.kaisarnajar.muhasabah.ui.home

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import com.kaisarnajar.muhasabah.domain.JournalCategory
import com.kaisarnajar.muhasabah.ui.components.AddButton
import com.kaisarnajar.muhasabah.ui.components.ItemRow
import com.kaisarnajar.muhasabah.ui.components.Sheet
import com.kaisarnajar.muhasabah.ui.fitness.WorkoutEditor
import com.kaisarnajar.muhasabah.ui.journal.EntryEditor
import com.kaisarnajar.muhasabah.ui.money.TransactionEditor
import com.kaisarnajar.muhasabah.ui.tasks.TaskEditor
import com.kaisarnajar.muhasabah.ui.theme.AppTheme

private enum class Quick(val label: String, val icon: ImageVector) {
    TASK("Task", Icons.Rounded.TaskAlt),
    TRANSACTION("Expense or income", Icons.Rounded.Payments),
    ENTRY("Journal entry", Icons.Rounded.EditNote),
    WORKOUT("Workout", Icons.Rounded.FitnessCenter),
}

/** The button for what is added most often, from the first screen. */
@Composable
fun QuickAdd(modifier: Modifier) {
    var choosing by rememberSaveable { mutableStateOf(false) }
    var adding by rememberSaveable { mutableStateOf<Quick?>(null) }
    AddButton("Add something", { choosing = true }, modifier)
    if (choosing) {
        Sheet("Add", { choosing = false }) {
            Quick.entries.forEach { quick ->
                item(quick.name) {
                    ItemRow(quick.label, onClick = { choosing = false; adding = quick }, leading = { Icon(quick.icon, null, tint = AppTheme.colors.goldText) })
                }
            }
        }
    }
    val close = { adding = null }
    when (adding) {
        Quick.TASK -> TaskEditor(close)
        Quick.TRANSACTION -> TransactionEditor(null, close)
        Quick.ENTRY -> EntryEditor(null, JournalCategory.OFFICE, close)
        Quick.WORKOUT -> WorkoutEditor(null, close)
        null -> Unit
    }
}
