package com.kaisarnajar.muhasabah.ui.sky

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.dp
import com.kaisarnajar.muhasabah.domain.Prayer
import com.kaisarnajar.muhasabah.ui.theme.AppTheme
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

val SkyText = Color(0xFFFBF7EC)
private val Ink = Color(0xFF090D16)

/** The same light, seen with eyes used to the dark. */
private fun SkyLight.dimmed() = copy(top = lerp(top, Ink, 0.42f), middle = lerp(middle, Ink, 0.36f), horizon = lerp(horizon, Ink, 0.3f))

private class Star(val x: Float, val y: Float, val size: Float, val light: Float, val phase: Float)

private val stars = Random(7).let { r -> List(70) { Star(r.nextFloat(), r.nextFloat(), 0.5f + r.nextFloat() * 0.9f, 0.25f + r.nextFloat() * 0.65f, r.nextFloat()) } }

/** The sky at [minute] of the day, with the sun's path through the prayers. */
@Composable
fun Sky(minute: Float, shape: DayShape, modifier: Modifier = Modifier, showArc: Boolean = true, content: @Composable BoxScope.() -> Unit = {}) {
    val dark = AppTheme.colors.isDark
    val light = remember(minute, shape, dark) { skyAt(minute, shape).let { if (dark) it.dimmed() else it } }
    val twinkle by if (AppTheme.reducedMotion || light.stars == 0f) {
        remember { mutableFloatStateOf(0f) }
    } else {
        rememberInfiniteTransition(label = "stars").animateFloat(
            0f, 1f, infiniteRepeatable(tween(7000), RepeatMode.Reverse), label = "twinkle",
        )
    }
    Box(modifier.clipToBounds()) {
        Canvas(Modifier.matchParentSize()) {
            drawRect(
                Brush.verticalGradient(
                    0f to light.top, 0.6f to light.middle, 0.97f to light.horizon, 1f to light.horizon,
                ),
            )
            if (light.stars > 0f) drawStars(light.stars, twinkle)
            val progress = (minute - shape.fajr) / (shape.isha - shape.fajr)
            val isNight = progress < 0f || progress > 1f
            if (showArc) drawHorizonGlow(light, progress.coerceIn(0f, 1f), if (isNight) 0.25f else 1f)
            drawHills(light)
            if (showArc) {
                drawArc(shape, progress)
                if (!isNight) drawSun(light, progress)
            }
            if (isNight) drawCrescent(Offset(size.width * 0.8f, size.height * 0.5f), 17.dp.toPx(), light.glow)
        }
        content()
    }
}

private fun DrawScope.drawStars(visible: Float, twinkle: Float) = stars.forEach { star ->
    val shimmer = 0.75f + 0.25f * sin((twinkle + star.phase) * 2 * PI).toFloat()
    drawCircle(
        Color.White.copy(alpha = star.light * visible * shimmer * (1f - star.y * 0.6f)),
        star.size.dp.toPx(),
        Offset(star.x * size.width, star.y * size.height * 0.72f),
    )
}

/** Where the path of the sun is at [progress], from Fajr (0) to Isha (1). */
private fun DrawScope.arcPoint(progress: Float): Offset {
    val inset = 32.dp.toPx()
    val base = size.height - 62.dp.toPx()
    return Offset(inset + progress * (size.width - 2 * inset), base - sin(progress * PI).toFloat() * 58.dp.toPx())
}

private fun DrawScope.drawHorizonGlow(light: SkyLight, progress: Float, strength: Float) {
    val center = arcPoint(progress)
    // Kept low and wide, so it warms the horizon without washing out the words above.
    val radius = size.width * 0.52f
    drawCircle(
        Brush.radialGradient(
            listOf(light.glow.copy(alpha = 0.32f * strength), light.glow.copy(alpha = 0.05f * strength), Color.Transparent),
            center, radius,
        ),
        radius, center,
    )
}

private fun DrawScope.drawArc(shape: DayShape, progress: Float) {
    val path = Path().apply {
        for (i in 0..60) arcPoint(i / 60f).let { if (i == 0) moveTo(it.x, it.y) else lineTo(it.x, it.y) }
    }
    drawPath(path, SkyText.copy(alpha = 0.42f), style = Stroke(1.25.dp.toPx(), cap = StrokeCap.Round))
    Prayer.entries.forEach { prayer ->
        val at = (shape.of(prayer) - shape.fajr).toFloat() / (shape.isha - shape.fajr)
        val passed = progress >= at
        drawCircle(SkyText.copy(alpha = if (passed) 1f else 0.72f), (if (passed) 3.5f else 2.75f).dp.toPx(), arcPoint(at))
    }
}

private fun DrawScope.drawSun(light: SkyLight, progress: Float) {
    val center = arcPoint(progress)
    val halo = 34.dp.toPx()
    drawCircle(Brush.radialGradient(listOf(light.glow.copy(alpha = 0.75f), Color.Transparent), center, halo), halo, center)
    drawCircle(lerp(light.glow, Color.White, 0.45f), 9.dp.toPx(), center)
}

/** Two soft ridges, hazier the further they are. The screen's content begins where they end. */
private fun DrawScope.drawHills(light: SkyLight) {
    val w = size.width
    val h = size.height
    val far = Path().apply {
        moveTo(0f, h - 58.dp.toPx())
        cubicTo(w * 0.2f, h - 86.dp.toPx(), w * 0.34f, h - 50.dp.toPx(), w * 0.52f, h - 60.dp.toPx())
        cubicTo(w * 0.7f, h - 72.dp.toPx(), w * 0.82f, h - 88.dp.toPx(), w, h - 64.dp.toPx())
        lineTo(w, h); lineTo(0f, h); close()
    }
    val near = Path().apply {
        moveTo(0f, h - 40.dp.toPx())
        cubicTo(w * 0.26f, h - 30.dp.toPx(), w * 0.44f, h - 58.dp.toPx(), w * 0.68f, h - 46.dp.toPx())
        cubicTo(w * 0.84f, h - 38.dp.toPx(), w * 0.92f, h - 44.dp.toPx(), w, h - 48.dp.toPx())
        lineTo(w, h); lineTo(0f, h); close()
    }
    drawPath(far, lerp(light.horizon, light.middle, 0.5f).copy(alpha = 0.75f))
    drawPath(near, lerp(light.middle, Ink, 0.32f).copy(alpha = 0.9f))
}

private fun DrawScope.drawCrescent(center: Offset, radius: Float, color: Color) {
    val glow = radius * 3.4f
    drawCircle(
        Brush.radialGradient(listOf(color.copy(alpha = 0.2f), Color.Transparent), center, glow), glow, center,
        blendMode = BlendMode.Screen,
    )
    val moon = Path().apply { addOval(Rect(center, radius)) }
    val shade = Path().apply {
        addOval(Rect(center + Offset(radius * 0.48f, -radius * 0.24f), radius * 0.86f))
    }
    drawPath(Path.combine(PathOperation.Difference, moon, shade), color)
}
