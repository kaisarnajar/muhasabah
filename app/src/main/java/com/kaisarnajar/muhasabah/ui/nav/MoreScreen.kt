package com.kaisarnajar.muhasabah.ui.nav

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.kaisarnajar.muhasabah.ui.components.Band
import com.kaisarnajar.muhasabah.ui.components.GroupTitle
import com.kaisarnajar.muhasabah.ui.components.ItemRow
import com.kaisarnajar.muhasabah.ui.components.TopBar
import com.kaisarnajar.muhasabah.ui.theme.AppTheme
import com.kaisarnajar.muhasabah.ui.theme.Space

private val places = listOf(
    "Write and plan" to listOf("Journal" to JournalRoute, "Goals" to GoalsRoute),
    "Library" to listOf("Notes" to NotesRoute, "Books" to BooksRoute, "Documents" to DocumentsRoute),
    "Body" to listOf("Fitness" to FitnessRoute, "Recovery" to RecoveryRoute),
    "Time" to listOf("Timetable" to TimetableRoute, "Focus timer" to FocusRoute),
    "This app" to listOf("Settings" to SettingsRoute),
)

@Composable
fun MoreScreen() {
    val navigator = LocalNavigator.current
    Column(Modifier.fillMaxSize()) {
        Band(sprig = true) { TopBar("More") }
        Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = Space.margin).padding(bottom = Space.group)) {
            places.forEach { (title, group) ->
                GroupTitle(title)
                group.forEach { (label, route) ->
                    ItemRow(label, onClick = { navigator.open(route) }) {
                        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = AppTheme.colors.quietText)
                    }
                }
            }
        }
    }
}
