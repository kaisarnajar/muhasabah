package com.kaisarnajar.muhasabah.ui.library

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.automirrored.rounded.StickyNote2
import androidx.compose.material.icons.rounded.Description
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kaisarnajar.muhasabah.data.Book
import com.kaisarnajar.muhasabah.data.Document
import com.kaisarnajar.muhasabah.data.Folder
import com.kaisarnajar.muhasabah.data.Note
import com.kaisarnajar.muhasabah.data.Record
import com.kaisarnajar.muhasabah.data.repo.Records
import com.kaisarnajar.muhasabah.data.repo.body
import com.kaisarnajar.muhasabah.domain.appDate
import com.kaisarnajar.muhasabah.ui.LocalContainer
import com.kaisarnajar.muhasabah.ui.components.Field
import com.kaisarnajar.muhasabah.ui.forms.ChoiceField
import com.kaisarnajar.muhasabah.ui.forms.Editor
import com.kaisarnajar.muhasabah.ui.forms.Sentences
import com.kaisarnajar.muhasabah.ui.forms.rememberSaver
import com.kaisarnajar.muhasabah.ui.recordsViewModel
import com.kaisarnajar.muhasabah.ui.short

@Composable
fun NotesScreen() {
    val lists = LocalContainer.current.lists
    Library(
        "Notes", "note", Icons.AutoMirrored.Rounded.StickyNote2, lists.notes, lists.noteFolders,
        { Item(it.id, it.folderId, it.title, "Changed ${it.updatedAt.appDate().short(lists.today())}", it.content, pinned = it.isPinned, createdAt = it.createdAt) },
        lists::pinNote,
    ) { note, folder, close -> NoteEditor(note, folder, close) }
}

@Composable
fun BooksScreen() {
    val lists = LocalContainer.current.lists
    Library(
        "Books", "book", Icons.AutoMirrored.Rounded.MenuBook, lists.books, lists.bookFolders,
        { Item(it.id, it.folderId, it.title, it.author, it.notes, it.driveLink, createdAt = it.createdAt) },
    ) { book, folder, close -> BookEditor(book, folder, close) }
}

@Composable
fun DocumentsScreen() {
    val lists = LocalContainer.current.lists
    Library(
        "Documents", "document", Icons.Rounded.Description, lists.documents, lists.documentFolders,
        { Item(it.id, it.folderId, it.title, it.date.short(lists.today()), it.notes, it.link, createdAt = it.createdAt) },
    ) { document, folder, close -> DocumentEditor(document, folder, close) }
}

@Composable
private fun FolderField(folders: Records<Folder>, value: Int?, onChange: (Int?) -> Unit) {
    val state by recordsViewModel(folders).state.collectAsStateWithLifecycle()
    val names = state.value.orEmpty().associate { it.id to it.name }
    if (names.isNotEmpty()) ChoiceField(value, listOf(null) + names.keys, onChange, "Folder") { names[it] ?: "None" }
}

private val Links = KeyboardOptions(keyboardType = KeyboardType.Uri)

@Composable
private fun NoteEditor(existing: Note?, start: Int?, onClose: () -> Unit) {
    val lists = LocalContainer.current.lists
    val saver = rememberSaver()
    var title by rememberSaveable { mutableStateOf(existing?.title.orEmpty()) }
    var content by rememberSaveable { mutableStateOf(existing?.content.orEmpty()) }
    val before = if (existing == null) start else existing.folderId
    var folder by rememberSaveable { mutableStateOf(before) }
    Editor(
        if (existing == null) "New note" else "Edit note", saver,
        title != existing?.title.orEmpty() || content != existing?.content.orEmpty() || folder != before,
        {
            val problems = listOfNotNull(
                ("title" to "Give it a title.").takeIf { title.isBlank() }, ("content" to "Write something first.").takeIf { content.isBlank() },
            )
            if (problems.isNotEmpty()) saver.reject(*problems.toTypedArray())
            else saver.save(onClose) { lists.notes.send(existing, "title" to title, "content" to content, "folderId" to folder) }
        }, onClose,
    ) {
        Field(title, { title = it }, "Title", error = saver.problem("title"), keyboard = Sentences)
        FolderField(lists.noteFolders, folder) { folder = it }
        Field(content, { content = it }, "Note", error = saver.problem("content"), minLines = 10, keyboard = Sentences)
    }
}

