package com.kaisarnajar.muhasabah.ui.nav

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.Notes
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import com.kaisarnajar.muhasabah.ui.components.Band
import com.kaisarnajar.muhasabah.ui.components.GroupTitle
import com.kaisarnajar.muhasabah.ui.components.IconTile
import com.kaisarnajar.muhasabah.ui.components.ItemRow
import com.kaisarnajar.muhasabah.ui.components.TopBar
import com.kaisarnajar.muhasabah.ui.theme.AppTheme
import com.kaisarnajar.muhasabah.ui.theme.Space

private class Place(val label: String, val icon: ImageVector, val route: Any)

private val places = listOf(
    "Write" to listOf(Place("Journal", Icons.Rounded.EditNote, JournalRoute)),
    "Library" to listOf(
        Place("Notes", Icons.AutoMirrored.Rounded.Notes, NotesRoute), Place("Books", Icons.Rounded.AutoStories, BooksRoute),
        Place("Documents", Icons.Rounded.Folder, DocumentsRoute),
    ),
    "Body" to listOf(Place("Fitness", Icons.Rounded.FitnessCenter, FitnessRoute), Place("Recovery", Icons.Rounded.Spa, RecoveryRoute)),
    "Time" to listOf(Place("Focus timer", Icons.Rounded.Timer, FocusRoute)),
    "This app" to listOf(Place("Settings", Icons.Rounded.Settings, SettingsRoute)),
)

@Composable
fun MoreScreen() {
    val navigator = LocalNavigator.current
    Column(Modifier.fillMaxSize()) {
        Band { TopBar("More") }
        Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = Space.margin).padding(bottom = Space.group)) {
            places.forEach { (title, group) ->
                GroupTitle(title)
                group.forEach { place ->
                    ItemRow(place.label, onClick = { navigator.open(place.route) }, leading = { IconTile(place.icon) }) {
                        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = AppTheme.colors.quietText)
                    }
                }
            }
        }
    }
}
