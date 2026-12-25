package com.kaisarnajar.muhasabah.ui

import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kaisarnajar.muhasabah.data.ApiResult
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch

/** A short message at the bottom of the screen, with a way to try again when something failed. */
class Notice(val text: String, val retry: (() -> Unit)? = null)

abstract class AppViewModel : ViewModel() {
    private val _notices = Channel<Notice>(Channel.BUFFERED)
    val notices = _notices.receiveAsFlow()

    protected fun notify(notice: Notice) {
        _notices.trySend(notice)
    }

    /** Runs a quick change. When it fails, says so and offers to try again. */
    protected fun attempt(change: suspend () -> ApiResult<*>) {
        viewModelScope.launch {
            val result = change()
            if (result is ApiResult.Err) notify(Notice(result.message) { attempt(change) })
        }
    }
}

val LocalSnackbar = staticCompositionLocalOf<SnackbarHostState> { error("No SnackbarHostState") }

@Composable
fun Notices(viewModel: AppViewModel) {
    val snackbar = LocalSnackbar.current
    OnEvent(viewModel.notices) { notice ->
        val answer = snackbar.showSnackbar(
            notice.text,
            actionLabel = if (notice.retry != null) "Retry" else null,
            duration = if (notice.retry != null) SnackbarDuration.Long else SnackbarDuration.Short,
        )
        if (answer == SnackbarResult.ActionPerformed) notice.retry?.invoke()
    }
}
