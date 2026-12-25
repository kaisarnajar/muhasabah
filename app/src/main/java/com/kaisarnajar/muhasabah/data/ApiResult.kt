package com.kaisarnajar.muhasabah.data

import android.util.Log
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.SerializationException
import retrofit2.HttpException
import java.io.IOException

/** The outcome of an API call, with a message ready to show on failure. */
sealed interface ApiResult<out T> {
    data class Ok<T>(val value: T) : ApiResult<T>
    data class Err(
        val message: String,
        val status: Int? = null,
        val fields: Map<String, String> = emptyMap(),
        val isOffline: Boolean = false,
    ) : ApiResult<Nothing>
}

const val OFFLINE_MESSAGE = "Can't reach the server. Check your connection and try again."

/** Runs [block], turning HTTP and network failures into [ApiResult.Err] with the server's message. */
suspend fun <T> apiCall(block: suspend () -> T): ApiResult<T> = try {
    ApiResult.Ok(block())
} catch (e: CancellationException) {
    throw e
} catch (e: HttpException) {
    val error = runCatching {
        AppJson.decodeFromString<ErrorBody>(e.response()?.errorBody()?.string().orEmpty()).error
    }.getOrNull()
    val message = error?.message ?: when (e.code()) {
        401 -> "Please sign in again."
        404 -> "This isn't available. It may have been deleted, or the server needs an update."
        in 500..599 -> "The server had a problem. Please try again."
        else -> "Something went wrong (${e.code()})."
    }
    ApiResult.Err(message, e.code(), error?.fields.orEmpty())
} catch (e: SerializationException) {
    logFailure(e)
    ApiResult.Err("The server's answer wasn't what this app expects. One of them may need an update.")
} catch (e: IOException) {
    ApiResult.Err(OFFLINE_MESSAGE, isOffline = true)
} catch (e: Exception) {
    logFailure(e)
    ApiResult.Err("Something went wrong. Please try again.")
}

/** Only the kind of failure: messages can quote personal content. */
private fun logFailure(e: Exception) {
    Log.w("ApiCall", e.javaClass.name)
}
