package com.kaisarnajar.muhasabah.ui.journal

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.kaisarnajar.muhasabah.data.JournalEntry
import com.kaisarnajar.muhasabah.data.repo.body
import com.kaisarnajar.muhasabah.domain.CAREER_TOPICS
import com.kaisarnajar.muhasabah.domain.JournalCategory
import com.kaisarnajar.muhasabah.domain.MISC_ACTIVITIES
import com.kaisarnajar.muhasabah.domain.RELIGIOUS_TOPICS
import com.kaisarnajar.muhasabah.domain.WORK_TYPES
import com.kaisarnajar.muhasabah.ui.LocalContainer
import com.kaisarnajar.muhasabah.ui.components.Field
import com.kaisarnajar.muhasabah.ui.forms.ChoiceField
import com.kaisarnajar.muhasabah.ui.forms.DateField
import com.kaisarnajar.muhasabah.ui.forms.Editor
import com.kaisarnajar.muhasabah.ui.forms.Sentences
import com.kaisarnajar.muhasabah.ui.forms.rememberSaver

private const val NO_TOPIC = "No topic"
private const val OTHER_TOPIC = "Other…"

/** A journal entry. Each kind has its own details, as on the website; the kind can't change later. */
@Composable
fun EntryEditor(existing: JournalEntry?, start: JournalCategory, onClose: () -> Unit) {
    val lists = LocalContainer.current.lists
    val saver = rememberSaver()
    var category by rememberSaveable { mutableStateOf(start) }
    var content by rememberSaveable { mutableStateOf(existing?.content.orEmpty()) }
    var date by rememberSaveable { mutableStateOf(existing?.date ?: lists.today()) }
    var subject by rememberSaveable { mutableStateOf(existing?.subject.orEmpty()) }
    var ownTopic by rememberSaveable { mutableStateOf(existing?.subject?.let { it !in CAREER_TOPICS && it !in RELIGIOUS_TOPICS } ?: false) }
    var project by rememberSaveable { mutableStateOf(existing?.project.orEmpty()) }
    var ticket by rememberSaveable { mutableStateOf(existing?.ticketId.orEmpty()) }
    var workType by rememberSaveable { mutableStateOf(existing?.workType ?: WORK_TYPES.first()) }
    var duration by rememberSaveable { mutableStateOf(existing?.duration.orEmpty()) }
    var location by rememberSaveable { mutableStateOf(existing?.location.orEmpty()) }
    var activity by rememberSaveable { mutableStateOf(existing?.activity ?: MISC_ACTIVITIES.last()) }
    var tag by rememberSaveable { mutableStateOf(existing?.tag.orEmpty()) }

    val fields = listOf(
        "content" to content, "date" to date,
        "subject" to subject.takeIf { category == JournalCategory.LEARNING || category == JournalCategory.RELIGIOUS },
        "project" to project.takeIf { category == JournalCategory.OFFICE },
        "ticketId" to ticket.takeIf { category == JournalCategory.OFFICE },
        "workType" to workType.takeIf { category == JournalCategory.OFFICE },
        "duration" to duration.takeIf { category == JournalCategory.OFFICE },
        "location" to location.takeIf { category == JournalCategory.MISC },
        "activity" to activity.takeIf { category == JournalCategory.MISC },
        "tag" to tag.takeIf { category == JournalCategory.MISC || category == JournalCategory.RELIGIOUS },
    )
    val saved = existing?.run { listOf(content, date, subject, project, ticketId, workType, duration, location, activity, tag).map { it?.toString().orEmpty() } }
    val changed = if (saved == null) listOf(content, subject, project, ticket, duration, location, tag).any { it.isNotBlank() }
    else fields.map { it.second?.toString().orEmpty() } != saved

    Editor(if (existing == null) "New entry" else "Edit entry", saver, changed, {
        if (content.isBlank()) saver.reject("content" to "Write something first.")
        else saver.save(onClose) {
            if (existing != null) lists.journal.replace(existing.id, body(*fields.toTypedArray()))
            else lists.journal.create(body("category" to category.name, *fields.toTypedArray()))
        }
    }, onClose) {
        if (existing == null) ChoiceField(category, JournalCategory.entries, { category = it; subject = ""; ownTopic = false }, "Kind") { it.label }
        when (category) {
            JournalCategory.OFFICE -> {
                Field(project, { project = it }, "Project (optional)", hint = "Payment Gateway", error = saver.problem("project"), keyboard = Sentences)
                ChoiceField(workType, if (workType in WORK_TYPES) WORK_TYPES else WORK_TYPES + workType, { workType = it }, "Type of work")
                Field(ticket, { ticket = it }, "Ticket (optional)", hint = "JIRA-4021", error = saver.problem("ticketId"))
                Field(duration, { duration = it }, "Time spent (optional)", hint = "2.5h, 45m", error = saver.problem("duration"))
            }
            JournalCategory.LEARNING, JournalCategory.RELIGIOUS -> {
                val religious = category == JournalCategory.RELIGIOUS
                val topics = if (religious) RELIGIOUS_TOPICS else CAREER_TOPICS
                ChoiceField(
                    if (ownTopic) OTHER_TOPIC else subject.ifEmpty { NO_TOPIC }, listOf(NO_TOPIC) + topics + OTHER_TOPIC,
                    { ownTopic = it == OTHER_TOPIC; subject = if (it == OTHER_TOPIC || it == NO_TOPIC) "" else it }, "Topic",
                )
                if (ownTopic) Field(subject, { subject = it }, "Your topic", error = saver.problem("subject"), keyboard = Sentences)
                if (religious) Field(tag, { tag = it }, "Tag (optional)", hint = "Tafseer, Seerah, Hadith, Fiqh", error = saver.problem("tag"))
            }
            JournalCategory.MISC -> {
                Field(location, { location = it }, "Place (optional)", hint = "Bengaluru, Nandi Hills", error = saver.problem("location"), keyboard = Sentences)
                ChoiceField(activity, if (activity in MISC_ACTIVITIES) MISC_ACTIVITIES else MISC_ACTIVITIES + activity, { activity = it }, "Activity")
                Field(tag, { tag = it }, "Tag (optional)", hint = "Weekend outing", error = saver.problem("tag"))
            }
        }
        DateField(date, { date = it }, "Date", error = saver.problem("date"))
        Field(content, { content = it }, "What happened", error = saver.problem("content"), minLines = 7, keyboard = Sentences)
    }
}
