package com.kaisarnajar.muhasabah.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kaisarnajar.muhasabah.data.Dashboard
import com.kaisarnajar.muhasabah.data.Goal
import com.kaisarnajar.muhasabah.domain.APP_ZONE
import com.kaisarnajar.muhasabah.domain.appDate
import com.kaisarnajar.muhasabah.domain.leading
import com.kaisarnajar.muhasabah.domain.minuteOfDay
import com.kaisarnajar.muhasabah.domain.monday
import com.kaisarnajar.muhasabah.domain.toHijri
import com.kaisarnajar.muhasabah.ui.LocalContainer
import com.kaisarnajar.muhasabah.ui.Notices
import com.kaisarnajar.muhasabah.ui.OnVisible
import com.kaisarnajar.muhasabah.ui.brief
import com.kaisarnajar.muhasabah.ui.components.Deep
import com.kaisarnajar.muhasabah.ui.components.DeepStatusBar
import com.kaisarnajar.muhasabah.ui.components.LoadingBlocks
import com.kaisarnajar.muhasabah.ui.components.Message
import com.kaisarnajar.muhasabah.ui.components.PrayerTiles
import com.kaisarnajar.muhasabah.ui.components.QuietText
import com.kaisarnajar.muhasabah.ui.components.SavedNote
import com.kaisarnajar.muhasabah.ui.components.SectionTitle
import com.kaisarnajar.muhasabah.ui.countdown
import com.kaisarnajar.muhasabah.ui.factoryOf
import com.kaisarnajar.muhasabah.ui.goals.GoalEditor
import com.kaisarnajar.muhasabah.ui.long
import com.kaisarnajar.muhasabah.ui.nav.LocalNavigator
import com.kaisarnajar.muhasabah.ui.nav.SettingsRoute
import com.kaisarnajar.muhasabah.ui.rememberNow
import com.kaisarnajar.muhasabah.ui.savedLabel
import com.kaisarnajar.muhasabah.ui.spoken
import com.kaisarnajar.muhasabah.ui.theme.AppTheme
import com.kaisarnajar.muhasabah.ui.theme.Space
import com.kaisarnajar.muhasabah.ui.theme.TreeColors
import java.time.Instant
import java.time.LocalDate

@Composable
fun HomeScreen(
    openDay: (LocalDate) -> Unit,
    viewModel: HomeViewModel = viewModel(factory = factoryOf { HomeViewModel(it.home, it.lists) }),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val nowState = rememberNow(LocalContainer.current.clock)
    val today by remember { derivedStateOf { nowState.value.appDate() } }
    var alerts by rememberSaveable { mutableStateOf(false) }
    val home = state.home
    val goals by viewModel.goals.collectAsStateWithLifecycle()
    val goal = goals.let { if (it == null) home?.topGoal else it.leading() }
    var choosing by rememberSaveable { mutableStateOf(false) }
    var adding by rememberSaveable { mutableStateOf(false) }

    Notices(viewModel)
    OnVisible { viewModel.refresh() }
    // A new day begins while the app is open.
    LaunchedEffect(today) { if (home?.date?.let { it != today } == true) viewModel.refresh() }

    PullToRefreshBox(state.refreshing && home != null, viewModel::refresh, Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
            Deep(Modifier.fillMaxWidth()) {
                Column(Modifier.statusBarsPadding()) {
                    Greeting(today, home, waiting = home != null && home.hasAlerts(today)) { alerts = true }
                    if (home != null) GoalHero(goal, today, { percent -> goal?.let { viewModel.setProgress(it, percent) } }) { choosing = true }
                }
            }
            when {
                home != null -> Content(state, home, nowState.value, today, goals.orEmpty().filter { it.id != goal?.id && !it.isCompleted }, viewModel, openDay)
                state.error != null -> Message(
                    Icons.Rounded.CloudOff, "Your day couldn't be loaded", state.error!!.message,
                    action = "Try again", onAction = viewModel::refresh,
                )
                else -> LoadingBlocks(Modifier.padding(horizontal = Space.margin))
            }
        }
        if (home != null) QuickAdd(Modifier.align(Alignment.BottomEnd).padding(20.dp))
    }
    DeepStatusBar()
    if (choosing) {
        ChooseGoal(goals.orEmpty().filterNot { it.isCompleted }, goal, viewModel::lead, onAdd = { adding = true }) { choosing = false }
    }
    if (adding) GoalEditor(null) { adding = false }
    if (alerts && home != null) Alerts(home, today, { viewModel.setTrackerDone(it, today) }) { alerts = false }
}

