package com.kaisarnajar.muhasabah.ui.fitness

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kaisarnajar.muhasabah.data.FitnessLog
import com.kaisarnajar.muhasabah.data.repo.body
import com.kaisarnajar.muhasabah.domain.ACTIVITIES
import com.kaisarnajar.muhasabah.domain.FitnessSummary
import com.kaisarnajar.muhasabah.domain.GYM
import com.kaisarnajar.muhasabah.domain.MUSCLE_GROUPS
import com.kaisarnajar.muhasabah.domain.Period
import com.kaisarnajar.muhasabah.domain.fitnessSummary
import com.kaisarnajar.muhasabah.domain.formatMinutes
import com.kaisarnajar.muhasabah.ui.LocalContainer
import com.kaisarnajar.muhasabah.ui.Notices
import com.kaisarnajar.muhasabah.ui.OnVisible
import com.kaisarnajar.muhasabah.ui.components.Field
import com.kaisarnajar.muhasabah.ui.components.Filter
import com.kaisarnajar.muhasabah.ui.components.GroupTitle
import com.kaisarnajar.muhasabah.ui.components.ItemRow
import com.kaisarnajar.muhasabah.ui.components.MenuItem
import com.kaisarnajar.muhasabah.ui.components.Message
import com.kaisarnajar.muhasabah.ui.components.MoreMenu
import com.kaisarnajar.muhasabah.ui.components.Page
import com.kaisarnajar.muhasabah.ui.components.Panel
import com.kaisarnajar.muhasabah.ui.components.PeriodChips
import com.kaisarnajar.muhasabah.ui.components.ProgressLine
import com.kaisarnajar.muhasabah.ui.components.QuietText
import com.kaisarnajar.muhasabah.ui.forms.ChoiceField
import com.kaisarnajar.muhasabah.ui.forms.Confirm
import com.kaisarnajar.muhasabah.ui.forms.DateField
import com.kaisarnajar.muhasabah.ui.forms.Decimals
import com.kaisarnajar.muhasabah.ui.forms.Editor
import com.kaisarnajar.muhasabah.ui.forms.Numbers
import com.kaisarnajar.muhasabah.ui.forms.Sentences
import com.kaisarnajar.muhasabah.ui.forms.rememberSaver
import com.kaisarnajar.muhasabah.ui.money.heading
import com.kaisarnajar.muhasabah.ui.nav.LocalNavigator
import com.kaisarnajar.muhasabah.ui.recordsViewModel
import com.kaisarnajar.muhasabah.ui.theme.AppTheme

@Composable
fun FitnessScreen() {
    val lists = LocalContainer.current.lists
    val model = recordsViewModel(lists.fitness)
    val state by model.state.collectAsStateWithLifecycle()
    val today = lists.today()
    var filter by remember { mutableStateOf(Filter(Period.WEEK)) }
    var adding by rememberSaveable { mutableStateOf(false) }
    var editing by remember { mutableStateOf<FitnessLog?>(null) }
    var deleting by remember { mutableStateOf<FitnessLog?>(null) }
    Notices(model)
    OnVisible { model.refresh() }
    Page(
        "Fitness", state, model::refresh, LocalNavigator.current.back, add = "Add workout" to { adding = true },
        top = { PeriodChips(filter, today, { filter = it }, years = state.value.orEmpty().map { it.date.year }) },
    ) { logs ->
        val shown = logs.filter { it.date in filter.range(today) }
        if (shown.isEmpty()) item { Message(Icons.Rounded.FitnessCenter, "No workouts here", "Add what you did, or look at another period.", action = "Add workout") { adding = true } }
        else item { Summary(shown.fitnessSummary(), filter.label(today)) }
        shown.groupBy { it.date }.forEach { (day, group) ->
            item("day-$day") { GroupTitle(day.heading(today), trailing = formatMinutes(group.sumOf { it.duration })) }
            items(group, { it.id }) { log ->
                ItemRow(log.activity, Modifier.animateItem(), log.details(), { editing = log }) {
                    Text(formatMinutes(log.duration), style = AppTheme.type.amount)
                    MoreMenu("${log.activity}, ${day.heading(today)}", MenuItem("Edit") { editing = log }, MenuItem("Delete", true) { deleting = log })
                }
            }
        }
    }
    if (adding) WorkoutEditor(null) { adding = false }
    editing?.let { WorkoutEditor(it) { editing = null } }
    deleting?.let { log ->
        Confirm("Delete this workout?", "${log.activity} from ${log.date.heading(today)} will be deleted.", "Delete", { deleting = null }) { model.change { lists.fitness.delete(log.id) } }
    }
}

private fun FitnessLog.details(): String {
    val sets = listOfNotNull(
        exercisesCount?.let { "$it exercises" }, setsCount?.let { "$it sets" }, repsCount?.let { "$it reps" },
    ).takeIf { activity == GYM }.orEmpty()
    val line = (listOfNotNull(muscleGroup.takeIf { activity == GYM }) + sets + listOfNotNull(distance?.let { "${it.toPlainString()} km" })).joinToString(", ")
    return listOf(line, notes.orEmpty()).filter { it.isNotBlank() }.joinToString("\n")
}

