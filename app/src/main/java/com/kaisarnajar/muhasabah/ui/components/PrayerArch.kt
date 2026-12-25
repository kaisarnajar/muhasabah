package com.kaisarnajar.muhasabah.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.kaisarnajar.muhasabah.domain.PrayerStatus
import com.kaisarnajar.muhasabah.ui.theme.AppTheme
import com.kaisarnajar.muhasabah.ui.theme.Radius
import com.kaisarnajar.muhasabah.ui.theme.isLargeText

val PrayerStatus.label: String
    get() = when (this) {
        PrayerStatus.NONE -> "Not prayed"
        PrayerStatus.INDIVIDUAL -> "Individual"
        PrayerStatus.JAMAAT -> "Jamaat"
    }

private val ArchLight = Color(0xFFF2D37E)
private const val FILL_MILLIS = 350

/** How much of the arch is full of light. */
val PrayerStatus.light: Float
    get() = when (this) {
        PrayerStatus.NONE -> 0f
        PrayerStatus.INDIVIDUAL -> 0.52f
        PrayerStatus.JAMAAT -> 1f
    }

/** Dots that say the same as the light, for anyone who can't tell the fills apart. */
val PrayerStatus.marks: Int
    get() = when (this) {
        PrayerStatus.NONE -> 0
        PrayerStatus.INDIVIDUAL -> 1
        PrayerStatus.JAMAAT -> 3
    }

/** A prayer as a small arch: empty when not prayed, half full when prayed alone, and full when in jamaat. */
@Composable
fun PrayerArch(status: PrayerStatus, modifier: Modifier = Modifier, width: Dp = 40.dp, highlighted: Boolean = false) =
    Arch(status.light, modifier, width, highlighted, status.marks)

@Composable
fun Arch(light: Float, modifier: Modifier = Modifier, width: Dp = 40.dp, highlighted: Boolean = false, marks: Int = 0) {
    val colors = AppTheme.colors
    val fill by animateFloatAsState(light, if (AppTheme.reducedMotion) snap() else tween(FILL_MILLIS), label = "light")
    val outline by animateColorAsState(
        if (light > 0f || highlighted) colors.gold else colors.quietText.copy(alpha = 0.6f), label = "outline",
    )
    Canvas(modifier.size(width, width * 1.32f)) {
        val stroke = (if (highlighted) 2.dp else 1.5.dp).toPx()
        val arch = archPath(size, stroke / 2)
        clipPath(arch) {
            drawRect(colors.sunken)
            val top = size.height * (1f - fill)
            drawRect(
                Brush.verticalGradient(listOf(ArchLight, colors.gold)),
                Offset(0f, top), Size(size.width, size.height - top),
            )
        }
        drawPath(arch, outline, style = Stroke(stroke))
        if (marks > 0) drawMarks(marks, lerp(colors.quietText, colors.onGold, (fill * 2).coerceAtMost(1f)))
    }
}

private fun archPath(size: Size, inset: Float) = Path().apply {
    val left = inset
    val right = size.width - inset
    val bottom = size.height - inset
    val spring = size.height * 0.46f
    val corner = size.width * 0.1f
    moveTo(left + corner, bottom)
    quadraticTo(left, bottom, left, bottom - corner)
    lineTo(left, spring)
    cubicTo(left, size.height * 0.24f, size.width * 0.32f, size.height * 0.13f, size.width / 2, inset)
    cubicTo(size.width * 0.68f, size.height * 0.13f, right, size.height * 0.24f, right, spring)
    lineTo(right, bottom - corner)
    quadraticTo(right, bottom, right - corner, bottom)
    close()
}

private fun DrawScope.drawMarks(count: Int, color: Color) {
    val radius = size.width * 0.062f
    val gap = size.width * 0.21f
    val y = size.height * 0.76f
    repeat(count) { i ->
        val x = size.width / 2 + (i - (count - 1) / 2f) * gap
        drawCircle(color, radius, Offset(x, y))
    }
}

