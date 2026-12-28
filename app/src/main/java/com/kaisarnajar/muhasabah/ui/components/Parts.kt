package com.kaisarnajar.muhasabah.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.kaisarnajar.muhasabah.ui.theme.AppTheme
import com.kaisarnajar.muhasabah.ui.theme.Radius
import com.kaisarnajar.muhasabah.ui.theme.Space
import com.kaisarnajar.muhasabah.ui.theme.halfDone
import com.kaisarnajar.muhasabah.ui.theme.isLargeText

@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier, trailing: @Composable (() -> Unit)? = null) {
    if (trailing != null && isLargeText()) {
        Column(modifier.fillMaxWidth()) {
            Text(text, Modifier.semantics { heading() }, style = AppTheme.type.section)
            trailing()
        }
        return
    }
    Row(modifier.fillMaxWidth().heightIn(min = 32.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(text, Modifier.weight(1f).semantics { heading() }, style = AppTheme.type.section)
        trailing?.invoke()
    }
}

@Composable
fun QuietText(text: String, modifier: Modifier = Modifier, textAlign: TextAlign? = null) {
    Text(text, modifier, color = AppTheme.colors.quietText, style = AppTheme.type.label, textAlign = textAlign)
}

@Composable
fun PrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    busy: Boolean = false,
    /** Lime, for the deep green. */
    onDeep: Boolean = false,
) {
    val colors = AppTheme.colors
    val content = if (onDeep) colors.onLime else colors.onAccent
    Button(
        onClick = { if (!busy) onClick() },
        modifier = modifier.heightIn(min = 52.dp),
        enabled = enabled,
        shape = CircleShape,
        colors = ButtonDefaults.buttonColors(
            containerColor = if (onDeep) colors.lime else colors.accent,
            contentColor = content,
            disabledContainerColor = colors.sunken,
            disabledContentColor = colors.quietText,
        ),
    ) {
        if (busy) {
            CircularProgressIndicator(Modifier.size(18.dp), color = content, strokeWidth = 2.dp)
            Spacer(Modifier.width(10.dp))
        }
        Text(text, style = AppTheme.type.body.copy(fontWeight = AppTheme.type.label.fontWeight))
    }
}

/** A text button in the colour of the words around it, for the deep green. */
@Composable
fun QuietButton(text: String, onClick: () -> Unit) =
    TextButton(onClick, colors = ButtonDefaults.textButtonColors(contentColor = LocalContentColor.current)) { Text(text) }

/** A thin bar that moves to its new value. With a [part], only that much is full and the rest of it soft. */
@Composable
fun ProgressLine(progress: Float, modifier: Modifier = Modifier, part: Float = progress, height: Dp = 6.dp) {
    val shown by animateFloatAsState(progress.coerceIn(0f, 1f), if (AppTheme.reducedMotion) snap() else tween(500), label = "progress")
    val track = AppTheme.colors.sunken
    val full = AppTheme.colors.accent
    val rest = AppTheme.colors.halfDone
    val split = if (progress > 0f) (part / progress).coerceIn(0f, 1f) else 1f
    Canvas(modifier.fillMaxWidth().height(height)) {
        val radius = CornerRadius(size.height / 2)
        drawRoundRect(track, cornerRadius = radius)
        val width = maxOf(size.width * shown, size.height)
        if (shown > 0f && split < 1f) drawRoundRect(rest, size = Size(width, size.height), cornerRadius = radius)
        if (shown > 0f && split > 0f) drawRoundRect(full, size = Size(maxOf(width * split, size.height), size.height), cornerRadius = radius)
    }
}

