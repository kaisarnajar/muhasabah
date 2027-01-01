package com.kaisarnajar.muhasabah.ui.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.VisualTransformation
import com.kaisarnajar.muhasabah.ui.theme.AppTheme
import com.kaisarnajar.muhasabah.ui.theme.Radius

@Composable
fun Field(
    value: String,
    onChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    error: String? = null,
    hint: String? = null,
    minLines: Int = 1,
    /** A round field whose label stays inside, as its edge can lie on the emerald. */
    search: Boolean = false,
    enabled: Boolean = true,
    keyboard: KeyboardOptions = KeyboardOptions.Default,
    actions: KeyboardActions = KeyboardActions.Default,
    transformation: VisualTransformation = VisualTransformation.None,
    trailing: @Composable (() -> Unit)? = null,
) {
    val colors = AppTheme.colors
    val problem = untilEdited(value, error)
    OutlinedTextField(
        value, onChange, modifier.fillMaxWidth(),
        enabled = enabled,
        label = if (search) null else ({ Text(label) }),
        placeholder = (if (search) label else hint)?.let { { Text(it) } },
        isError = problem != null,
        supportingText = problem?.let { { Text(it) } },
        singleLine = minLines == 1,
        minLines = minLines,
        shape = if (search) CircleShape else Radius.control,
        keyboardOptions = keyboard,
        keyboardActions = actions,
        visualTransformation = transformation,
        trailingIcon = trailing,
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = colors.surface,
            unfocusedContainerColor = colors.surface,
            errorContainerColor = colors.surface,
            disabledContainerColor = colors.sunken,
            unfocusedBorderColor = colors.outline,
            focusedBorderColor = colors.accent,
        ),
    )
}

/** How often the form around a field was sent. Null outside a form. */
val LocalTries = compositionLocalOf<Int?> { null }

/** [error], until the value it is about changes. */
@Composable
fun untilEdited(value: Any?, error: String?): String? {
    val tries = LocalTries.current ?: return error
    val rejected = remember(tries) { value }
    return error.takeIf { value == rejected }
}
