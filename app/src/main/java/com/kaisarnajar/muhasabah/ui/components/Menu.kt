package com.kaisarnajar.muhasabah.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.kaisarnajar.muhasabah.ui.theme.AppTheme
import com.kaisarnajar.muhasabah.ui.theme.Radius

class MenuItem(val label: String, val destructive: Boolean = false, val onClick: () -> Unit)

/** The three dots of one item. [about] tells TalkBack which one. */
@Composable
fun MoreMenu(about: String, vararg items: MenuItem?) {
    var open by remember { mutableStateOf(false) }
    Box {
        IconButton({ open = true }) { Icon(Icons.Rounded.MoreVert, "Options for $about", tint = AppTheme.colors.quietText) }
        DropdownMenu(open, { open = false }, shape = Radius.control, containerColor = AppTheme.colors.surface) {
            items.filterNotNull().forEach { item ->
                DropdownMenuItem(
                    { Text(item.label, color = if (item.destructive) AppTheme.colors.negative else AppTheme.colors.text) },
                    { open = false; item.onClick() },
                )
            }
        }
    }
}

/** One line of a list: a title, quiet details, and something at the end. */
@Composable
fun ItemRow(
    title: String,
    modifier: Modifier = Modifier,
    details: String? = null,
    onClick: (() -> Unit)? = null,
    maxLines: Int = 2,
    leading: @Composable (() -> Unit)? = null,
    trailing: @Composable () -> Unit = {},
) {
    Row(
        modifier.fillMaxWidth().clip(Radius.control)
            .then(if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier)
            .heightIn(min = 60.dp).padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        leading?.invoke()
        Column(Modifier.weight(1f)) {
            Text(title, maxLines = maxLines, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
            if (!details.isNullOrBlank()) QuietText(details)
        }
        trailing()
    }
}

/** A quiet heading between groups of a list, such as a day. */
@Composable
fun GroupTitle(text: String, modifier: Modifier = Modifier, trailing: String? = null) {
    Row(modifier.fillMaxWidth().padding(top = 24.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(text, Modifier.weight(1f).semantics { heading() }, style = AppTheme.type.label, color = AppTheme.colors.goldText)
        if (trailing != null) QuietText(trailing)
    }
}

@Composable
fun SwitchRow(title: String, on: Boolean, modifier: Modifier = Modifier, details: String? = null, enabled: Boolean = true, onChange: (Boolean) -> Unit) {
    val colors = AppTheme.colors
    Row(
        modifier.fillMaxWidth().clip(Radius.control).toggleable(on, enabled, Role.Switch, onValueChange = onChange).heightIn(min = 56.dp).padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title)
            if (details != null) QuietText(details)
        }
        Switch(
            on, null, enabled = enabled,
            colors = SwitchDefaults.colors(
                checkedThumbColor = colors.onGold, checkedTrackColor = colors.gold, uncheckedThumbColor = colors.quietText,
                uncheckedTrackColor = colors.sunken, uncheckedBorderColor = colors.quietText.copy(alpha = 0.55f),
            ),
        )
    }
}
