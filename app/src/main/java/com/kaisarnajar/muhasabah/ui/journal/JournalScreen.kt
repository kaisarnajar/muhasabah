package com.kaisarnajar.muhasabah.ui.journal

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kaisarnajar.muhasabah.data.JournalEntry
import com.kaisarnajar.muhasabah.domain.JournalCategory
import com.kaisarnajar.muhasabah.domain.details
import com.kaisarnajar.muhasabah.domain.heading
import com.kaisarnajar.muhasabah.domain.matches
import com.kaisarnajar.muhasabah.ui.LocalContainer
import com.kaisarnajar.muhasabah.ui.Notices
import com.kaisarnajar.muhasabah.ui.OnVisible
import com.kaisarnajar.muhasabah.ui.components.Chips
import com.kaisarnajar.muhasabah.ui.components.Filter
import com.kaisarnajar.muhasabah.ui.components.GroupTitle
import com.kaisarnajar.muhasabah.ui.components.Line
import com.kaisarnajar.muhasabah.ui.components.MenuItem
import com.kaisarnajar.muhasabah.ui.components.Message
import com.kaisarnajar.muhasabah.ui.components.MoreMenu
import com.kaisarnajar.muhasabah.ui.components.Page
import com.kaisarnajar.muhasabah.ui.components.PeriodChips
import com.kaisarnajar.muhasabah.ui.components.QuietText
import com.kaisarnajar.muhasabah.ui.components.SearchField
import com.kaisarnajar.muhasabah.ui.components.Sheet
import com.kaisarnajar.muhasabah.ui.forms.Confirm
import com.kaisarnajar.muhasabah.ui.money.heading
import com.kaisarnajar.muhasabah.ui.nav.LocalNavigator
import com.kaisarnajar.muhasabah.ui.recordsViewModel
import com.kaisarnajar.muhasabah.ui.theme.AppTheme
import com.kaisarnajar.muhasabah.ui.theme.Radius
import com.kaisarnajar.muhasabah.ui.theme.Space

@Composable
fun JournalScreen() {
    val lists = LocalContainer.current.lists
    val model = recordsViewModel(lists.journal)
    val state by model.state.collectAsStateWithLifecycle()
    val today = lists.today()
    var category by rememberSaveable { mutableStateOf<JournalCategory?>(null) }
    var filter by remember { mutableStateOf(Filter()) }
    var searching by rememberSaveable { mutableStateOf(false) }
    var search by rememberSaveable { mutableStateOf("") }
    var adding by rememberSaveable { mutableStateOf(false) }
    var reading by rememberSaveable { mutableIntStateOf(0) }
    var editing by remember { mutableStateOf<JournalEntry?>(null) }
    var deleting by remember { mutableStateOf<JournalEntry?>(null) }
    Notices(model)
    OnVisible { model.refresh() }
    fun menu(entry: JournalEntry) = arrayOf(
        MenuItem(if (entry.isPinned) "Unpin" else "Pin to top") { model.change { lists.pinEntry(entry.id, !entry.isPinned) } },
        MenuItem("Edit") { editing = entry },
        MenuItem("Delete", true) { deleting = entry },
    )

    Page(
        "Journal", state, model::refresh, LocalNavigator.current.back,
        actions = { IconButton({ searching = !searching; if (!searching) search = "" }) { Icon(Icons.Rounded.Search, "Search") } },
        add = "Write entry" to { adding = true },
        top = {
            Chips(listOf(null) + JournalCategory.entries, category, { category = it }) { it?.label ?: "All" }
            PeriodChips(filter, today, { filter = it }, years = state.value.orEmpty().map { it.date.year })
            if (searching) SearchField(search, { search = it }, "Search journal", Modifier.padding(horizontal = Space.margin, vertical = 8.dp))
        },
    ) { entries ->
        val range = filter.range(today)
        val shown = entries.filter { (category == null || it.category == category!!.name) && it.date in range && it.matches(search) }
        if (shown.isEmpty()) {
            item {
                if (entries.isEmpty()) Message(Icons.Rounded.EditNote, "Your journal is empty", "Write about your work, what you learned, or your day.", action = "Write entry") { adding = true }
                else Message(Icons.Rounded.EditNote, "Nothing found", "Try other words, another kind or another period.")
            }
        }
        val (pinned, rest) = shown.partition { it.isPinned }
        fun group(title: String, group: List<JournalEntry>, showDay: Boolean) {
            if (group.isEmpty()) return
            item("title-$title") { GroupTitle(title) }
            items(group, { it.id }) { entry ->
                Entry(entry, if (showDay) entry.date.heading(today) else null, Modifier.animateItem(), { reading = entry.id }, *menu(entry))
                Line()
            }
        }
        group("Pinned", pinned, true)
        rest.groupBy { it.date }.forEach { (day, group) -> group(day.heading(today), group, false) }
    }
    state.value?.find { it.id == reading }?.let { entry ->
        Sheet(entry.heading ?: label(entry), { reading = 0 }) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    QuietText((listOf(entry.date.heading(today), label(entry)) + entry.details).joinToString(", "))
                    SelectionContainer { Text(entry.content) }
                    Row { TextButton({ reading = 0; editing = entry }) { Text("Edit") } }
                }
            }
        }
    }
    if (adding) EntryEditor(null, category ?: JournalCategory.OFFICE) { adding = false }
    editing?.let { EntryEditor(it, JournalCategory.valueOf(it.category)) { editing = null } }
    deleting?.let { entry ->
        Confirm("Delete this entry?", "The entry from ${entry.date.heading(today)} will be deleted. This can't be undone.", "Delete", { deleting = null }) {
            model.change { lists.journal.delete(entry.id) }
        }
    }
}

private fun label(entry: JournalEntry) = JournalCategory.valueOf(entry.category).label

@Composable
private fun Entry(entry: JournalEntry, day: String?, modifier: Modifier, onClick: () -> Unit, vararg menu: MenuItem) {
    Row(
        modifier.fillMaxWidth().clip(Radius.control).clickable(role = Role.Button, onClickLabel = "Read", onClick = onClick).padding(vertical = 12.dp),
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            entry.heading?.let { Text(it, style = AppTheme.type.heading) }
            QuietText((listOfNotNull(day, label(entry)) + entry.details).joinToString(", "))
            Text(entry.content, maxLines = 4, overflow = TextOverflow.Ellipsis)
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            MoreMenu(entry.heading ?: entry.content.take(30), *menu)
            if (entry.isPinned) Icon(Icons.Rounded.PushPin, "Pinned", Modifier.size(18.dp), tint = AppTheme.colors.goldText)
        }
    }
}