/** A round tick that draws itself. */
@Composable
fun Tick(checked: Boolean, modifier: Modifier = Modifier) {
    val colors = AppTheme.colors
    val shown by animateFloatAsState(if (checked) 1f else 0f, if (AppTheme.reducedMotion) snap() else tween(220), label = "tick")
    val ring by animateColorAsState(if (checked) colors.accent else colors.quietText.copy(alpha = 0.7f), label = "ring")
    Canvas(modifier.size(24.dp)) {
        val r = size.minDimension / 2 - 1.dp.toPx()
        drawCircle(ring, r, style = Stroke(1.6.dp.toPx()))
        if (shown > 0f) {
            drawCircle(colors.accent, r * shown)
            val path = Path().apply {
                moveTo(size.width * 0.31f, size.height * 0.52f)
                lineTo(size.width * 0.45f, size.height * 0.65f)
                lineTo(size.width * 0.7f, size.height * 0.37f)
            }
            drawPath(path, colors.surface.copy(alpha = shown), style = Stroke(2.2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
    }
}

@Composable
fun CheckRow(
    title: String,
    checked: Boolean,
    onChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    strikeWhenDone: Boolean = false,
    trailing: @Composable RowScope.() -> Unit = {},
) {
    val haptics = LocalHapticFeedback.current
    Row(
        modifier
            .fillMaxWidth()
            .underline()
            .clip(Radius.control)
            .toggleable(checked, role = Role.Checkbox) {
                haptics.performHapticFeedback(HapticFeedbackType.ContextClick)
                onChange(it)
            }
            .heightIn(min = 52.dp)
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Tick(checked)
        Text(
            title,
            Modifier.weight(1f),
            color = if (checked && strikeWhenDone) AppTheme.colors.quietText else AppTheme.colors.text,
            textDecoration = if (checked && strikeWhenDone) TextDecoration.LineThrough else null,
        )
        trailing()
    }
}

/** Shown above saved data when the phone is offline or the last refresh failed. */
@Composable
fun SavedNote(text: String, modifier: Modifier = Modifier) {
    Row(
        modifier.clip(CircleShape).background(AppTheme.colors.sunken).padding(horizontal = 12.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Rounded.CloudOff, null, Modifier.size(14.dp), tint = AppTheme.colors.quietText)
        Text(text, style = AppTheme.type.caption, color = AppTheme.colors.quietText)
    }
}

/** An empty or failed screen: what it is, and what to do next. */
@Composable
fun Message(
    icon: ImageVector,
    title: String,
    text: String,
    modifier: Modifier = Modifier,
    action: String? = null,
    onAction: () -> Unit = {},
) {
    Column(
        modifier.fillMaxWidth().padding(horizontal = Space.group, vertical = 40.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(icon, null, Modifier.size(32.dp), tint = AppTheme.colors.accent)
        Text(title, style = AppTheme.type.section, textAlign = TextAlign.Center)
        QuietText(text, textAlign = TextAlign.Center)
        if (action != null) PrimaryButton(action, onAction, Modifier.padding(top = 12.dp))
    }
}

/** A soft block in the place of something that is still loading. */
@Composable
fun Placeholder(modifier: Modifier = Modifier) {
    val alpha = if (AppTheme.reducedMotion) {
        1f
    } else {
        rememberInfiniteTransition(label = "loading")
            .animateFloat(0.5f, 1f, infiniteRepeatable(tween(900), RepeatMode.Reverse), label = "alpha").value
    }
    Box(modifier.alpha(alpha).clip(Radius.control).background(AppTheme.colors.sunken))
}

@Composable
fun LoadingBlocks(modifier: Modifier = Modifier) {
    Column(
        modifier.padding(vertical = 20.dp).semantics { contentDescription = "Loading" },
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Placeholder(Modifier.fillMaxWidth(0.45f).height(22.dp))
        Placeholder(Modifier.fillMaxWidth().height(96.dp))
        Placeholder(Modifier.fillMaxWidth(0.6f).height(22.dp))
        repeat(3) { Placeholder(Modifier.fillMaxWidth().height(44.dp)) }
    }
}

/** The thin line below an item of a list. */
@Composable
fun Modifier.underline(): Modifier {
    val color = AppTheme.colors.line
    return drawBehind { drawLine(color, Offset(0f, size.height), Offset(size.width, size.height), 1.dp.toPx()) }
}

/** A thin line between larger parts of a list. */
@Composable
fun Line(modifier: Modifier = Modifier) {
    val color = AppTheme.colors.line
    Canvas(modifier.fillMaxWidth().height(1.dp)) { drawLine(color, Offset.Zero, Offset(size.width, 0f), 1.dp.toPx()) }
}