/** The three answers for one prayer, so any of them is a single tap. */
@Composable
fun PrayerStatusPicker(prayer: String, status: PrayerStatus, onSelect: (PrayerStatus) -> Unit, modifier: Modifier = Modifier) {
    val frame = modifier.fillMaxWidth().clip(Radius.control).background(AppTheme.colors.sunken).padding(4.dp).selectableGroup()
    if (isLargeText()) {
        Column(frame) { PrayerStatus.entries.forEach { Segment(prayer, it, it == status, onSelect, Modifier.fillMaxWidth()) } }
    } else {
        Row(frame) { PrayerStatus.entries.forEach { Segment(prayer, it, it == status, onSelect, Modifier.weight(1f)) } }
    }
}

@Composable
private fun Segment(prayer: String, option: PrayerStatus, selected: Boolean, onSelect: (PrayerStatus) -> Unit, modifier: Modifier) {
    val colors = AppTheme.colors
    val haptics = LocalHapticFeedback.current
    val fill by animateColorAsState(
        when {
            !selected -> colors.sunken
            option == PrayerStatus.NONE -> colors.surface
            else -> colors.goldSoft
        },
        label = "segment",
    )
    Box(
        modifier
            .heightIn(min = 48.dp)
            .clip(Radius.control)
            .background(fill)
            .semantics { contentDescription = "$prayer: ${option.label}" }
            .selectable(selected, role = Role.RadioButton) {
                if (!selected) {
                    haptics.performHapticFeedback(HapticFeedbackType.Confirm)
                    onSelect(option)
                }
            }
            .padding(horizontal = 6.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            option.label,
            style = AppTheme.type.label,
            color = when {
                selected && option != PrayerStatus.NONE -> colors.goldText
                selected -> colors.text
                else -> colors.quietText
            },
            textAlign = TextAlign.Center,
        )
    }
}

/**
 * One prayer of the day with its three answers as arches. The words for the columns stand once above the list, in
 * [PrayerColumns]; TalkBack reads them on every arch.
 */
@Composable
fun PrayerRow(
    name: String,
    time: String?,
    status: PrayerStatus,
    onSelect: (PrayerStatus) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (isLargeText()) {
        Column(modifier.fillMaxWidth().padding(vertical = 16.dp)) {
            Text(name, style = AppTheme.type.heading)
            if (time != null) QuietText(time)
            PrayerStatusPicker(name, status, onSelect, Modifier.padding(top = 12.dp))
        }
        return
    }
    val haptics = LocalHapticFeedback.current
    Row(modifier.fillMaxWidth().heightIn(min = 68.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(name, style = AppTheme.type.heading)
            if (time != null) QuietText(time)
        }
        Row(Modifier.selectableGroup()) {
            PrayerStatus.entries.forEach { option ->
                val selected = option == status
                Box(
                    Modifier
                        .size(COLUMN, 64.dp)
                        .clip(Radius.control)
                        .semantics { contentDescription = "$name: ${option.label}" }
                        .selectable(selected, role = Role.RadioButton) {
                            if (!selected) {
                                haptics.performHapticFeedback(HapticFeedbackType.Confirm)
                                onSelect(option)
                            }
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    val fade by animateFloatAsState(if (selected) 1f else 0.55f, label = "fade")
                    Arch(
                        if (selected) option.light else 0f,
                        Modifier.alpha(fade),
                        width = 34.dp,
                        highlighted = selected,
                        marks = option.marks,
                    )
                }
            }
        }
    }
}

private val COLUMN = 68.dp

@Composable
fun PrayerColumns(modifier: Modifier = Modifier) = if (isLargeText()) Unit else Row(modifier.fillMaxWidth().clearAndSetSemantics {}) {
    Spacer(Modifier.weight(1f))
    PrayerStatus.entries.forEach {
        Text(
            it.label, Modifier.width(COLUMN), color = AppTheme.colors.quietText, style = AppTheme.type.caption,
            textAlign = TextAlign.Center,
        )
    }
}
