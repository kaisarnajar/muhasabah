package com.kaisarnajar.muhasabah.ui.nav

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.kaisarnajar.muhasabah.ui.LocalContainer
import com.kaisarnajar.muhasabah.ui.components.QuietText
import com.kaisarnajar.muhasabah.ui.theme.AppTheme
import com.kaisarnajar.muhasabah.ui.theme.Space
import kotlinx.coroutines.launch

/** Stands in for a tab until its screens are built. Removed with the last of them. */
@Composable
fun ComingScreen(title: String, showSignOut: Boolean = false) {
    val container = LocalContainer.current
    Column(Modifier.statusBarsPadding().padding(Space.margin)) {
        Text(title, style = AppTheme.type.title)
        QuietText("This part is not built yet.")
        if (showSignOut) TextButton({ container.scope.launch { container.session.signOut() } }) { Text("Sign out") }
    }
}
