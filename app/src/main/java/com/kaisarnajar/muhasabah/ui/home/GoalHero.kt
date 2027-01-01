package com.kaisarnajar.muhasabah.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.kaisarnajar.muhasabah.domain.GOAL
import com.kaisarnajar.muhasabah.ui.components.Kicker
import com.kaisarnajar.muhasabah.ui.theme.AppTheme
import com.kaisarnajar.muhasabah.ui.theme.Space

/** The goal the day begins with, its day in gold. */
@Composable
fun GoalHero(modifier: Modifier = Modifier) {
    val aim = GOAL.substringBefore(" On ")
    Column(modifier.fillMaxWidth().padding(horizontal = Space.margin), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Kicker("My goal")
        Text(
            buildAnnotatedString {
                append(aim)
                withStyle(SpanStyle(AppTheme.colors.goldLight)) { append(GOAL.removePrefix(aim)) }
            },
            Modifier.semantics { heading() }, style = AppTheme.type.hero,
        )
    }
}
