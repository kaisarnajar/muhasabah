package com.kaisarnajar.muhasabah.ui.goals

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kaisarnajar.muhasabah.data.Goal
import com.kaisarnajar.muhasabah.data.repo.body
import com.kaisarnajar.muhasabah.ui.LocalContainer
import com.kaisarnajar.muhasabah.ui.Notices
import com.kaisarnajar.muhasabah.ui.OnVisible
import com.kaisarnajar.muhasabah.ui.components.Chips
import com.kaisarnajar.muhasabah.ui.components.MenuItem
import com.kaisarnajar.muhasabah.ui.components.Message
import com.kaisarnajar.muhasabah.ui.components.MoreMenu
import com.kaisarnajar.muhasabah.ui.components.Page
import com.kaisarnajar.muhasabah.ui.components.Panel
import com.kaisarnajar.muhasabah.ui.components.ProgressLine
import com.kaisarnajar.muhasabah.ui.components.QuietText
import com.kaisarnajar.muhasabah.ui.components.Tick
import com.kaisarnajar.muhasabah.ui.forms.Confirm
import com.kaisarnajar.muhasabah.ui.nav.LocalNavigator
import com.kaisarnajar.muhasabah.ui.recordsViewModel
import com.kaisarnajar.muhasabah.ui.sentenceCase
import com.kaisarnajar.muhasabah.ui.short
import com.kaisarnajar.muhasabah.ui.theme.AppTheme
import com.kaisarnajar.muhasabah.ui.theme.Radius
import java.time.LocalDate
import kotlin.math.roundToInt

val GOAL_CATEGORIES = listOf("RELIGIOUS", "CAREER", "FINANCES", "HEALTH", "PERSONAL")
fun goalCategory(key: String) = if (key == "HEALTH") "Health and fitness" else key.sentenceCase()

@Composable
fun GoalsScreen() {
    val lists = LocalContainer.current.lists
    val model = recordsViewModel(lists.goals)
    val state by model.state.collectAsStateWithLifecycle()
    val today = lists.today()
    var category by rememberSaveable { mutableStateOf<String?>(null) }
    var adding by rememberSaveable { mutableStateOf(false) }
    var editing by remember { mutableStateOf<Goal?>(null) }
    var deleting by remember { mutableStateOf<Goal?>(null) }
    Notices(model)
    OnVisible { model.refresh() }
    Page(
        "Goals", state, model::refresh, LocalNavigator.current.back, add = "Add goal" to { adding = true },
        top = { Chips(listOf(null) + GOAL_CATEGORIES, category, { category = it }, Modifier.padding(bottom = 8.dp)) { it?.let(::goalCategory) ?: "All" } },
        spacing = 12.dp,
    ) { goals ->
        val shown = goals.filter { category == null || it.category == category }.sortedBy { !it.isTopGoal }
        if (shown.isEmpty()) {
            item { Message(Icons.Rounded.Flag, "No goals here", "Set one you want to work towards.", action = "Add goal") { adding = true } }
        }
        items(shown, { it.id }) { goal ->
            GoalItem(
                goal, today, Modifier.animateItem(),
                onDone = { model.change { lists.setGoalDone(goal.id, it) } },
                onProgress = { value -> model.change { lists.goals.changeNow(goal.id, body("progress" to value)) { it.copy(progress = value, isCompleted = value == 100) } } },
                MenuItem("Edit") { editing = goal },
                MenuItem(if (goal.isTopGoal) "Remove as main goal" else "Make main goal") {
                    model.change { lists.setTopGoal(body("goalId" to goal.id.takeIf { !goal.isTopGoal })) }
                },
                MenuItem("Delete", true) { deleting = goal },
            )
        }
    }
    if (adding) GoalEditor(null) { adding = false }
    editing?.let { GoalEditor(it) { editing = null } }
    deleting?.let { goal ->
        Confirm("Delete this goal?", "“${goal.title}” and its progress will be deleted.", "Delete", { deleting = null }) { model.change { lists.goals.delete(goal.id) } }
    }
}

@Composable
private fun GoalItem(
    goal: Goal,
    today: LocalDate,
    modifier: Modifier,
    onDone: (Boolean) -> Unit,
    onProgress: (Int) -> Unit,
    vararg menu: MenuItem,
) {
    val colors = AppTheme.colors
    var dragged by remember(goal.progress) { mutableStateOf<Float?>(null) }
    val progress = dragged?.roundToInt() ?: goal.progress
    Panel(modifier) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(
                    Modifier.offset((-12).dp).clip(Radius.control).clickable { onDone(!goal.isCompleted) }.padding(12.dp).semantics {
                        role = Role.Checkbox
                        contentDescription = "${goal.title}, reached"
                        toggleableState = if (goal.isCompleted) ToggleableState.On else ToggleableState.Off
                    },
                ) { Tick(goal.isCompleted) }
                Column(Modifier.weight(1f).offset((-8).dp)) {
                    if (goal.isTopGoal) Text("Main goal", style = AppTheme.type.caption, color = colors.goldText)
                    Text(goal.title, style = AppTheme.type.heading)
                }
                MoreMenu(goal.title, *menu)
            }
            goal.description?.takeIf { it.isNotBlank() }?.let { QuietText(it) }
            QuietText(
                listOfNotNull(
                    goalCategory(goal.category), "${goal.priority.sentenceCase()} priority",
                    goal.targetDate?.let { "${if (it < today && !goal.isCompleted) "was due" else "by"} ${it.short(today)}" },
                ).joinToString(", "),
            )
            if (goal.isCompleted) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    ProgressLine(1f, Modifier.weight(1f), colors.positive)
                    Text("Reached", style = AppTheme.type.label, color = colors.positive)
                }
            } else {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Slider(
                        progress.toFloat(), { dragged = it }, Modifier.weight(1f).semantics {
                            contentDescription = "Progress of ${goal.title}"
                            stateDescription = "$progress percent"
                        },
                        onValueChangeFinished = { dragged?.roundToInt()?.let { if (it != goal.progress) onProgress(it) else dragged = null } },
                        valueRange = 0f..100f,
                        colors = SliderDefaults.colors(thumbColor = colors.gold, activeTrackColor = colors.gold, inactiveTrackColor = colors.sunken),
                    )
                    Text("$progress%", style = AppTheme.type.amount)
                }
            }
        }
    }
}
