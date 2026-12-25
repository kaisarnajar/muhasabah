package com.kaisarnajar.muhasabah.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.kaisarnajar.muhasabah.ui.Loaded
import com.kaisarnajar.muhasabah.ui.LocalContainer
import com.kaisarnajar.muhasabah.ui.savedLabel
import com.kaisarnajar.muhasabah.ui.theme.AppTheme
import com.kaisarnajar.muhasabah.ui.theme.Space

/** The head of a screen: a piece of the wall, with the title and what narrows the page. */
@Composable
fun Band(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    val colors = AppTheme.colors
    Column(
        modifier.fillMaxWidth().background(Brush.verticalGradient(listOf(colors.wall, colors.wallDeep))).statusBarsPadding().padding(bottom = 10.dp),
        content = content,
    )
}

@Composable
fun TopBar(title: String, onBack: (() -> Unit)? = null, actions: @Composable RowScope.() -> Unit = {}) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 64.dp).padding(start = if (onBack == null) Space.margin else 8.dp, end = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (onBack != null) IconButton(onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back") }
        Text(title, Modifier.weight(1f).padding(start = if (onBack == null) 0.dp else 4.dp, end = 4.dp).semantics { heading() }, style = AppTheme.type.title)
        actions()
    }
}

@Composable
fun AddButton(label: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    FloatingActionButton(
        onClick, modifier, shape = CircleShape,
        containerColor = AppTheme.colors.accent, contentColor = AppTheme.colors.onAccent,
    ) { Icon(Icons.Rounded.Add, label) }
}

/**
 * A page of the app: a title, and a list below it that shows what is saved, refreshes when pulled, and says so when
 * it is loading, offline or couldn't be loaded.
 */
@Composable
fun <T> Page(
    title: String,
    loaded: Loaded<T>,
    onRefresh: () -> Unit,
    onBack: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
    add: Pair<String, () -> Unit>? = null,
    top: @Composable () -> Unit = {},
    listState: LazyListState = rememberLazyListState(),
    spacing: Dp = 0.dp,
    content: LazyListScope.(T) -> Unit,
) {
    val clock = LocalContainer.current.clock
    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().imePadding()) {
            Band {
                TopBar(title, onBack, actions)
                top()
            }
            PullToRefreshBox(loaded.refreshing && loaded.value != null, onRefresh, Modifier.fillMaxSize()) {
                LazyColumn(
                    Modifier.fillMaxSize(), listState,
                    contentPadding = PaddingValues(start = Space.margin, end = Space.margin, top = 8.dp, bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(spacing),
                ) {
                    val value = loaded.value
                    val error = loaded.error
                    if (value != null && error != null && loaded.savedAt != null) {
                        item("saved") {
                            SavedNote(
                                (if (error.isOffline) "Offline. " else "Couldn't refresh. ") +
                                    "Last updated ${loaded.savedAt.savedLabel(clock.now())}",
                                Modifier.padding(bottom = 12.dp),
                            )
                        }
                    }
                    when {
                        value != null -> content(value)
                        error != null -> item("error") {
                            Message(Icons.Rounded.CloudOff, "Couldn't load this", error.message, action = "Try again", onAction = onRefresh)
                        }
                        else -> item("loading") { LoadingBlocks() }
                    }
                }
            }
        }
        if (add != null) AddButton(add.first, add.second, Modifier.align(Alignment.BottomEnd).padding(20.dp))
    }
}
