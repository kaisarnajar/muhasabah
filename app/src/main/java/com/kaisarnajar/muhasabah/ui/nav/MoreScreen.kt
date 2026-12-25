package com.kaisarnajar.muhasabah.ui.nav

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.automirrored.rounded.StickyNote2
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kaisarnajar.muhasabah.ui.LocalContainer
import com.kaisarnajar.muhasabah.ui.components.GroupTitle
import com.kaisarnajar.muhasabah.ui.components.ItemRow
import com.kaisarnajar.muhasabah.ui.components.Panel
import com.kaisarnajar.muhasabah.ui.components.QuietText
import com.kaisarnajar.muhasabah.ui.components.TopBar
import com.kaisarnajar.muhasabah.ui.theme.AppTheme
import com.kaisarnajar.muhasabah.ui.theme.Space

private class Place(val label: String, val icon: ImageVector, val route: Any)

private val places = listOf(
    "Plan" to listOf(
        Place("Timetable", Icons.Rounded.Schedule, TimetableRoute),
        Place("Goals", Icons.Rounded.Flag, GoalsRoute),
        Place("Focus timer", Icons.Rounded.HourglassTop, FocusRoute),
    ),
    "Write and keep" to listOf(
        Place("Journal", Icons.Rounded.EditNote, JournalRoute),
        Place("Notes", Icons.AutoMirrored.Rounded.StickyNote2, NotesRoute),
        Place("Books", Icons.AutoMirrored.Rounded.MenuBook, BooksRoute),
        Place("Documents", Icons.Rounded.Description, DocumentsRoute),
    ),
    "Health" to listOf(
        Place("Fitness", Icons.Rounded.FitnessCenter, FitnessRoute),
        Place("Recovery", Icons.Rounded.Spa, RecoveryRoute),
    ),
)

@Composable
fun MoreScreen() {
    val navigator = LocalNavigator.current
    val session by LocalContainer.current.session.session.collectAsStateWithLifecycle()
    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        TopBar("More")
        Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = Space.margin).padding(bottom = Space.group)) {
            Panel(onClick = { navigator.open(SettingsRoute) }) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(session?.user?.name.orEmpty(), style = AppTheme.type.heading)
                        QuietText("Profile, prayer times, reminders and privacy")
                    }
                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = AppTheme.colors.quietText)
                }
            }
            places.forEach { (title, group) ->
                GroupTitle(title)
                group.forEach { place ->
                    ItemRow(place.label, onClick = { navigator.open(place.route) }, leading = { Icon(place.icon, null, tint = AppTheme.colors.goldText) }) {
                        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, Modifier.padding(end = 4.dp), tint = AppTheme.colors.quietText)
                    }
                }
            }
        }
    }
}
