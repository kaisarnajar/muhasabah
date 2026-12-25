package com.kaisarnajar.muhasabah.data.cache

import com.kaisarnajar.muhasabah.data.ApiResult
import com.kaisarnajar.muhasabah.data.AppJson
import com.kaisarnajar.muhasabah.data.Page
import com.kaisarnajar.muhasabah.data.Session
import com.kaisarnajar.muhasabah.data.apiCall
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.serialization.KSerializer
import java.time.Instant

data class Cached<T>(val value: T, val savedAt: Instant)

/** One part of the API that is shown from the cache first and refreshed behind it. */
class CachedResource<T : Any>(
    private val key: String,
    private val serializer: KSerializer<T>,
    private val dao: CacheDao,
    private val session: StateFlow<Session?>,
    private val now: () -> Instant,
    private val fetch: suspend () -> T,
) {
    /** Null until something was saved. An entry this version of the app can't read counts as nothing. */
    val data: Flow<Cached<T>?> = dao.observe(key)
        .distinctUntilChanged()
        .map { entry -> entry?.let { decode(it.json)?.let { value -> Cached(value, Instant.ofEpochMilli(it.savedAt)) } } }
        .flowOn(Dispatchers.Default)

    suspend fun get(): T? = dao.get(key)?.let { decode(it.json) }

    suspend fun refresh(): ApiResult<T> {
        val userId = session.value?.user?.id
        val result = apiCall(fetch)
        // An answer that arrives after signing out belongs to nobody.
        if (result is ApiResult.Ok && userId != null && userId == session.value?.user?.id) save(result.value)
        return result
    }

    suspend fun save(value: T) =
        dao.put(CacheEntry(key, AppJson.encodeToString(serializer, value), now().toEpochMilli()))

    /** Changes what is shown right away. Does nothing when there is nothing saved. */
    suspend fun update(transform: (T) -> T) = dao.update(key) { json ->
        decode(json)?.let { AppJson.encodeToString(serializer, transform(it)) } ?: json
    }

    private fun decode(json: String): T? = runCatching { AppJson.decodeFromString(serializer, json) }.getOrNull()
}

private const val PAGE_SIZE = 200

/** Every page of a list, so search, filters and totals also work offline. */
suspend fun <T> fetchAll(page: suspend (page: Int, pageSize: Int) -> Page<T>): List<T> {
    val first = page(1, PAGE_SIZE)
    val items = first.items.toMutableList()
    var next = 2
    while (items.size < first.total) {
        val more = page(next++, PAGE_SIZE).items
        if (more.isEmpty()) break
        items += more
    }
    return items
}
