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
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kaisarnajar.muhasabah.data.Dashboard
import com.kaisarnajar.muhasabah.domain.APP_ZONE
import com.kaisarnajar.muhasabah.domain.PrayerSchedule
import com.kaisarnajar.muhasabah.domain.appDate
import com.kaisarnajar.muhasabah.domain.formatTime
import com.kaisarnajar.muhasabah.domain.minuteOfDay
import com.kaisarnajar.muhasabah.domain.toHijri
import com.kaisarnajar.muhasabah.ui.LocalContainer
import com.kaisarnajar.muhasabah.ui.Notices
import com.kaisarnajar.muhasabah.ui.OnVisible
import com.kaisarnajar.muhasabah.ui.components.Band
import com.kaisarnajar.muhasabah.ui.components.LoadingBlocks
import com.kaisarnajar.muhasabah.ui.components.Message
import com.kaisarnajar.muhasabah.ui.components.PrayerWindows
import com.kaisarnajar.muhasabah.ui.components.SavedNote
import com.kaisarnajar.muhasabah.ui.countdown
import com.kaisarnajar.muhasabah.ui.factoryOf
import com.kaisarnajar.muhasabah.ui.long
import com.kaisarnajar.muhasabah.ui.nav.LocalNavigator
import com.kaisarnajar.muhasabah.ui.nav.SettingsRoute
import com.kaisarnajar.muhasabah.ui.rememberNow
import com.kaisarnajar.muhasabah.ui.savedLabel
import com.kaisarnajar.muhasabah.ui.spoken
import com.kaisarnajar.muhasabah.ui.theme.AppTheme
import com.kaisarnajar.muhasabah.ui.theme.Space
import java.time.Instant
import java.time.LocalDate

@Composable
fun HomeScreen(
    openDay: (LocalDate) -> Unit,
    viewModel: HomeViewModel = viewModel(factory = factoryOf { HomeViewModel(it.home) }),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val nowState = rememberNow(LocalContainer.current.clock)
    val today by remember { derivedStateOf { nowState.value.appDate() } }
    var alerts by rememberSaveable { mutableStateOf(false) }
    val home = state.home

    Notices(viewModel)
    OnVisible { viewModel.refresh() }
    // A new day begins while the app is open.
    LaunchedEffect(today) { if (home?.date?.let { it != today } == true) viewModel.refresh() }

    PullToRefreshBox(state.refreshing && home != null, viewModel::refresh, Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
            Band {
                Column(Modifier.padding(horizontal = Space.margin)) {
                    Greeting(today, home, waiting = home != null && home.hasAlerts(today)) { alerts = true }
                    NextPrayer(nowState.value, state.schedule, home)
                }
                if (home != null && home.date == today) {
                    Windows(state, home, nowState.value, today, viewModel, openDay)
                }
            }
            when {
                home != null -> Content(state, home, nowState.value, viewModel)
                state.error != null -> Message(
                    Icons.Rounded.CloudOff, "Your day couldn't be loaded", state.error!!.message,
                    action = "Try again", onAction = viewModel::refresh,
                )
                else -> LoadingBlocks(Modifier.padding(horizontal = Space.margin))
            }
        }
        if (home != null) QuickAdd(Modifier.align(Alignment.BottomEnd).padding(20.dp))
    }
    if (alerts && home != null) Alerts(home, today, { viewModel.setTrackerDone(it, today) }) { alerts = false }
}

/** The day, and the ways to what waits and to the settings. */
@Composable
private fun Greeting(today: LocalDate, home: Dashboard?, waiting: Boolean, openAlerts: () -> Unit) {
    val hijri = remember(today, home?.user?.settings?.hijriOffset) { today.toHijri(home?.user?.settings?.hijriOffset ?: 0) }
    val navigator = LocalNavigator.current
    Row(Modifier.fillMaxWidth().padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(today.long(), style = AppTheme.type.heading)
            Text("$hijri", style = AppTheme.type.label)
        }
        IconButton(openAlerts, enabled = home != null) {
            Box {
                Icon(Icons.Outlined.Notifications, if (waiting) "Alerts, some are waiting" else "Alerts", tint = AppTheme.colors.text)
                if (waiting) Box(Modifier.align(Alignment.TopEnd).offset(2.dp, (-1).dp).size(9.dp).clip(CircleShape).background(AppTheme.colors.accent))
            }
        }
        IconButton({ navigator.open(SettingsRoute) }, Modifier.offset(8.dp)) { Icon(Icons.Outlined.Person, "Profile and settings") }
    }
}

@Composable
private fun NextPrayer(now: Instant, schedule: PrayerSchedule?, home: Dashboard?) {
    val next = schedule?.next(now)
    if (next == null) {
        val text = when {
            home == null -> return
            home.user.settings.latitude == null -> "Set your place in the settings to see prayer times."
            else -> "Prayer times aren't available right now."
        }
        Text(text, Modifier.padding(vertical = 20.dp))
        return
    }
    val left = next.countdown(now)
    val tomorrow = next.at.toLocalDate() > now.atZone(next.at.zone).toLocalDate()
    val at = formatTime(next.at.toLocalTime()) + if (tomorrow) " tomorrow" else ""
    Column(
        Modifier.padding(top = 20.dp, bottom = 16.dp)
            .semantics(mergeDescendants = true) { contentDescription = "${next.prayer.habit} in ${left.spoken()}, at $at" },
    ) {
        Column(Modifier.clearAndSetSemantics {}) {
            Text("${next.prayer.habit} in", style = AppTheme.type.heading)
            Text(left.countdown(), style = AppTheme.type.display)
        }
    }
}

@Composable
private fun Windows(
    state: HomeState,
    home: Dashboard,
    now: Instant,
    today: LocalDate,
    viewModel: HomeViewModel,
    openDay: (LocalDate) -> Unit,
) {
    val started = state.schedule?.latestStarted(now, today)
    PrayerWindows(
        home.spiritual, state.schedule?.day(today), first = started,
        onSelect = { id, status -> viewModel.setPrayer(today, id, status) },
        Modifier.padding(horizontal = 12.dp),
    )
    if (state.schedule != null && started == null) BandLink("Still to log yesterday's Isha?") { openDay(today.minusDays(1)) }
}

@Composable
private fun Content(state: HomeState, home: Dashboard, now: Instant, viewModel: HomeViewModel) {
    val savedAt = state.savedAt
    Column(
        Modifier.fillMaxWidth().padding(horizontal = Space.margin).padding(top = 24.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(Space.group),
    ) {
        if (state.error != null && savedAt != null) {
            SavedNote((if (state.error.isOffline) "Offline. " else "Couldn't refresh. ") + "Last updated ${savedAt.savedLabel(now)}")
        }
        val day = now.atZone(APP_ZONE).toLocalDate().let { state.schedule?.day(it) }
        NextToday(home.timetable, day, now.atZone(day?.zone ?: APP_ZONE).toLocalTime().minuteOfDay)
        if (home.tasks.isNotEmpty()) TodaysTasks(home.tasks, viewModel::setTask)
        home.topGoal?.let { TopGoal(it) }
        SpentThisMonth(home.spending)
        Quote()
    }
}
