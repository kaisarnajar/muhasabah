package com.kaisarnajar.muhasabah.ui.goals

import androidx.compose.material3.TextButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.kaisarnajar.muhasabah.data.Goal
import com.kaisarnajar.muhasabah.data.repo.PRIORITIES
import com.kaisarnajar.muhasabah.data.repo.body
import com.kaisarnajar.muhasabah.ui.LocalContainer
import com.kaisarnajar.muhasabah.ui.components.Field
import com.kaisarnajar.muhasabah.ui.forms.ChoiceField
import com.kaisarnajar.muhasabah.ui.forms.DateField
import com.kaisarnajar.muhasabah.ui.forms.Editor
import com.kaisarnajar.muhasabah.ui.forms.Numbers
import com.kaisarnajar.muhasabah.ui.forms.Sentences
import com.kaisarnajar.muhasabah.ui.forms.rememberSaver
import com.kaisarnajar.muhasabah.ui.sentenceCase
import java.time.LocalDate

@Composable
fun GoalEditor(existing: Goal?, onClose: () -> Unit) {
    val goals = LocalContainer.current.lists.goals
    val saver = rememberSaver()
    var title by rememberSaveable { mutableStateOf(existing?.title.orEmpty()) }
    var description by rememberSaveable { mutableStateOf(existing?.description.orEmpty()) }
    var category by rememberSaveable { mutableStateOf(existing?.category ?: "PERSONAL") }
    var priority by rememberSaveable { mutableStateOf(existing?.priority ?: "MEDIUM") }
    var date by rememberSaveable { mutableStateOf<LocalDate?>(existing?.targetDate) }
    var progress by rememberSaveable { mutableStateOf("${existing?.progress ?: 0}") }
    val changed = title != existing?.title.orEmpty() || description != existing?.description.orEmpty() || date != existing?.targetDate ||
        (existing != null && (category != existing.category || priority != existing.priority || progress != "${existing.progress}"))
    Editor(if (existing == null) "New goal" else "Edit goal", saver, changed, {
        val percent = progress.toIntOrNull()?.takeIf { it in 0..100 }
        val problems = listOfNotNull(
            ("title" to "Say what you want to reach.").takeIf { title.isBlank() },
            ("progress" to "Use a whole number from 0 to 100.").takeIf { existing != null && percent == null },
        )
        if (problems.isNotEmpty()) saver.reject(*problems.toTypedArray())
        else saver.save(onClose) {
            val fields = arrayOf(
                "title" to title, "description" to description, "category" to category, "priority" to priority, "targetDate" to date,
            )
            if (existing == null) goals.create(body(*fields)) else goals.replace(existing.id, body(*fields, "progress" to percent))
        }
    }, onClose) {
        Field(title, { title = it }, "Goal", error = saver.problem("title"), keyboard = Sentences)
        Field(description, { description = it }, "Description (optional)", error = saver.problem("description"), minLines = 3, keyboard = Sentences)
        ChoiceField(category, GOAL_CATEGORIES, { category = it }, "Area", text = ::goalCategory)
        ChoiceField(priority, PRIORITIES.reversed(), { priority = it }, "Priority") { it.sentenceCase() }
        DateField(date, { date = it }, "Target date (optional)", error = saver.problem("targetDate"))
        if (date != null) TextButton({ date = null }) { Text("Remove date") }
        if (existing != null) Field(progress, { progress = it }, "Progress in percent", error = saver.problem("progress"), keyboard = Numbers)
    }
}
