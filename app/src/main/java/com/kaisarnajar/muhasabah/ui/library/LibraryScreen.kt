package com.kaisarnajar.muhasabah.ui.library

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.PushPin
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kaisarnajar.muhasabah.data.ApiResult
import com.kaisarnajar.muhasabah.data.Folder
import com.kaisarnajar.muhasabah.data.Record
import com.kaisarnajar.muhasabah.data.repo.Records
import com.kaisarnajar.muhasabah.ui.LocalContainer
import com.kaisarnajar.muhasabah.ui.Notices
import com.kaisarnajar.muhasabah.ui.OnVisible
import com.kaisarnajar.muhasabah.ui.components.Chips
import com.kaisarnajar.muhasabah.ui.components.GroupTitle
import com.kaisarnajar.muhasabah.ui.components.IconTile
import com.kaisarnajar.muhasabah.ui.components.ItemRow
import com.kaisarnajar.muhasabah.ui.components.MenuItem
import com.kaisarnajar.muhasabah.ui.components.Message
import com.kaisarnajar.muhasabah.ui.components.MoreMenu
import com.kaisarnajar.muhasabah.ui.components.Page
import com.kaisarnajar.muhasabah.ui.components.QuietText
import com.kaisarnajar.muhasabah.ui.components.SearchField
import com.kaisarnajar.muhasabah.ui.components.Sheet
import com.kaisarnajar.muhasabah.ui.forms.Confirm
import com.kaisarnajar.muhasabah.ui.nav.LocalNavigator
import com.kaisarnajar.muhasabah.ui.recordsViewModel
import com.kaisarnajar.muhasabah.ui.tasks.TitleEditor
import com.kaisarnajar.muhasabah.ui.theme.AppTheme
import com.kaisarnajar.muhasabah.ui.theme.Space
import java.time.Instant

/** How one kind of record shows in the library. */
data class Item(
    val id: Int,
    val folderId: Int?,
    val title: String,
    val subtitle: String?,
    val text: String?,
    val link: String? = null,
    val pinned: Boolean = false,
    val createdAt: Instant,
)

private enum class Order(val label: String) { NEWEST("Newest"), OLDEST("Oldest"), TITLE("Title") }

