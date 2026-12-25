package com.kaisarnajar.muhasabah.ui.focus

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kaisarnajar.muhasabah.data.ApiResult
import com.kaisarnajar.muhasabah.data.FocusSession
import com.kaisarnajar.muhasabah.data.FocusState
import com.kaisarnajar.muhasabah.data.repo.body
import com.kaisarnajar.muhasabah.domain.APP_ZONE
import com.kaisarnajar.muhasabah.domain.AppClock
import com.kaisarnajar.muhasabah.domain.appDate
import com.kaisarnajar.muhasabah.domain.formatMinutes
import com.kaisarnajar.muhasabah.domain.formatTime
import com.kaisarnajar.muhasabah.ui.LocalContainer
import com.kaisarnajar.muhasabah.ui.Notices
import com.kaisarnajar.muhasabah.ui.OnVisible
import com.kaisarnajar.muhasabah.ui.components.Chips
import com.kaisarnajar.muhasabah.ui.components.Field
import com.kaisarnajar.muhasabah.ui.components.Filter
import com.kaisarnajar.muhasabah.ui.components.GroupTitle
import com.kaisarnajar.muhasabah.ui.components.ItemRow
import com.kaisarnajar.muhasabah.ui.components.MenuItem
import com.kaisarnajar.muhasabah.ui.components.MoreMenu
import com.kaisarnajar.muhasabah.ui.components.Page
import com.kaisarnajar.muhasabah.ui.components.PeriodChips
import com.kaisarnajar.muhasabah.ui.components.PrimaryButton
import com.kaisarnajar.muhasabah.ui.components.QuietText
import com.kaisarnajar.muhasabah.ui.components.SectionTitle
import com.kaisarnajar.muhasabah.ui.components.SwitchRow
import com.kaisarnajar.muhasabah.ui.countdown
import com.kaisarnajar.muhasabah.ui.forms.Confirm
import com.kaisarnajar.muhasabah.ui.forms.Editor
import com.kaisarnajar.muhasabah.ui.forms.Numbers
import com.kaisarnajar.muhasabah.ui.forms.Sentences
import com.kaisarnajar.muhasabah.ui.forms.rememberSaver
import com.kaisarnajar.muhasabah.ui.money.heading
import com.kaisarnajar.muhasabah.ui.nav.LocalNavigator
import com.kaisarnajar.muhasabah.ui.recordsViewModel
import com.kaisarnajar.muhasabah.ui.rememberNow
import com.kaisarnajar.muhasabah.ui.spoken
import com.kaisarnajar.muhasabah.ui.theme.AppTheme
import com.kaisarnajar.muhasabah.ui.theme.Space
import kotlinx.coroutines.launch
import java.time.Duration
import java.util.Locale

private val PRESETS = listOf(15, 25, 45, 60)

