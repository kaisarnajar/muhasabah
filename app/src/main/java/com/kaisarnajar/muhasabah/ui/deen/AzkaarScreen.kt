package com.kaisarnajar.muhasabah.ui.deen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import com.kaisarnajar.muhasabah.data.Azkaar
import com.kaisarnajar.muhasabah.data.Zikr
import com.kaisarnajar.muhasabah.ui.Loaded
import com.kaisarnajar.muhasabah.ui.LocalContainer
import com.kaisarnajar.muhasabah.ui.components.Line
import com.kaisarnajar.muhasabah.ui.components.Page
import com.kaisarnajar.muhasabah.ui.components.QuietText
import com.kaisarnajar.muhasabah.ui.components.TwoWay
import com.kaisarnajar.muhasabah.ui.nav.LocalNavigator
import com.kaisarnajar.muhasabah.ui.theme.AppTheme
import com.kaisarnajar.muhasabah.ui.theme.Space

/** Arabic reads from the right, in its own font and with room for its marks. */
@Composable
fun ArabicText(text: String, modifier: Modifier = Modifier) = Text(
    text, modifier.fillMaxWidth(),
    style = AppTheme.type.arabic.copy(textDirection = TextDirection.Rtl), textAlign = TextAlign.Right,
)

@Composable
fun AzkaarScreen(startSleeping: Boolean) {
    val container = LocalContainer.current
    var sleeping by rememberSaveable { mutableStateOf(startSleeping) }
    val azkaar by produceState<Azkaar?>(null) { value = container.content.azkaar() }
    Page(
        "Azkaar", Loaded(azkaar), {}, LocalNavigator.current.back,
        top = {
            TwoWay("Morning and evening", "Before sleeping", sleeping, Modifier.padding(horizontal = Space.margin)) { sleeping = it }
        },
    ) { all ->
        val list = if (sleeping) all.sleeping else all.morningEvening
        itemsIndexed(list, { _, it -> "$sleeping-${it.id}" }) { i, zikr ->
            if (i > 0) Line()
            ZikrText(i + 1, zikr)
        }
    }
}

@Composable
private fun ZikrText(number: Int, zikr: Zikr) = SelectionContainer {
    Column(Modifier.padding(vertical = 24.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text("$number. ${zikr.title}", Modifier.semantics { heading() }, style = AppTheme.type.heading, color = AppTheme.colors.goldText)
        ArabicText(zikr.arabic)
        Text(zikr.transliteration, color = AppTheme.colors.quietText)
        Text(zikr.translation)
        zikr.benefit?.let { QuietText(it) }
        zikr.reference?.let { QuietText(it) }
    }
}