@Composable
private fun BookEditor(existing: Book?, start: Int?, onClose: () -> Unit) {
    val lists = LocalContainer.current.lists
    val saver = rememberSaver()
    var title by rememberSaveable { mutableStateOf(existing?.title.orEmpty()) }
    var author by rememberSaveable { mutableStateOf(existing?.author.orEmpty()) }
    var link by rememberSaveable { mutableStateOf(existing?.driveLink.orEmpty()) }
    var notes by rememberSaveable { mutableStateOf(existing?.notes.orEmpty()) }
    val before = if (existing == null) start else existing.folderId
    var folder by rememberSaveable { mutableStateOf(before) }
    val changed = listOf(title, author, link, notes) != listOf(existing?.title, existing?.author, existing?.driveLink, existing?.notes).map { it.orEmpty() } || folder != before
    Editor(if (existing == null) "New book" else "Edit book", saver, changed, {
        if (title.isBlank()) saver.reject("title" to "Give it a title.")
        else saver.save(onClose) {
            lists.books.send(existing, "title" to title, "author" to author, "driveLink" to link.trim(), "notes" to notes, "folderId" to folder)
        }
    }, onClose) {
        Field(title, { title = it }, "Title", error = saver.problem("title"), keyboard = Sentences)
        Field(author, { author = it }, "Author (optional)", error = saver.problem("author"), keyboard = Sentences)
        Field(link, { link = it }, "Link (optional)", hint = "https://drive.google.com/…", error = saver.problem("driveLink"), keyboard = Links)
        FolderField(lists.bookFolders, folder) { folder = it }
        Field(notes, { notes = it }, "Notes (optional)", error = saver.problem("notes"), minLines = 5, keyboard = Sentences)
    }
}

@Composable
private fun DocumentEditor(existing: Document?, start: Int?, onClose: () -> Unit) {
    val lists = LocalContainer.current.lists
    val saver = rememberSaver()
    var title by rememberSaveable { mutableStateOf(existing?.title.orEmpty()) }
    var link by rememberSaveable { mutableStateOf(existing?.link.orEmpty()) }
    var notes by rememberSaveable { mutableStateOf(existing?.notes.orEmpty()) }
    val before = if (existing == null) start else existing.folderId
    var folder by rememberSaveable { mutableStateOf(before) }
    val changed = listOf(title, link, notes) != listOf(existing?.title, existing?.link, existing?.notes).map { it.orEmpty() } || folder != before
    Editor(if (existing == null) "New document" else "Edit document", saver, changed, {
        val problems = listOfNotNull(
            ("title" to "Give it a title.").takeIf { title.isBlank() }, ("link" to "Add the document's link.").takeIf { link.isBlank() },
        )
        if (problems.isNotEmpty()) saver.reject(*problems.toTypedArray())
        else saver.save(onClose) { lists.documents.send(existing, "title" to title, "link" to link.trim(), "notes" to notes, "folderId" to folder) }
    }, onClose) {
        Field(title, { title = it }, "Title", error = saver.problem("title"), keyboard = Sentences)
        Field(link, { link = it }, "Link", hint = "https://…", error = saver.problem("link"), keyboard = Links)
        FolderField(lists.documentFolders, folder) { folder = it }
        Field(notes, { notes = it }, "Notes (optional)", error = saver.problem("notes"), minLines = 5, keyboard = Sentences)
    }
}

/** Creates the record, or replaces the [existing] one. */
private suspend fun <T : Record> Records<T>.send(existing: T?, vararg fields: Pair<String, Any?>) =
    if (existing == null) create(body(*fields)) else replace(existing.id, body(*fields))