@Composable
fun FocusScreen() {
    val container = LocalContainer.current
    val timer = container.focus
    val lists = container.lists
    val scope = rememberCoroutineScope()
    val model = recordsViewModel(lists.focus)
    val history by model.state.collectAsStateWithLifecycle()
    val stored by produceState<FocusState?>(null) { timer.state.collect { value = it } }
    val focus = stored ?: return
    // The timer runs by the phone's clock, never by the moved one of a debug build.
    val now by rememberNow(remember { AppClock() })
    val left = Duration.ofMillis(focus.left(now.toEpochMilli()))
    val today = lists.today()
    var full by rememberSaveable { mutableStateOf(false) }
    var finishing by rememberSaveable { mutableStateOf(false) }
    var custom by rememberSaveable { mutableStateOf(false) }
    var filter by remember { mutableStateOf(Filter()) }
    var renaming by remember { mutableStateOf<FocusSession?>(null) }
    var deleting by remember { mutableStateOf<FocusSession?>(null) }
    Notices(model)
    OnVisible {
        timer.finishIfDue()
        timer.save()
        model.refresh()
    }
    LaunchedEffect(focus.endsAt, left.isZero) { if (focus.endsAt != null && left.isZero) timer.finishIfDue() }
    val askNotify = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (!granted) model.say("Without notifications you'll hear the timer only while the app is open.")
    }

    val buttons = @Composable {
        Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(4.dp), Alignment.CenterHorizontally) {
            PrimaryButton(
                when {
                    focus.endsAt != null -> "Pause"
                    focus.pausedLeft != null -> "Continue"
                    else -> "Start"
                },
                { scope.launch { if (focus.endsAt != null) timer.pause() else timer.start() } }, Modifier.widthIn(min = 200.dp),
            )
            if (focus.active) {
                Row {
                    TextButton({ finishing = true }) { Text("Finish early") }
                    TextButton({ scope.launch { timer.reset() } }) { Text("Reset") }
                }
            }
        }
    }

    Page(
        "Focus timer", history.copy(value = history.value.orEmpty()), model::refresh, LocalNavigator.current.back,
        actions = { IconButton({ full = true }) { Icon(Icons.Rounded.Fullscreen, "Full screen") } },
    ) { sessions ->
        item("timer") {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(20.dp)) {
                Ring(focus, left, Modifier.widthIn(max = 280.dp).fillMaxWidth().padding(top = 8.dp))
                buttons()
                if (!focus.active) {
                    Chips(
                        PRESETS + if (focus.minutes in PRESETS) 0 else focus.minutes, focus.minutes,
                        { if (it == 0 || it == focus.minutes && it !in PRESETS) custom = true else scope.launch { timer.edit(minutes = it) } }, inset = 0.dp,
                    ) { if (it == 0) "Other" else "$it min" }
                }
                LabelField(focus.label) { scope.launch { timer.edit(label = it) } }
                SwitchRow("Sound when it ends", focus.chime) { on ->
                    scope.launch { timer.edit(chime = on) }
                    if (on && !container.notifier.allowed && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        askNotify.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                }
                if (focus.unsaved.isNotEmpty()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        QuietText("${focus.unsaved.size} finished, waiting for a connection to be saved.", Modifier.weight(1f))
                        TextButton({ scope.launch { if (!timer.save()) model.say("Still no connection. It's kept on this phone.") } }) { Text("Save now") }
                    }
                }
            }
        }
        item("history") {
            SectionTitle("History", Modifier.padding(top = Space.group))
            PeriodChips(filter, today, { filter = it }, years = sessions.map { it.completedAt.appDate().year }, inset = 0.dp)
        }
        val shown = sessions.filter { it.completedAt.appDate() in filter.range(today) }
        item("stats") {
            val minutes = shown.sumOf { it.duration }
            Row(Modifier.padding(top = 12.dp)) {
                listOf(
                    String.format(Locale.ENGLISH, "%.1f h", minutes / 60f) to "focused",
                    formatMinutes(sessions.filter { it.completedAt.appDate() == today }.sumOf { it.duration }) to "today",
                    "${shown.size}" to if (shown.size == 1) "session" else "sessions",
                    (if (shown.isEmpty()) "0 min" else formatMinutes(Math.round(minutes / shown.size.toFloat()))) to "average",
                ).forEach { (figure, label) ->
                    Column(Modifier.weight(1f)) {
                        Text(figure, style = AppTheme.type.amount)
                        QuietText(label)
                    }
                }
            }
        }
        shown.groupBy { it.completedAt.appDate() }.forEach { (day, group) ->
            item("day-$day") { GroupTitle(day.heading(today), trailing = formatMinutes(group.sumOf { it.duration })) }
            items(group, { it.id }) { session ->
                val title = session.label ?: "Focus session"
                ItemRow(title, Modifier.animateItem(), formatTime(session.completedAt.atZone(APP_ZONE).toLocalTime())) {
                    Text(formatMinutes(session.duration), style = AppTheme.type.amount)
                    MoreMenu(title, MenuItem("Change label") { renaming = session }, MenuItem("Delete", true) { deleting = session })
                }
            }
        }
    }
    if (full) {
        FullScreen({ full = false }) {
            Ring(focus, left, Modifier.widthIn(max = 420.dp).fillMaxWidth())
            if (focus.label.isNotBlank()) Text(focus.label, style = AppTheme.type.heading)
            buttons()
        }
    }
    if (finishing) {
        val minutes = timer.elapsedMinutes(focus)
        Confirm("Finish now?", "This saves ${if (minutes == 1) "1 minute" else "$minutes minutes"} of focus.", "Finish", { finishing = false }) {
            scope.launch { timer.finishEarly() }
        }
    }
    if (custom) MinutesEditor(focus.minutes, { custom = false }) { timer.edit(minutes = it) }
    renaming?.let { session ->
        LabelEditor(session, { renaming = null }) { label -> lists.focus.change(session.id, body("label" to label)) }
    }
    deleting?.let { session ->
        Confirm("Delete this session?", "${formatMinutes(session.duration)} of focus will be removed from your history.", "Delete", { deleting = null }) {
            model.change { lists.focus.delete(session.id) }
        }
    }
}

