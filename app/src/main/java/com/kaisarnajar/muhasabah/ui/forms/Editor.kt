package com.kaisarnajar.muhasabah.ui.forms

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import com.kaisarnajar.muhasabah.data.ApiResult
import com.kaisarnajar.muhasabah.ui.LocalContainer
import com.kaisarnajar.muhasabah.ui.components.Band
import com.kaisarnajar.muhasabah.ui.components.LocalTries
import com.kaisarnajar.muhasabah.ui.components.PrimaryButton
import com.kaisarnajar.muhasabah.ui.theme.AppTheme
import com.kaisarnajar.muhasabah.ui.theme.Space
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/** The state of one save. It runs in the app's scope, so leaving the screen can't cut it off halfway. */
@Stable
class Saver(private val scope: CoroutineScope) {
    var busy by mutableStateOf(false)
        private set
    var error by mutableStateOf<ApiResult.Err?>(null)
        private set

    /** Counts the tries, so a field knows whether it was edited since the last one. */
    var tries by mutableIntStateOf(0)
        private set

    /** What is wrong with one field, from the app or the server. */
    fun problem(field: String): String? = error?.fields?.get(field)

    fun reject(vararg problems: Pair<String, String>) {
        tries++
        error = ApiResult.Err("Please check the highlighted fields.", fields = problems.toMap())
    }

    fun save(onDone: () -> Unit, send: suspend () -> ApiResult<*>) {
        if (busy) return
        busy = true
        tries++
        error = null
        scope.launch(Dispatchers.Main) {
            val result = send()
            busy = false
            if (result is ApiResult.Err) error = result else onDone()
        }
    }
}

@Composable
fun rememberSaver(): Saver {
    val scope = LocalContainer.current.scope
    return remember { Saver(scope) }
}

/**
 * A full screen form. What was typed stays until the server has it: a failed save keeps the form open and says why,
 * and closing with changes asks first.
 */
@Composable
fun Editor(
    title: String,
    saver: Saver,
    changed: Boolean,
    onSave: () -> Unit,
    onClose: () -> Unit,
    saveLabel: String = "Save",
    actions: @Composable () -> Unit = {},
    content: @Composable ColumnScope.() -> Unit,
) {
    var asking by remember { mutableStateOf(false) }
    val close = { if (!saver.busy) if (changed) asking = true else onClose() }
    Dialog(close, DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        val colors = AppTheme.colors
        val window = (LocalView.current.parent as? DialogWindowProvider)?.window
        SideEffect {
            window?.let { WindowCompat.getInsetsController(it, it.decorView).isAppearanceLightStatusBars = false }
        }
        BackHandler { close() }
        Column(Modifier.fillMaxSize().background(colors.background).navigationBarsPadding().imePadding()) {
            Band {
                Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp).padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(close) { Icon(Icons.Rounded.Close, "Close") }
                    Text(title, Modifier.weight(1f).padding(horizontal = 4.dp).semantics { heading() }, style = AppTheme.type.title)
                    actions()
                }
            }
            CompositionLocalProvider(LocalTries provides saver.tries) { Column(
                Modifier.weight(1f).verticalScroll(rememberScrollState()).widthIn(max = 640.dp).padding(horizontal = Space.margin)
                    .padding(top = 18.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                content = content,
            ) }
            Column(Modifier.widthIn(max = 640.dp).padding(horizontal = Space.margin, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                saver.error?.let {
                    Text(
                        it.message, Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                        color = colors.negative, style = AppTheme.type.label,
                    )
                }
                PrimaryButton(
                    when {
                        saver.busy -> "Saving"
                        saver.error?.fields?.isEmpty() == true -> "Try again"
                        else -> saveLabel
                    },
                    onSave, Modifier.fillMaxWidth(), busy = saver.busy,
                )
            }
        }
        if (asking) {
            Confirm("Discard your changes?", "What you typed here has not been saved.", "Discard", { asking = false }, onClose)
        }
    }
}

/** Asks before something that can't be undone. [text] says what else is lost. */
@Composable
fun Confirm(title: String, text: String, action: String, onClose: () -> Unit, onConfirm: () -> Unit) = AlertDialog(
    onDismissRequest = onClose,
    title = { Text(title, style = AppTheme.type.title) },
    text = { Text(text, color = AppTheme.colors.quietText) },
    confirmButton = {
        TextButton({ onClose(); onConfirm() }) { Text(action, color = AppTheme.colors.negative) }
    },
    dismissButton = { TextButton(onClose) { Text("Cancel") } },
    containerColor = AppTheme.colors.surface,
)
