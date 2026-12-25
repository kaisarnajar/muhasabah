package com.kaisarnajar.muhasabah.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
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
import com.kaisarnajar.muhasabah.domain.toHijri
import com.kaisarnajar.muhasabah.ui.LocalContainer
import com.kaisarnajar.muhasabah.ui.Notices
import com.kaisarnajar.muhasabah.ui.OnVisible
import com.kaisarnajar.muhasabah.ui.StatusBarOverSky
import com.kaisarnajar.muhasabah.ui.components.LoadingBlocks
import com.kaisarnajar.muhasabah.ui.components.Message
import com.kaisarnajar.muhasabah.ui.components.SavedNote
import com.kaisarnajar.muhasabah.ui.countdown
import com.kaisarnajar.muhasabah.ui.factoryOf
import com.kaisarnajar.muhasabah.ui.long
import com.kaisarnajar.muhasabah.ui.rememberNow
import com.kaisarnajar.muhasabah.ui.savedLabel
import com.kaisarnajar.muhasabah.ui.sky.DayShape
import com.kaisarnajar.muhasabah.ui.sky.Sky
import com.kaisarnajar.muhasabah.ui.sky.SkyText
import com.kaisarnajar.muhasabah.ui.spoken
import com.kaisarnajar.muhasabah.ui.theme.AppTheme
import com.kaisarnajar.muhasabah.ui.theme.Radius
import com.kaisarnajar.muhasabah.ui.theme.Space
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

@Composable
fun HomeScreen(
    openDay: (LocalDate?) -> Unit,
    openMore: () -> Unit,
    viewModel: HomeViewModel = viewModel(factory = factoryOf { HomeViewModel(it.home) }),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val clock = LocalContainer.current.clock
    val nowState = rememberNow(clock)
    val today by remember { derivedStateOf { nowState.value.appDate() } }
    val scroll = rememberScrollState()
    val headerEnd = with(LocalDensity.current) { 300.dp.roundToPx() }
    val overSky by remember { derivedStateOf { scroll.value < headerEnd } }

    Notices(viewModel)
    StatusBarOverSky(overSky)
    OnVisible { viewModel.refresh() }
    // A new day begins while the app is open.
    LaunchedEffect(today) { if (state.home?.date?.let { it != today } == true) viewModel.refresh() }

    PullToRefreshBox(state.refreshing && state.home != null, viewModel::refresh, Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().verticalScroll(scroll)) {
            SkyHeader(nowState.value, today, state.schedule, state.home, openMore)
            val home = state.home
            when {
                home != null -> HomeContent(state, home, nowState.value, today, viewModel, openDay)
                state.error != null -> Message(
                    Icons.Rounded.CloudOff, "Your day couldn't be loaded", state.error!!.message,
                    action = "Try again", onAction = viewModel::refresh,
                )
                else -> LoadingBlocks()
            }
        }
        if (state.home != null) QuickAdd(Modifier.align(Alignment.BottomEnd).padding(20.dp))
        if (!overSky) Box(Modifier.fillMaxWidth().background(AppTheme.colors.background).statusBarsPadding())
    }
}

@Composable
private fun SkyHeader(now: Instant, today: LocalDate, schedule: PrayerSchedule?, home: Dashboard?, openMore: () -> Unit) {
    val next = schedule?.next(now)
    val zone: ZoneId = next?.at?.zone ?: APP_ZONE
    val local = now.atZone(zone)
    val shape = remember(schedule, local.toLocalDate()) { schedule?.day(local.toLocalDate())?.let(DayShape::of) ?: DayShape.Default }
    val minute = local.toLocalTime().toSecondOfDay() / 60f
    val hijri = remember(today, home?.user?.settings?.hijriOffset) { today.toHijri(home?.user?.settings?.hijriOffset ?: 0) }

    // Drawn once a minute: the light changes far slower than the countdown.
    val skyMinute = minute.toInt().toFloat()
    Box(Modifier.fillMaxWidth()) {
        Sky(skyMinute, shape, Modifier.matchParentSize())
        Column(Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = Space.margin)) {
            Row(Modifier.fillMaxWidth().padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(today.long(), color = SkyText, style = AppTheme.type.heading)
                    Text(hijri.toString(), color = SkyText, style = AppTheme.type.label)
                }
                Box(
                    Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable(role = Role.Button, onClick = openMore)
                        .semantics { contentDescription = "Profile and more" },
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        Modifier.size(38.dp).clip(CircleShape).background(SkyText.copy(alpha = 0.14f))
                            .border(1.dp, SkyText.copy(alpha = 0.4f), CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            home?.user?.name?.trim()?.take(1)?.uppercase().orEmpty(), Modifier.clearAndSetSemantics {},
                            color = SkyText, style = AppTheme.type.label,
                        )
                    }
                }
            }
            Spacer(Modifier.height(28.dp))
            if (next != null) {
                val left = next.countdown(now)
                val tomorrow = next.at.toLocalDate() > local.toLocalDate()
                val at = formatTime(next.at.toLocalTime()) + if (tomorrow) " tomorrow" else ""
                Column(Modifier.semantics(mergeDescendants = true) { contentDescription = "${next.prayer.habit} in ${left.spoken()}, at $at" }) {
                    Column(Modifier.clearAndSetSemantics {}) {
                        Text("${next.prayer.habit} in", color = SkyText, style = AppTheme.type.heading)
                        Text(left.countdown(), color = SkyText, style = AppTheme.type.display)
                        Text("at $at", color = SkyText, style = AppTheme.type.body)
                    }
                }
            } else {
                Text(formatTime(local.toLocalTime()), color = SkyText, style = AppTheme.type.display)
                if (home != null) {
                    Text(
                        if (home.user.settings.latitude == null) "Set your location to see prayer times." else "Prayer times aren't available right now.",
                        color = SkyText, style = AppTheme.type.body,
                    )
                }
            }
            Spacer(Modifier.height(176.dp))
        }
        Box(
            Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(28.dp).clip(Radius.sheet)
                .background(AppTheme.colors.background),
        )
    }
}

@Composable
private fun HomeContent(
    state: HomeState,
    home: Dashboard,
    now: Instant,
    today: LocalDate,
    viewModel: HomeViewModel,
    openDay: (LocalDate?) -> Unit,
) {
    val savedAt = state.savedAt
    Column(
        Modifier.fillMaxWidth().padding(horizontal = Space.margin).padding(bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(Space.group),
    ) {
        if (state.error != null && savedAt != null) {
            SavedNote((if (state.error.isOffline) "Offline. " else "Couldn't refresh. ") + "Last updated ${savedAt.savedLabel(now)}")
        }
        if (home.date == today) {
            PrayerSection(
                home.spiritual, state.schedule, now, today,
                onSelect = { id, status -> viewModel.setPrayer(today, id, status) },
                openDay = openDay,
            )
        }
        val day = state.schedule?.day(today)
        val minute = now.atZone(day?.zone ?: APP_ZONE).toLocalTime().let { it.hour * 60 + it.minute }
        NowSection(home.timetable, day, minute)
        TaskSection(home.tasks, viewModel::setTask)
        MoneySection(home.spending, home.ledger)
        GoalAndRecovery(home.topGoal, home.recovery, today)
        if (home.trackers.isNotEmpty()) TrackerSection(home.trackers, today) { viewModel.setTrackerDone(it, today) }
        if (home.upcomingIslamicEvents.isNotEmpty()) EventSection(home.upcomingIslamicEvents)
        Quote()
    }
}
