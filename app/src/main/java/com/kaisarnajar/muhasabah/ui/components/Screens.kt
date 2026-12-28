package com.kaisarnajar.muhasabah.ui.components

import android.app.Activity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.windowInsetsTopHeight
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
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.kaisarnajar.muhasabah.ui.Loaded
import com.kaisarnajar.muhasabah.ui.LocalContainer
import com.kaisarnajar.muhasabah.ui.savedLabel
import com.kaisarnajar.muhasabah.ui.theme.AppTheme
import com.kaisarnajar.muhasabah.ui.theme.Space
import com.kaisarnajar.muhasabah.ui.theme.TreeColors
import com.kaisarnajar.muhasabah.ui.theme.isLargeText

/** The head of a screen: the title and what narrows the page, with a twig in the corner where nothing else is. */
@Composable
fun Band(modifier: Modifier = Modifier, sprig: Boolean = false, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier.fillMaxWidth().statusBarsPadding().then(if (sprig && !isLargeText()) Modifier.sprig() else Modifier).padding(bottom = 10.dp),
        content = content,
    )
}

private val SPRIG_LEAVES = listOf(
    Triple(40f, 150f, -40f), Triple(66f, 104f, 30f), Triple(92f, 112f, -35f), Triple(112f, 66f, 28f),
    Triple(142f, 78f, -30f), Triple(158f, 34f, 25f), Triple(190f, 50f, -25f), Triple(204f, 14f, 15f),
)

/** The twig of the website, drawn 240 wide and scaled. */
private fun Modifier.sprig() = drawBehind {
    val unit = 60.dp.toPx() / 180
    translate(size.width - 248 * unit) {
        scale(unit, Offset.Zero) {
            val stem = Path().apply { moveTo(10f, 178f); cubicTo(60f, 130f, 120f, 90f, 226f, 6f) }
            drawPath(stem, TreeColors.bark, style = Stroke(5f, cap = StrokeCap.Round))
            SPRIG_LEAVES.forEachIndexed { i, (x, y, turn) ->
                rotate(turn, Offset(x, y)) { drawOval(TreeColors.leaves[i % 3], Offset(x - 25, y - 12), Size(50f, 24f)) }
            }
            drawCircle(TreeColors.blossom, 11f, Offset(126f, 90f))
            drawCircle(Color.White, 4f, Offset(126f, 90f))
        }
    }
}

/** A part of the page in the deep green, with light words. */
@Composable
fun Deep(modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) =
    CompositionLocalProvider(LocalContentColor provides AppTheme.colors.onDeep) {
        Box(modifier.background(AppTheme.colors.deep), content = content)
    }

/** For a screen that begins in the deep green: the clock and signs at the top stay light, also when it is scrolled. */
@Composable
fun DeepStatusBar() {
    val colors = AppTheme.colors
    val view = LocalView.current
    DisposableEffect(view, colors) {
        val bars = (view.context as? Activity)?.window?.let { WindowCompat.getInsetsController(it, view) }
        bars?.isAppearanceLightStatusBars = false
        onDispose { bars?.isAppearanceLightStatusBars = !colors.isDark }
    }
    Spacer(Modifier.fillMaxWidth().windowInsetsTopHeight(WindowInsets.statusBars).background(colors.deep))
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
    actions: (@Composable RowScope.() -> Unit)? = null,
    add: Pair<String, () -> Unit>? = null,
    top: @Composable () -> Unit = {},
    listState: LazyListState = rememberLazyListState(),
    spacing: Dp = 0.dp,
    content: LazyListScope.(T) -> Unit,
) {
    val clock = LocalContainer.current.clock
    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().imePadding()) {
            Band(sprig = actions == null) {
                TopBar(title, onBack, actions ?: {})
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
