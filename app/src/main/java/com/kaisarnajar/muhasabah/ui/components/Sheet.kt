package com.kaisarnajar.muhasabah.ui.components

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.kaisarnajar.muhasabah.ui.theme.AppTheme
import com.kaisarnajar.muhasabah.ui.theme.Radius
import com.kaisarnajar.muhasabah.ui.theme.Space

/** Details that slide up over the screen. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Sheet(title: String, onClose: () -> Unit, content: LazyListScope.() -> Unit) {
    ModalBottomSheet(
        onClose, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        shape = Radius.sheet, containerColor = AppTheme.colors.background, contentColor = AppTheme.colors.text,
    ) {
        LazyColumn(contentPadding = PaddingValues(start = Space.margin, end = Space.margin, bottom = 32.dp)) {
            item("title") { Text(title, Modifier.padding(bottom = 12.dp).semantics { heading() }, style = AppTheme.type.title) }
            content()
        }
    }
}
