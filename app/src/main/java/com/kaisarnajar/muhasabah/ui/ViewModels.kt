package com.kaisarnajar.muhasabah.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.kaisarnajar.muhasabah.AppContainer
import com.kaisarnajar.muhasabah.domain.AppClock
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import java.time.Instant

val LocalContainer = staticCompositionLocalOf<AppContainer> { error("No AppContainer") }

/** `viewModel(factory = factoryOf { MyViewModel(it.home) })` */
@Composable
inline fun <reified VM : ViewModel> factoryOf(crossinline create: (AppContainer) -> VM): ViewModelProvider.Factory {
    val container = LocalContainer.current
    return viewModelFactory { initializer { create(container) } }
}

/** The time, ticking every second while the screen is visible. */
@Composable
fun rememberNow(clock: AppClock): State<Instant> {
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    return produceState(clock.now(), clock, lifecycle) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                value = clock.now()
                delay(1000 - value.toEpochMilli() % 1000)
            }
        }
    }
}

/** Runs [action] for each event, only while the screen is visible. */
@Composable
fun <T> OnEvent(events: Flow<T>, action: suspend (T) -> Unit) {
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val current by rememberUpdatedState(action)
    LaunchedEffect(events, lifecycle) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) { events.collect { current(it) } }
    }
}

/** Runs [action] each time the screen comes to the front. */
@Composable
fun OnVisible(action: suspend () -> Unit) {
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val current by rememberUpdatedState(action)
    LaunchedEffect(lifecycle) { lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) { current() } }
}
