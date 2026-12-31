package com.kaisarnajar.muhasabah.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.kaisarnajar.muhasabah.domain.GOAL
import com.kaisarnajar.muhasabah.ui.components.GoalTree
import com.kaisarnajar.muhasabah.ui.theme.AppTheme
import com.kaisarnajar.muhasabah.ui.theme.Space

/** The goal the day begins with, and its full tree. */
@Composable
fun GoalHero() {
    Column(Modifier.fillMaxWidth().padding(horizontal = Space.margin), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(GOAL, Modifier.padding(top = 12.dp).semantics { heading() }, style = AppTheme.type.hero)
        GoalTree(1f, Modifier.align(Alignment.CenterHorizontally).padding(top = 4.dp).widthIn(max = 300.dp).fillMaxWidth())
    }
}
