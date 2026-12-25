package com.kaisarnajar.muhasabah.data

import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import java.net.HttpURLConnection.HTTP_UNAUTHORIZED
import java.util.concurrent.TimeUnit

/**
 * The API client. It adds the token to every request, and reports a rejected token to [onUnauthorized] together with
 * the token that was refused, so an old answer can't end a newer session.
 */
fun createApi(baseUrl: String, token: () -> String?, onUnauthorized: (String) -> Unit): MuhasabahApi {
    val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .addInterceptor { chain ->
            val sent = token() ?: return@addInterceptor chain.proceed(chain.request())
            val request = chain.request().newBuilder().header("Authorization", "Bearer $sent").build()
            chain.proceed(request).also { if (it.code == HTTP_UNAUTHORIZED) onUnauthorized(sent) }
        }
        .build()
    return Retrofit.Builder()
        .baseUrl("${baseUrl.trimEnd('/')}/api/v1/")
        .client(client)
        .addConverterFactory(AppJson.asConverterFactory("application/json".toMediaType()))
        .build()
        .create(MuhasabahApi::class.java)
}