/** The label is kept as it is typed, so nothing is lost when the screen closes. */
@Composable
private fun LabelField(saved: String, onSave: (String) -> Unit) {
    var text by rememberSaveable { mutableStateOf(saved) }
    Field(text, { text = it.take(500); onSave(text) }, "What are you working on? (optional)", keyboard = Sentences)
}

/** The session as a ring of light that empties as time passes. */
@Composable
private fun Ring(focus: FocusState, left: Duration, modifier: Modifier) {
    val colors = AppTheme.colors
    val share = left.toMillis() / focus.total.toFloat()
    val status = when {
        focus.endsAt != null -> "left"
        focus.pausedLeft != null -> "paused"
        else -> "ready"
    }
    Box(modifier.aspectRatio(1f).clearAndSetSemantics { contentDescription = "${left.spoken()}, $status" }, Alignment.Center) {
        Canvas(Modifier.fillMaxSize().padding(10.dp)) {
            val stroke = 12.dp.toPx()
            val box = Size(size.width - stroke, size.height - stroke)
            val at = Offset(stroke / 2, stroke / 2)
            drawArc(colors.sunken, 0f, 360f, false, at, box, style = Stroke(stroke))
            if (share > 0f) {
                drawArc(
                    Brush.linearGradient(listOf(colors.gold, colors.goldText)), -90f, 360f * share, false, at, box,
                    alpha = if (focus.pausedLeft != null) 0.5f else 1f, style = Stroke(stroke, cap = StrokeCap.Round),
                )
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(left.countdown(), style = AppTheme.type.display, maxLines = 1)
            QuietText(status)
        }
    }
}

@Composable
private fun FullScreen(onClose: () -> Unit, content: @Composable () -> Unit) {
    Dialog(onClose, DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        val view = LocalView.current
        val window = (view.parent as? DialogWindowProvider)?.window
        SideEffect {
            view.keepScreenOn = true
            window?.let { WindowCompat.getInsetsController(it, view).hide(WindowInsetsCompat.Type.systemBars()) }
        }
        Box(Modifier.fillMaxSize().background(AppTheme.colors.background)) {
            Column(Modifier.fillMaxSize().padding(32.dp), Arrangement.spacedBy(28.dp, Alignment.CenterVertically), Alignment.CenterHorizontally) { content() }
            IconButton(onClose, Modifier.align(Alignment.TopEnd).padding(24.dp)) { Icon(Icons.Rounded.FullscreenExit, "Leave full screen") }
        }
    }
}

@Composable
private fun MinutesEditor(before: Int, onClose: () -> Unit, onSave: suspend (Int) -> Unit) {
    val saver = rememberSaver()
    var text by rememberSaveable { mutableStateOf("$before") }
    Editor("Length", saver, text != "$before", {
        val minutes = text.trim().toIntOrNull()?.takeIf { it in 1..180 }
        if (minutes == null) saver.reject("minutes" to "Choose 1 to 180 minutes.")
        else saver.save(onClose) { onSave(minutes); ApiResult.Ok(Unit) }
    }, onClose) { Field(text, { text = it }, "Minutes", error = saver.problem("minutes"), keyboard = Numbers) }
}

@Composable
private fun LabelEditor(session: FocusSession, onClose: () -> Unit, onSave: suspend (String?) -> ApiResult<*>) {
    val saver = rememberSaver()
    var text by rememberSaveable { mutableStateOf(session.label.orEmpty()) }
    Editor("Change label", saver, text != session.label.orEmpty(), { saver.save(onClose) { onSave(text.trim().ifEmpty { null }) } }, onClose) {
        Field(text, { text = it }, "What you worked on", error = saver.problem("label"), keyboard = Sentences)
    }
}
