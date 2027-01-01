package com.kaisarnajar.muhasabah.ui.deen

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kaisarnajar.muhasabah.data.SpiritualHabit
import com.kaisarnajar.muhasabah.ui.LocalContainer
import com.kaisarnajar.muhasabah.ui.Notices
import com.kaisarnajar.muhasabah.ui.OnVisible
import com.kaisarnajar.muhasabah.ui.components.GroupTitle
import com.kaisarnajar.muhasabah.ui.components.ItemRow
import com.kaisarnajar.muhasabah.ui.components.MenuItem
import com.kaisarnajar.muhasabah.ui.components.MoreMenu
import com.kaisarnajar.muhasabah.ui.components.Page
import com.kaisarnajar.muhasabah.ui.components.QuietText
import com.kaisarnajar.muhasabah.ui.forms.Confirm
import com.kaisarnajar.muhasabah.ui.nav.LocalNavigator
import com.kaisarnajar.muhasabah.ui.recordsViewModel
import com.kaisarnajar.muhasabah.ui.tasks.TitleEditor

/** The habits of every day. The built-in ones stay; your own can be added and deleted. */
@Composable
fun HabitsScreen() {
    val lists = LocalContainer.current.lists
    val model = recordsViewModel(lists.habits)
    val state by model.state.collectAsStateWithLifecycle()
    var adding by rememberSaveable { mutableStateOf(false) }
    var deleting by remember { mutableStateOf<SpiritualHabit?>(null) }
    Notices(model)
    OnVisible { model.refresh() }
    Page("Daily habits", state, model::refresh, LocalNavigator.current.back, kicker = "Deen", add = "Add habit" to { adding = true }) { habits ->
        val (fixed, own) = habits.partition { it.isDefault }
        item { GroupTitle("Yours") }
        if (own.isEmpty()) item { QuietText("Add a habit and it appears in every day's check-in.", Modifier.padding(vertical = 8.dp)) }
        items(own, { it.id }) { habit ->
            ItemRow(habit.name, Modifier.animateItem()) { MoreMenu(habit.name, MenuItem("Delete", true) { deleting = habit }) }
        }
        item { GroupTitle("Built in") }
        items(fixed, { it.id }) { ItemRow(it.name, details = "Optional".takeIf { _ -> it.isOptional }) }
    }
    if (adding) TitleEditor("New habit", "Habit", { adding = false }, field = "name") { lists.habits.create(it) }
    deleting?.let { habit ->
        Confirm(
            "Delete “${habit.name}”?", "Everything recorded for this habit on past days is deleted too. This can't be undone.",
            "Delete", { deleting = null },
        ) { model.change { lists.habits.delete(habit.id) } }
    }
}
