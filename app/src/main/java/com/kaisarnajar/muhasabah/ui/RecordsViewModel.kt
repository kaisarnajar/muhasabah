package com.kaisarnajar.muhasabah.ui

import androidx.compose.runtime.Composable
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kaisarnajar.muhasabah.data.ApiResult
import com.kaisarnajar.muhasabah.data.cache.CachedResource
import com.kaisarnajar.muhasabah.data.repo.Records
import com.kaisarnajar.muhasabah.data.Record
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Instant

/** What a screen knows about a part of the API. [value] is null until something was ever loaded. */
data class Loaded<T>(
    val value: T? = null,
    val savedAt: Instant? = null,
    val refreshing: Boolean = false,
    val error: ApiResult.Err? = null,
)

/** Shows a cached part of the API and keeps it fresh. */
class ResourceViewModel<T : Any>(private val resource: CachedResource<T>) : AppViewModel() {
    private val refreshing = MutableStateFlow(false)
    private val error = MutableStateFlow<ApiResult.Err?>(null)

    val state = combine(resource.data, refreshing, error) { cached, busy, failure ->
        Loaded(cached?.value, cached?.savedAt, busy, failure)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), Loaded())

    fun refresh() {
        if (refreshing.value) return
        refreshing.value = true
        viewModelScope.launch {
            error.value = resource.refresh() as? ApiResult.Err
            refreshing.value = false
        }
    }

    /** A quick change: failures show at the bottom with Retry. */
    fun change(block: suspend () -> ApiResult<*>) = attempt(block)

    fun say(text: String) = notify(Notice(text))
}

@Composable
fun <T : Any> resourceViewModel(key: String, pick: (com.kaisarnajar.muhasabah.AppContainer) -> CachedResource<T>): ResourceViewModel<T> =
    viewModel(key = key, factory = factoryOf { ResourceViewModel(pick(it)) })

@Composable
fun <T : Record> recordsViewModel(records: Records<T>): ResourceViewModel<List<T>> =
    resourceViewModel(records.path) { records.list }
