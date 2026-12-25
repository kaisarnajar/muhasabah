package com.kaisarnajar.muhasabah.data.repo

import com.kaisarnajar.muhasabah.data.ApiResult
import com.kaisarnajar.muhasabah.data.AppJson
import com.kaisarnajar.muhasabah.data.Items
import com.kaisarnajar.muhasabah.data.MuhasabahApi
import com.kaisarnajar.muhasabah.data.Page
import com.kaisarnajar.muhasabah.data.Record
import com.kaisarnajar.muhasabah.data.apiCall
import com.kaisarnajar.muhasabah.data.cache.CachedResource
import com.kaisarnajar.muhasabah.data.cache.fetchAll
import kotlinx.serialization.KSerializer
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

/** A request body. Dates and amounts go as text, as the API wants them. */
fun body(vararg fields: Pair<String, Any?>) = JsonObject(
    fields.associate { (name, value) ->
        name to when (value) {
            null -> JsonNull
            is JsonElement -> value
            is Boolean -> JsonPrimitive(value)
            is Int -> JsonPrimitive(value)
            is Double -> JsonPrimitive(value)
            else -> JsonPrimitive(value.toString())
        }
    },
)

/** One of the account's lists: saved on the phone to read, and changed on the server. */
class Records<T : Record>(
    private val api: MuhasabahApi,
    val path: String,
    private val serializer: KSerializer<T>,
    resources: Resources,
    paged: Boolean = true,
    /** How the server sorts the list, so a new record lands in its place. Null puts it at the end. */
    private val order: Comparator<T>? = null,
    private val onChange: () -> Unit = {},
) {
    val list: CachedResource<List<T>> = resources.create("list/$path", ListSerializer(serializer)) {
        if (paged) {
            fetchAll { page, size ->
                val answer = api.read(path, mapOf("page" to "$page", "pageSize" to "$size"))
                AppJson.decodeFromJsonElement(Page.serializer(serializer), answer)
            }
        } else {
            AppJson.decodeFromJsonElement(Items.serializer(serializer), api.read(path)).items
        }
    }

    suspend fun create(body: JsonObject): ApiResult<T> = save { api.create(path, body) }
    suspend fun replace(id: Int, body: JsonObject): ApiResult<T> = save { api.replace("$path/$id", body) }
    suspend fun change(id: Int, body: JsonObject): ApiResult<T> = save { api.change("$path/$id", body) }

    /** Shows [change] at once, and takes it back when the server doesn't accept it. */
    suspend fun changeNow(id: Int, change: (T) -> T, send: suspend (MuhasabahApi) -> JsonElement): ApiResult<T> {
        val before = list.get()?.find { it.id == id }
        list.update { items -> items.map { if (it.id == id) change(it) else it } }
        val result = save { send(api) }
        if (result is ApiResult.Err && before != null) list.update { items -> items.map { if (it.id == id) before else it } }
        return result
    }

    suspend fun changeNow(id: Int, body: JsonObject, change: (T) -> T): ApiResult<T> =
        changeNow(id, change) { it.change("$path/$id", body) }

    suspend fun delete(id: Int): ApiResult<Unit> {
        val result = apiCall { api.remove("$path/$id") }
        // Already gone on the server is what was asked for.
        if (result is ApiResult.Ok || (result as? ApiResult.Err)?.status == 404) {
            list.update { items -> items.filterNot { it.id == id } }
            onChange()
            return ApiResult.Ok(Unit)
        }
        return result
    }

    /** For changes that go through another address and are easiest to read back. */
    suspend fun changeAndReload(send: suspend (MuhasabahApi) -> Unit): ApiResult<Unit> {
        val result = apiCall { send(api) }
        if (result is ApiResult.Ok) {
            list.refresh()
            onChange()
        }
        return result
    }

    private suspend fun save(send: suspend () -> JsonElement): ApiResult<T> {
        val result = apiCall { AppJson.decodeFromJsonElement(serializer, send()) }
        if (result is ApiResult.Ok) {
            put(result.value)
            onChange()
        }
        return result
    }

    private suspend fun put(record: T) = list.update { items ->
        val all = if (items.any { it.id == record.id }) items.map { if (it.id == record.id) record else it } else items + record
        if (order == null) all else all.sortedWith(order)
    }
}
