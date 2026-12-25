package com.kaisarnajar.muhasabah.ui.deen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.kaisarnajar.muhasabah.data.AppJson
import com.kaisarnajar.muhasabah.data.Surah
import com.kaisarnajar.muhasabah.domain.Memorization
import com.kaisarnajar.muhasabah.ui.LocalContainer
import com.kaisarnajar.muhasabah.ui.components.Field
import com.kaisarnajar.muhasabah.ui.components.QuietText
import com.kaisarnajar.muhasabah.ui.forms.ChoiceField
import com.kaisarnajar.muhasabah.ui.forms.Editor
import com.kaisarnajar.muhasabah.ui.forms.Numbers
import com.kaisarnajar.muhasabah.ui.forms.rememberSaver
import java.time.LocalDate

@Composable
fun rememberSurahs(): List<Surah> {
    val content = LocalContainer.current.content
    return produceState(emptyList<Surah>()) { value = content.surahs() }.value
}

/** Which verses were memorized on [date]. */
@Composable
fun QuranEditor(date: LocalDate, saved: String, surahs: List<Surah>, onClose: () -> Unit) {
    val home = LocalContainer.current.home
    val saver = rememberSaver()
    val before = Memorization.parse(saved)
    var number by rememberSaveable { mutableIntStateOf(before?.surahNumber ?: 1) }
    var from by rememberSaveable { mutableStateOf(before?.fromVerse?.toString() ?: "1") }
    var to by rememberSaveable { mutableStateOf(before?.toVerse?.toString().orEmpty()) }
    val surah = surahs.find { it.number == number } ?: return
    val now = Memorization(number, from.toIntOrNull() ?: 0, to.toIntOrNull() ?: 0)
    fun send(text: String) = saver.save(onClose) { home.saveNote(date, "quranMemorization", text) }
    Editor(
        "Quran memorization", saver, now != (before ?: Memorization(1, 1, 0)),
        onSave = {
            val verses = 1..surah.numberOfAyahs
            val problems = listOfNotNull(
                ("from" to "Choose a verse from 1 to ${verses.last}.").takeIf { now.fromVerse !in verses },
                ("to" to "Choose a verse from ${now.fromVerse.coerceAtLeast(1)} to ${verses.last}.")
                    .takeIf { now.toVerse !in verses || now.toVerse < now.fromVerse },
            )
            if (problems.isEmpty()) send(AppJson.encodeToString(Memorization.serializer(), now)) else saver.reject(*problems.toTypedArray())
        },
        onClose = onClose,
        actions = { if (saved.isNotBlank()) TextButton({ send("") }, enabled = !saver.busy) { Text("Clear") } },
    ) {
        if (saved.isNotBlank() && before == null) QuietText("Saved before as: $saved")
        ChoiceField(surah, surahs, { number = it.number }, "Surah") { "${it.number}. ${it.englishName}" }
        QuietText("${surah.numberOfAyahs} verses")
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Field(from, { from = it }, "From verse", Modifier.weight(1f), saver.problem("from"), keyboard = Numbers)
            Field(to, { to = it }, "To verse", Modifier.weight(1f), saver.problem("to"), keyboard = Numbers)
        }
    }
}
