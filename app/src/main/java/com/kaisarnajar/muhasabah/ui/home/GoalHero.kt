package com.kaisarnajar.muhasabah.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import com.kaisarnajar.muhasabah.data.Goal
import com.kaisarnajar.muhasabah.domain.timeLeft
import com.kaisarnajar.muhasabah.ui.components.GOAL_LEAVES
import com.kaisarnajar.muhasabah.ui.components.GoalTree
import com.kaisarnajar.muhasabah.ui.components.ItemRow
import com.kaisarnajar.muhasabah.ui.components.PrimaryButton
import com.kaisarnajar.muhasabah.ui.components.QuietButton
import com.kaisarnajar.muhasabah.ui.components.QuietText
import com.kaisarnajar.muhasabah.ui.components.Sheet
import com.kaisarnajar.muhasabah.ui.components.Sprout
import com.kaisarnajar.muhasabah.ui.theme.AppTheme
import com.kaisarnajar.muhasabah.ui.theme.Space
import java.time.LocalDate
import kotlin.math.roundToInt

/** The goal the day begins with, and its tree. While the progress is being changed the tree already shows it. */
@Composable
fun GoalHero(goal: Goal?, today: LocalDate, onProgress: (Int) -> Unit, onChange: () -> Unit) {
    var draft by remember(goal?.id) { mutableStateOf<Int?>(null) }
    val progress = draft ?: goal?.progress ?: 0
    Column(Modifier.fillMaxWidth().padding(horizontal = Space.margin), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(goal?.title ?: "What are you working towards?", Modifier.padding(top = 12.dp).semantics { heading() }, style = AppTheme.type.hero)
        val note = if (goal == null) "Pick one goal to see here every day." else goal.description?.takeIf { it.isNotBlank() }
        if (note != null) Text(note, color = AppTheme.colors.quietOnDeep)
        if (goal != null) Figures(progress, goal.timeLeft(today))
        val saved = draft
        if (goal != null && saved != null) {
            ProgressSlider(goal.title, saved) { draft = it }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                PrimaryButton("Save progress", { if (saved != goal.progress) onProgress(saved); draft = null }, onDeep = true)
                QuietButton("Cancel") { draft = null }
            }
        } else {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), itemVerticalAlignment = Alignment.CenterVertically) {
                if (goal == null) PrimaryButton("Choose a goal", onChange, onDeep = true)
                else {
                    PrimaryButton("Update progress", { draft = goal.progress }, onDeep = true)
                    QuietButton("Change goal", onChange)
                }
            }
        }
        GoalTree(
            progress / 100f, Modifier.align(Alignment.CenterHorizontally).padding(top = 4.dp).widthIn(max = 300.dp).fillMaxWidth(),
            label = "$progress percent done",
        )
    }
}

@Composable
private fun Figures(progress: Int, left: Pair<String, String>?) {
    val colors = AppTheme.colors
    FlowRow(horizontalArrangement = Arrangement.spacedBy(28.dp)) {
        listOfNotNull("$progress%" to "done", left).forEachIndexed { i, (figure, words) ->
            Row(Modifier.semantics(mergeDescendants = true) {}, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(figure, Modifier.alignByBaseline(), style = AppTheme.type.figure, color = if (i == 0) colors.lime else colors.onDeep)
                Text(words, Modifier.alignByBaseline())
            }
        }
    }
}

@Composable
private fun ProgressSlider(title: String, progress: Int, onChange: (Int) -> Unit) {
    val colors = AppTheme.colors
    Slider(
        progress.toFloat(), { onChange(it.roundToInt()) },
        Modifier.semantics {
            contentDescription = "Progress of $title"
            stateDescription = "$progress percent"
        },
        valueRange = 0f..100f,
        colors = SliderDefaults.colors(thumbColor = colors.lime, activeTrackColor = colors.lime, inactiveTrackColor = colors.quietOnDeep.copy(alpha = 0.3f)),
    )
}

/** The goals to choose the leading one from. */
@Composable
fun ChooseGoal(goals: List<Goal>, current: Goal?, onChoose: (Goal) -> Unit, onAdd: () -> Unit, onClose: () -> Unit) {
    Sheet("Choose a goal", onClose) {
        if (goals.isEmpty()) item { QuietText("You have no open goals yet.") }
        goals.forEach { goal ->
            item(goal.id) {
                ItemRow(
                    goal.title, details = if (goal.id == current?.id) "${goal.progress}%, shown now" else "${goal.progress}%",
                    onClick = { onChoose(goal); onClose() },
                    leading = { Sprout((goal.progress * GOAL_LEAVES / 100f).roundToInt()) },
                )
            }
        }
        item { TextButton({ onClose(); onAdd() }) { Text("Add a new goal") } }
    }
}
