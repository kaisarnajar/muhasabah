package com.kaisarnajar.muhasabah.ui.deen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kaisarnajar.muhasabah.data.Dua
import com.kaisarnajar.muhasabah.data.repo.body
import com.kaisarnajar.muhasabah.ui.LocalContainer
import com.kaisarnajar.muhasabah.ui.Notices
import com.kaisarnajar.muhasabah.ui.OnVisible
import com.kaisarnajar.muhasabah.ui.components.Chips
import com.kaisarnajar.muhasabah.ui.components.Field
import com.kaisarnajar.muhasabah.ui.components.Line
import com.kaisarnajar.muhasabah.ui.components.MenuItem
import com.kaisarnajar.muhasabah.ui.components.Message
import com.kaisarnajar.muhasabah.ui.components.MoreMenu
import com.kaisarnajar.muhasabah.ui.components.Page
import com.kaisarnajar.muhasabah.ui.components.QuietText
import com.kaisarnajar.muhasabah.ui.components.SearchField
import com.kaisarnajar.muhasabah.ui.forms.ChoiceField
import com.kaisarnajar.muhasabah.ui.forms.Confirm
import com.kaisarnajar.muhasabah.ui.forms.Editor
import com.kaisarnajar.muhasabah.ui.forms.Sentences
import com.kaisarnajar.muhasabah.ui.forms.rememberSaver
import com.kaisarnajar.muhasabah.ui.nav.LocalNavigator
import com.kaisarnajar.muhasabah.ui.recordsViewModel
import com.kaisarnajar.muhasabah.ui.sentenceCase
import com.kaisarnajar.muhasabah.ui.theme.AppTheme
import com.kaisarnajar.muhasabah.ui.theme.Space

private val CATEGORIES = listOf("PERSONAL", "FAMILY", "CAREER", "GENERAL")
private val ARABIC = Regex("[\\u0600-\\u06FF\\u0750-\\u077F\\u08A0-\\u08FF\\uFB50-\\uFDFF\\uFE70-\\uFEFF]")

/** A dua as it was written: Arabic from the right, anything else as normal text. */
@Composable
fun DuaText(text: String) = if (ARABIC.containsMatchIn(text)) ArabicText(text) else Text(text)

@Composable
fun DuasScreen() {
    val lists = LocalContainer.current.lists
    val model = recordsViewModel(lists.duas)
    val state by model.state.collectAsStateWithLifecycle()
    var category by rememberSaveable { mutableStateOf<String?>(null) }
    var search by rememberSaveable { mutableStateOf("") }
    var adding by rememberSaveable { mutableStateOf(false) }
    var editing by remember { mutableStateOf<Dua?>(null) }
    var deleting by remember { mutableStateOf<Dua?>(null) }
    Notices(model)
    OnVisible { model.refresh() }
    Page(
        "Duas", state, model::refresh, LocalNavigator.current.back, add = "Add dua" to { adding = true },
        top = {
            SearchField(search, { search = it }, "Search duas", Modifier.padding(horizontal = Space.margin))
            Chips(listOf(null) + CATEGORIES, category, { category = it }, Modifier.padding(top = 8.dp)) { it?.sentenceCase() ?: "All" }
        },
    ) { duas ->
        val words = search.trim()
        val shown = duas.filter { dua ->
            (category == null || dua.category == category) &&
                (words.isEmpty() || listOfNotNull(dua.title, dua.content, dua.translation).any { it.contains(words, true) })
        }
        if (shown.isEmpty()) {
            item {
                if (duas.isEmpty()) Message(Icons.Rounded.AutoStories, "No duas yet", "Keep the duas you want to remember here.", action = "Add dua") { adding = true }
                else Message(Icons.Rounded.AutoStories, "Nothing found", "Try other words or another group.")
            }
        }
        itemsIndexed(shown, { _, dua -> dua.id }) { i, dua ->
            if (i > 0) Line()
            Column(Modifier.animateItem().padding(vertical = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(dua.title, Modifier.semantics { heading() }, style = AppTheme.type.heading)
                        QuietText(dua.category.sentenceCase())
                    }
                    MoreMenu(dua.title, MenuItem("Edit") { editing = dua }, MenuItem("Delete", true) { deleting = dua })
                }
                SelectionContainer {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        DuaText(dua.content)
                        dua.translation?.takeIf { it.isNotBlank() }?.let { Text(it, color = AppTheme.colors.quietText) }
                    }
                }
            }
        }
    }
    if (adding) DuaEditor(null) { adding = false }
    editing?.let { DuaEditor(it) { editing = null } }
    deleting?.let { dua ->
        Confirm("Delete this dua?", "“${dua.title}” will be deleted.", "Delete", { deleting = null }) { model.change { lists.duas.delete(dua.id) } }
    }
}

@Composable
private fun DuaEditor(existing: Dua?, onClose: () -> Unit) {
    val duas = LocalContainer.current.lists.duas
    val saver = rememberSaver()
    var title by rememberSaveable { mutableStateOf(existing?.title.orEmpty()) }
    var content by rememberSaveable { mutableStateOf(existing?.content.orEmpty()) }
    var translation by rememberSaveable { mutableStateOf(existing?.translation.orEmpty()) }
    var category by rememberSaveable { mutableStateOf(existing?.category ?: "PERSONAL") }
    val changed = title != existing?.title.orEmpty() || content != existing?.content.orEmpty() ||
        translation != existing?.translation.orEmpty() || (existing != null && category != existing.category)
    Editor(if (existing == null) "New dua" else "Edit dua", saver, changed, {
        val problems = listOfNotNull(
            ("title" to "Give it a title.").takeIf { title.isBlank() }, ("content" to "Write the dua.").takeIf { content.isBlank() },
        )
        if (problems.isNotEmpty()) saver.reject(*problems.toTypedArray())
        else saver.save(onClose) {
            val body = body("title" to title, "content" to content, "translation" to translation, "category" to category)
            if (existing == null) duas.create(body) else duas.replace(existing.id, body)
        }
    }, onClose) {
        Field(title, { title = it }, "Title", error = saver.problem("title"), keyboard = Sentences)
        ChoiceField(category, CATEGORIES, { category = it }, "Group") { it.sentenceCase() }
        Field(content, { content = it }, "Dua", error = saver.problem("content"), minLines = 4)
        Field(translation, { translation = it }, "Translation (optional)", error = saver.problem("translation"), minLines = 3, keyboard = Sentences)
    }
}