/** Notes, books and documents: folders, then what is in none of them. A search looks everywhere. */
@Composable
fun <T : Record> Library(
    title: String,
    one: String,
    icon: ImageVector,
    records: Records<T>,
    folders: Records<Folder>,
    describe: (T) -> Item,
    onPin: (suspend (Int, Boolean) -> ApiResult<*>)? = null,
    editor: @Composable (existing: T?, folder: Int?, onClose: () -> Unit) -> Unit,
) {
    val lists = LocalContainer.current.lists
    val navigator = LocalNavigator.current
    val links = LocalUriHandler.current
    val model = recordsViewModel(records)
    val folderModel = recordsViewModel(folders)
    val state by model.state.collectAsStateWithLifecycle()
    val folderState by folderModel.state.collectAsStateWithLifecycle()
    var open by rememberSaveable { mutableStateOf<Int?>(null) }
    var search by rememberSaveable { mutableStateOf("") }
    var order by rememberSaveable { mutableStateOf(Order.NEWEST) }
    var reading by rememberSaveable { mutableIntStateOf(0) }
    var adding by rememberSaveable { mutableStateOf(false) }
    var addingFolder by rememberSaveable { mutableStateOf(false) }
    var editing by remember { mutableStateOf<T?>(null) }
    var deleting by remember { mutableStateOf<Item?>(null) }
    var renaming by remember { mutableStateOf<Folder?>(null) }
    var deletingFolder by remember { mutableStateOf<Folder?>(null) }
    val folder = folderState.value?.find { it.id == open }
    val many = title.lowercase()
    fun openLink(link: String) {
        val address = if (Regex("^[a-zA-Z][a-zA-Z0-9+.-]*:").containsMatchIn(link)) link else "https://$link"
        val opened = address.startsWith("http", true) && runCatching { links.openUri(address) }.isSuccess
        if (!opened) model.say("This link can't be opened.")
    }

    Notices(model)
    Notices(folderModel)
    OnVisible { model.refresh(); folderModel.refresh() }
    BackHandler(folder != null) { open = null }
    Page(
        folder?.name ?: title, state, { model.refresh(); folderModel.refresh() },
        onBack = { if (folder != null) open = null else navigator.back() },
        kicker = if (folder != null) title else "Library",
        actions = {
            if (folder == null) IconButton({ addingFolder = true }) { Icon(Icons.Rounded.CreateNewFolder, "New folder") }
            else MoreMenu(folder.name, MenuItem("Rename") { renaming = folder }, MenuItem("Delete folder", true) { deletingFolder = folder })
        },
        add = "Add $one" to { adding = true },
        top = {
            SearchField(search, { search = it }, "Search $many", Modifier.padding(horizontal = Space.margin))
            Chips(Order.entries, order, { order = it }, Modifier.padding(top = 8.dp)) { it.label }
        },
    ) { all ->
        val words = search.trim()
        val described = all.map(describe)
        val shown = described.filter {
            (if (folder != null) it.folderId == folder.id else words.isNotEmpty() || it.folderId == null) &&
                (words.isEmpty() || listOfNotNull(it.title, it.subtitle, it.text).any { text -> text.contains(words, true) })
        }.sortedWith(
            compareByDescending<Item> { it.pinned }.then(
                when (order) {
                    Order.NEWEST -> compareByDescending { it.createdAt }
                    Order.OLDEST -> compareBy { it.createdAt }
                    Order.TITLE -> compareBy { it.title.lowercase() }
                },
            ),
        )
        val shelves = folderState.value.orEmpty().takeIf { folder == null && words.isEmpty() }.orEmpty()
        if (shelves.isNotEmpty()) {
            item("folders") { GroupTitle("Folders") }
            items(shelves, { "folder-${it.id}" }) { shelf ->
                val count = described.count { it.folderId == shelf.id }
                ItemRow(
                    shelf.name, Modifier.animateItem(), if (count == 1) "1 $one" else "$count $many", { open = shelf.id },
                    leading = { IconTile(Icons.Rounded.Folder) },
                ) { MoreMenu(shelf.name, MenuItem("Rename") { renaming = shelf }, MenuItem("Delete folder", true) { deletingFolder = shelf }) }
            }
            if (shown.isNotEmpty()) item("unfiled") { GroupTitle("Not in a folder") }
        }
        if (shown.isEmpty() && shelves.isEmpty()) {
            item("empty") {
                when {
                    words.isNotEmpty() -> Message(icon, "Nothing found", "Try other words.")
                    folder != null -> Message(icon, "This folder is empty", "Add a $one, or move one here by editing it.", action = "Add $one") { adding = true }
                    else -> Message(icon, "No $many yet", "What you keep here is on all your devices.", action = "Add $one") { adding = true }
                }
            }
        }
        items(shown, { it.id }) { item ->
            Column(Modifier.animateItem()) {
                ItemRow(
                    item.title, details = listOfNotNull(item.subtitle, item.text?.lineSequence()?.firstOrNull { it.isNotBlank() }?.take(90)).joinToString("\n"),
                    onClick = { reading = item.id },
                ) {
                    if (item.pinned) Icon(Icons.Rounded.PushPin, "Pinned", Modifier.size(18.dp), tint = AppTheme.colors.accent)
                    item.link?.let { link -> IconButton({ openLink(link) }) { Icon(Icons.AutoMirrored.Rounded.OpenInNew, "Open ${item.title}") } }
                    MoreMenu(
                        item.title,
                        onPin?.let { pin -> MenuItem(if (item.pinned) "Unpin" else "Pin to top") { model.change { pin(item.id, !item.pinned) } } },
                        MenuItem("Edit") { editing = all.find { it.id == item.id } },
                        MenuItem("Delete", true) { deleting = item },
                    )
                }
            }
        }
    }
    state.value?.find { it.id == reading }?.let { record ->
        val item = describe(record)
        Sheet(item.title, { reading = 0 }) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    item.subtitle?.let { QuietText(it) }
                    item.text?.takeIf { it.isNotBlank() }?.let { SelectionContainer { Text(it) } }
                    Row {
                        item.link?.let { TextButton({ openLink(it) }) { Text("Open link") } }
                        TextButton({ reading = 0; editing = record }) { Text("Edit") }
                    }
                }
            }
        }
    }
    if (adding) editor(null, open) { adding = false }
    editing?.let { editor(it, null) { editing = null } }
    deleting?.let { item ->
        Confirm("Delete “${item.title}”?", "This $one will be deleted. This can't be undone.", "Delete", { deleting = null }) { model.change { records.delete(item.id) } }
    }
    if (addingFolder) TitleEditor("New folder", "Name", { addingFolder = false }, "name") { folders.create(it) }
    renaming?.let { shelf -> TitleEditor("Rename folder", "Name", { renaming = null }, "name", shelf.name) { folders.replace(shelf.id, it) } }
    deletingFolder?.let { shelf ->
        Confirm("Delete the folder “${shelf.name}”?", "Its $many are kept, outside of any folder.", "Delete", { deletingFolder = null }) {
            open = null
            folderModel.change { lists.deleteFolder(folders, records, shelf.id) }
        }
    }
}