@Composable
private fun Summary(summary: FitnessSummary, period: String) {
    Column(Modifier.padding(top = 20.dp), verticalArrangement = Arrangement.spacedBy(20.dp)) {
        Column(Modifier.semantics(mergeDescendants = true) {}) {
            QuietText("Active, ${period.lowercase()}")
            Text(formatMinutes(summary.minutes), style = AppTheme.type.display)
        }
        Row {
            listOf(
                Triple("Gym", "${summary.gym}", if (summary.gym == 1) "session" else "sessions"),
                Triple("Sports", "${summary.sports}", formatMinutes(summary.sportsMinutes)),
                Triple("Running", "${summary.runningDistance.stripTrailingZeros().toPlainString()} km", formatMinutes(summary.runningMinutes)),
            ).forEach { (label, figure, note) ->
                Column(Modifier.weight(1f).semantics(mergeDescendants = true) {}) {
                    QuietText(label)
                    Text(figure, style = AppTheme.type.title)
                    QuietText(note)
                }
            }
        }
        if (summary.muscles.isNotEmpty()) {
            Panel {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Muscles trained", style = AppTheme.type.heading)
                    summary.muscles.sortedByDescending { it.second }.forEach { (name, count) ->
                        Row(Modifier.semantics(mergeDescendants = true) {}, Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
                            Text(name, Modifier.weight(1f))
                            ProgressLine(count / summary.gym.toFloat(), Modifier.weight(1f))
                            Text("$count", style = AppTheme.type.label)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun WorkoutEditor(existing: FitnessLog?, onClose: () -> Unit) {
    val lists = LocalContainer.current.lists
    val saver = rememberSaver()
    var activity by rememberSaveable { mutableStateOf(existing?.activity ?: GYM) }
    var duration by rememberSaveable { mutableStateOf("${existing?.duration ?: 30}") }
    var date by rememberSaveable { mutableStateOf(existing?.date ?: lists.today()) }
    var distance by rememberSaveable { mutableStateOf(existing?.distance?.toPlainString().orEmpty()) }
    var muscle by rememberSaveable { mutableStateOf(existing?.muscleGroup ?: MUSCLE_GROUPS.first()) }
    var exercises by rememberSaveable { mutableStateOf(existing?.exercisesCount?.toString().orEmpty()) }
    var sets by rememberSaveable { mutableStateOf(existing?.setsCount?.toString().orEmpty()) }
    var reps by rememberSaveable { mutableStateOf(existing?.repsCount?.toString().orEmpty()) }
    var notes by rememberSaveable { mutableStateOf(existing?.notes.orEmpty()) }
    val typed = listOf(activity, duration, "$date", distance, muscle, exercises, sets, reps, notes)
    val before = rememberSaveable { ArrayList(typed) }
    val gym = activity == GYM

    Editor(if (existing == null) "New workout" else "Edit workout", saver, typed != before, {
        fun wrong(text: String) = text.isNotBlank() && text.trim().toIntOrNull()?.takeIf { it in 0..100_000 } == null
        val problems = listOfNotNull(
            ("duration" to "Enter at least 1 minute.").takeIf { (duration.trim().toIntOrNull() ?: 0) !in 1..100_000 },
            ("distance" to "Use at most 3 digits and 2 decimals.").takeIf { !gym && distance.isNotBlank() && !Regex("""\d{1,3}(\.\d{1,2})?""").matches(distance.trim()) },
            ("exercisesCount" to "Use a whole number.").takeIf { gym && wrong(exercises) },
            ("setsCount" to "Use a whole number.").takeIf { gym && wrong(sets) },
            ("repsCount" to "Use a whole number.").takeIf { gym && wrong(reps) },
        )
        if (problems.isNotEmpty()) saver.reject(*problems.toTypedArray())
        else saver.save(onClose) {
            val body = body(
                "activity" to activity, "duration" to duration.trim().toInt(), "date" to date, "notes" to notes,
                "distance" to distance.trim().takeIf { !gym && it.isNotEmpty() },
                "muscleGroup" to muscle.takeIf { gym },
                "exercisesCount" to exercises.trim().toIntOrNull().takeIf { gym },
                "setsCount" to sets.trim().toIntOrNull().takeIf { gym },
                "repsCount" to reps.trim().toIntOrNull().takeIf { gym },
            )
            if (existing == null) lists.fitness.create(body) else lists.fitness.replace(existing.id, body)
        }
    }, onClose) {
        ChoiceField(activity, if (activity in ACTIVITIES) ACTIVITIES else ACTIVITIES + activity, { activity = it }, "Activity")
        Field(duration, { duration = it }, "Minutes", error = saver.problem("duration"), keyboard = Numbers)
        if (gym) {
            ChoiceField(muscle, if (muscle in MUSCLE_GROUPS) MUSCLE_GROUPS else MUSCLE_GROUPS + muscle, { muscle = it }, "Muscles")
            Field(exercises, { exercises = it }, "Exercises (optional)", error = saver.problem("exercisesCount"), keyboard = Numbers)
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Field(sets, { sets = it }, "Sets", Modifier.weight(1f), saver.problem("setsCount"), keyboard = Numbers)
                Field(reps, { reps = it }, "Reps", Modifier.weight(1f), saver.problem("repsCount"), keyboard = Numbers)
            }
        } else {
            Field(distance, { distance = it }, "Distance in km (optional)", error = saver.problem("distance"), keyboard = Decimals)
        }
        DateField(date, { date = it }, "Date", error = saver.problem("date"))
        Field(notes, { notes = it }, "Notes (optional)", error = saver.problem("notes"), minLines = 3, keyboard = Sentences)
    }
}