/** The day, and the ways to what waits and to the settings. */
@Composable
private fun Greeting(today: LocalDate, home: Dashboard?, waiting: Boolean, openAlerts: () -> Unit) {
    val hijri = remember(today, home?.user?.settings?.hijriOffset) { today.toHijri(home?.user?.settings?.hijriOffset ?: 0) }
    val navigator = LocalNavigator.current
    Row(Modifier.fillMaxWidth().padding(horizontal = Space.margin).padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(today.long(), style = AppTheme.type.heading)
            Text("$hijri", style = AppTheme.type.label, color = AppTheme.colors.quietOnDeep)
        }
        IconButton(openAlerts, enabled = home != null) {
            Box {
                Icon(Icons.Outlined.Notifications, if (waiting) "Alerts, some are waiting" else "Alerts")
                if (waiting) Box(Modifier.align(Alignment.TopEnd).offset(2.dp, (-1).dp).size(9.dp).clip(CircleShape).background(TreeColors.blossom))
            }
        }
        IconButton({ navigator.open(SettingsRoute) }, Modifier.offset(8.dp)) { Icon(Icons.Outlined.Person, "Profile and settings") }
    }
}

/** How long until the next prayer, and the five of today to log. */
@Composable
private fun Prayers(
    state: HomeState,
    home: Dashboard,
    now: Instant,
    today: LocalDate,
    viewModel: HomeViewModel,
    openDay: (LocalDate) -> Unit,
) {
    val next = state.schedule?.next(now)
    Column {
        val left = next?.countdown(now)
        SectionTitle(
            if (next == null || left == null) "Prayers" else "${next.prayer.habit} in ${left.brief()}",
            Modifier.semantics(mergeDescendants = true) { if (next != null && left != null) contentDescription = "${next.prayer.habit} in ${left.spoken()}" },
        ) { QuietText("${home.spiritual.habits.count { it.isPrayer && it.isCompleted }} of 5 prayed") }
        if (next == null) {
            QuietText(
                if (home.user.settings.latitude == null) "Set your place in the settings to see prayer times."
                else "Prayer times aren't available right now.",
            )
        }
        val started = state.schedule?.latestStarted(now, today)
        PrayerTiles(
            home.spiritual, state.schedule?.day(today), first = started,
            onSelect = { id, status -> viewModel.setPrayer(today, id, status) },
            Modifier.padding(top = 10.dp),
        )
        if (state.schedule != null && started == null) TextButton({ openDay(today.minusDays(1)) }) { Text("Still to log yesterday's Isha?") }
    }
}

@Composable
private fun Content(
    state: HomeState,
    home: Dashboard,
    now: Instant,
    today: LocalDate,
    otherGoals: List<Goal>,
    viewModel: HomeViewModel,
    openDay: (LocalDate) -> Unit,
) {
    val weekend by viewModel.weekend.collectAsStateWithLifecycle()
    val savedAt = state.savedAt
    Column(
        Modifier.fillMaxWidth().padding(horizontal = Space.margin).padding(top = 24.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        if (state.error != null && savedAt != null) {
            SavedNote((if (state.error.isOffline) "Offline. " else "Couldn't refresh. ") + "Last updated ${savedAt.savedLabel(now)}")
        }
        if (home.date == today) Prayers(state, home, now, today, viewModel, openDay)
        val day = now.atZone(APP_ZONE).toLocalDate().let { state.schedule?.day(it) }
        NextToday(home.timetable, day, now.atZone(day?.zone ?: APP_ZONE).toLocalTime().minuteOfDay)
        if (home.tasks.isNotEmpty()) TodaysTasks(home.tasks, viewModel::setTask)
        if (weekend.isNotEmpty()) ThisWeekend(weekend, today) { id, done -> viewModel.setWeekend(id, today.monday, done) }
        SpentThisMonth(home.spending)
        if (otherGoals.isNotEmpty()) OtherGoals(otherGoals)
        Quote()
    }
}
