package com.kaisarnajar.muhasabah.data

import android.content.res.AssetManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.DeserializationStrategy
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer

@Serializable
data class Zikr(
    val id: Int,
    val title: String,
    val arabic: String,
    val transliteration: String,
    val translation: String,
    val reference: String? = null,
    val benefit: String? = null,
)

@Serializable
data class Azkaar(val sleeping: List<Zikr>, val morningEvening: List<Zikr>)

@Serializable
data class IslamicEvent(
    val id: String,
    val monthNum: Int,
    val monthName: String,
    val dayStart: Int,
    val dayEnd: Int? = null,
    val dayLabel: String,
    val title: String,
    val description: String,
    val category: String,
    val notes: String? = null,
)

@Serializable
data class IslamicMonth(val monthNum: Int, val name: String, val isSacred: Boolean, val overview: String)

@Serializable
data class IslamicCalendar(val events: List<IslamicEvent>, val months: List<IslamicMonth>)

@Serializable
data class Surah(val number: Int, val englishName: String, val numberOfAyahs: Int)

/** Texts written by a script from the website's own files. Never edit them by hand. */
class StaticContent(private val assets: AssetManager) {
    suspend fun azkaar(): Azkaar = read("azkaar", Azkaar.serializer())
    suspend fun calendar(): IslamicCalendar = read("events", IslamicCalendar.serializer())
    suspend fun surahs(): List<Surah> = read("surahs", ListSerializer(Surah.serializer()))

    private suspend fun <T> read(name: String, serializer: DeserializationStrategy<T>): T = withContext(Dispatchers.IO) {
        AppJson.decodeFromString(serializer, assets.open("content/$name.json").bufferedReader().use { it.readText() })
    }
}
