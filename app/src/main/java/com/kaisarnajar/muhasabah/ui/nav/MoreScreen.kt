package com.kaisarnajar.muhasabah.ui.nav

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.Notes
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.kaisarnajar.muhasabah.ui.components.Band
import com.kaisarnajar.muhasabah.ui.components.Kicker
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
        Column(Modifier.verticalScroll(rememberScrollState()).padding(bottom = Space.group)) {
            places.forEach { (title, group) ->
                Kicker(title, Modifier.padding(start = Space.margin, top = 24.dp, bottom = 6.dp).semantics { heading() })
                group.forEach { PlaceRow(it) { navigator.open(it.route) } }
            }
        }
    }
}

@Composable
private fun PlaceRow(place: Place, onClick: () -> Unit) {
    val colors = AppTheme.colors
    Row(
        Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onClick).heightIn(min = 52.dp).padding(horizontal = Space.margin, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(place.icon, null, tint = colors.accent)
        Text(place.label, Modifier.weight(1f))
        Icon(Icons.AutoMirrored.Rounded.ArrowForward, null, Modifier.size(18.dp), tint = colors.quietText)
    }
}
