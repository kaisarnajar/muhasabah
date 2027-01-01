package com.kaisarnajar.muhasabah.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.kaisarnajar.muhasabah.ui.theme.AppTheme

private fun DrawScope.ring(progress: Float, width: Float, track: Color, color: Color) {
    val inset = width / 2
    val box = Size(size.width - width, size.height - width)
    drawCircle(track, (size.minDimension - width) / 2, style = Stroke(width))
    if (progress > 0f) drawArc(color, -90f, 360f * progress.coerceAtMost(1f), false, Offset(inset, inset), box, style = Stroke(width, cap = StrokeCap.Round))
}

/** A gold ring that closes as the session passes, around an eight-pointed star. */
@Composable
fun FocusRing(progress: Float, modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    val colors = AppTheme.colors
    val shown by animateFloatAsState(progress, if (AppTheme.reducedMotion) snap() else tween(500), label = "ring")
    Box(
        modifier.aspectRatio(1f).drawBehind {
            val half = size.width * 0.28f
            listOf(0f, 45f).forEach { turn ->
                rotate(turn) { drawRect(colors.goldLight.copy(alpha = 0.2f), center - Offset(half, half), Size(half * 2, half * 2), style = Stroke(1.dp.toPx())) }
            }
            ring(shown, 9.dp.toPx(), Color.White.copy(alpha = 0.12f), colors.gold)
        },
        Alignment.Center, content = content,
    )
}

/** A small ring for how much of a day or a period is done. It is filled and ticked when all of it is. */
@Composable
fun ProgressRing(progress: Float, modifier: Modifier = Modifier, size: Dp = 32.dp) {
    val colors = AppTheme.colors
    val track = if (LocalOnDeep.current) Color.White.copy(alpha = 0.18f) else colors.sunken
    Canvas(modifier.size(size)) {
        val width = this.size.width * 0.11f
        ring(progress, width, track, colors.gold)
        if (progress >= 1f) {
            drawCircle(colors.gold)
            val tick = Path().apply {
                moveTo(this@Canvas.size.width * 0.3f, this@Canvas.size.height * 0.52f)
                lineTo(this@Canvas.size.width * 0.44f, this@Canvas.size.height * 0.66f)
                lineTo(this@Canvas.size.width * 0.71f, this@Canvas.size.height * 0.36f)
            }
            drawPath(tick, colors.onGold, style = Stroke(width, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
    }
}
