package com.kaisarnajar.muhasabah.ui.tasks

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import com.kaisarnajar.muhasabah.data.ApiResult
import com.kaisarnajar.muhasabah.data.repo.body
import com.kaisarnajar.muhasabah.ui.LocalContainer
import com.kaisarnajar.muhasabah.ui.components.Field
import com.kaisarnajar.muhasabah.ui.forms.ChoiceField
import com.kaisarnajar.muhasabah.ui.forms.DateField
import com.kaisarnajar.muhasabah.ui.forms.Editor
import com.kaisarnajar.muhasabah.ui.forms.Sentences
import com.kaisarnajar.muhasabah.ui.forms.rememberSaver
import kotlinx.serialization.json.JsonObject
import java.time.LocalDate

private enum class TaskDay(val label: String, val category: String) {
    TODAY("Today", "TODAY"),
    TOMORROW("Tomorrow", "TOMORROW"),
    DATE("On a date", "UPCOMING"),
    LATER("Later", "LATER"),
    SOMEDAY("Someday", "SOMEDAY"),
    UNDATED("No date", "UNDATED"),
}

@Composable
fun TaskEditor(onClose: () -> Unit) {
    val lists = LocalContainer.current.lists
    val saver = rememberSaver()
    var title by rememberSaveable { mutableStateOf("") }
    var day by rememberSaveable { mutableStateOf(TaskDay.TODAY) }
    var date by rememberSaveable { mutableStateOf<LocalDate?>(null) }
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }
    Editor("New task", saver, title.isNotBlank(), {
        when {
            title.isBlank() -> saver.reject("title" to "Write what you want to do.")
            day == TaskDay.DATE && date == null -> saver.reject("targetDate" to "Choose a day.")
            else -> saver.save(onClose) {
                lists.tasks.create(body("title" to title, "category" to day.category, "targetDate" to date.takeIf { day == TaskDay.DATE }))
            }
        }
    }, onClose) {
        Field(title, { title = it }, "Task", Modifier.focusRequester(focus), saver.problem("title"), keyboard = Sentences)
        ChoiceField(day, TaskDay.entries, { day = it }, "When") { it.label }
        if (day == TaskDay.DATE) DateField(date, { date = it }, "Day", error = saver.problem("targetDate"))
    }
}

/** A form with only a name. */
@Composable
fun TitleEditor(
    heading: String,
    label: String,
    onClose: () -> Unit,
    field: String = "title",
    initial: String = "",
    save: suspend (JsonObject) -> ApiResult<*>,
) {
    val saver = rememberSaver()
    var text by rememberSaveable { mutableStateOf(initial) }
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }
    Editor(heading, saver, text.trim() != initial, {
        if (text.isBlank()) saver.reject(field to "This is required.") else saver.save(onClose) { save(body(field to text)) }
    }, onClose) {
        Field(text, { text = it }, label, Modifier.focusRequester(focus), saver.problem(field), keyboard = Sentences)
    }
}
