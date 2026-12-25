package com.kaisarnajar.muhasabah.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.Dp
import com.kaisarnajar.muhasabah.domain.Prayer
import com.kaisarnajar.muhasabah.domain.PrayerStatus
import com.kaisarnajar.muhasabah.ui.theme.AppColors
import com.kaisarnajar.muhasabah.ui.theme.AppTheme

/** Every window is drawn 100 wide and scaled. This is the height of a full one. */
private const val WIDTH = 100f
private const val HEIGHT = 276f
private const val SLIDE_MILLIS = 450

/** The sky seen through a prayer's window, from top to horizon, and the ground below it. */
class WindowSky(val top: Color, val horizon: Color, val ground: Color) {
    /** The sky as the colours of a mark or bar, lifted off a dark page, where the night would vanish. */
    fun marks(dark: Boolean): List<Color> = listOf(top, horizon).map { if (dark && it.luminance() < 0.1f) lerp(it, Moonlight, 0.35f) else it }
}

val Prayer.sky: WindowSky
    get() = when (this) {
        Prayer.FAJR -> FajrSky
        Prayer.ZUHUR -> ZuhurSky
        Prayer.ASR -> AsrSky
        Prayer.MAGHRIB -> MaghribSky
        Prayer.ISHA -> IshaSky
    }

private val FajrSky = WindowSky(Color(0xFF2F3F86), Color(0xFFF3A5A0), Color(0xFF29305F))
private val ZuhurSky = WindowSky(Color(0xFF2F8FD0), Color(0xFFBFE6F2), Color(0xFF2C7D74))
private val AsrSky = WindowSky(Color(0xFFE08A2C), Color(0xFFFBDC9A), Color(0xFF9B5220))
private val MaghribSky = WindowSky(Color(0xFF8A2C5A), Color(0xFFF47D4A), Color(0xFF4B1A3B))
private val IshaSky = WindowSky(Color(0xFF0F1638), Color(0xFF3B3F7D), Color(0xFF0A0F28))
private val Moonlight = Color(0xFFF4EFD8)
private val InnerShade = Color(0x292A0F1A)

/** A pointed arch, as in the windows of a mosque. */
fun archPath(x: Float, y: Float, w: Float, h: Float) = Path().apply {
    moveTo(x, y + h)
    lineTo(x, y + w * 0.62f)
    cubicTo(x, y + w * 0.3f, x + w * 0.3f, y + w * 0.18f, x + w / 2, y)
    cubicTo(x + w * 0.7f, y + w * 0.18f, x + w, y + w * 0.3f, x + w, y + w * 0.62f)
    lineTo(x + w, y + h)
    close()
}

/** The shapes of a window that is [height] high for a width of 100. */
class WindowShapes(private val height: Float) {
    private val frame = archPath(1f, 0f, 98f, height)
    private val opening = archPath(8f, 12f, 84f, height - 12f)
    private val ground = Path().apply {
        moveTo(0f, height - 44)
        relativeQuadraticTo(30f, -24f, 52f, -6f)
        relativeQuadraticTo(24f, 18f, 50f, -8f)
        lineTo(WIDTH, height); lineTo(0f, height); close()
    }
    private val crescent = PathParser().parsePathString("M62 74a15 15 0 1 0 12 24a12.5 12.5 0 1 1 -12 -24z").toPath()
    private val lattice = Path().apply {
        for (i in -13..12) {
            moveTo(i * 14f, 0f); lineTo(i * 14f + height * 0.6f, height)
            moveTo(WIDTH - i * 14f, 0f); lineTo(WIDTH - i * 14f - height * 0.6f, height)
        }
    }

    /** [shut] is 1 behind its shutter and 0 when open; [gold] is how far the frame of jama'at has appeared. */
    fun DrawScope.draw(prayer: Prayer, shut: Float, gold: Float, colors: AppColors) = scale(size.width / WIDTH, Offset.Zero) {
        val sky = prayer.sky
        drawPath(frame, colors.frame)
        clipPath(opening) {
            drawRect(Brush.verticalGradient(listOf(sky.top, sky.horizon), 0f, height), size = Size(WIDTH, height))
            drawLight(prayer)
            drawPath(ground, sky.ground)
            if (shut > 0f) translate(top = -height * (1 - shut)) {
                drawRect(colors.shutter, size = Size(WIDTH, height))
                drawPath(lattice, colors.lattice, style = Stroke(1.8f))
            }
            drawRect(InnerShade, Offset(8f, 0f), Size(13f, height))
        }
        if (gold > 0f) drawPath(opening, colors.gold, gold, Stroke(4f + 5f * (HEIGHT - height) / HEIGHT))
    }

    private fun DrawScope.drawLight(prayer: Prayer) {
        fun at(x: Float, y: Float) = Offset(x, y * height / HEIGHT)
        when (prayer) {
            Prayer.FAJR -> drawCircle(Color(0xFFFFE3C2), 11f, at(50f, 206f))
            Prayer.ZUHUR -> drawCircle(Color(0xFFFFF7DC), 13f, at(50f, 100f))
            Prayer.ASR -> drawCircle(Color(0xFFFFF0C0), 14f, at(60f, 146f))
            Prayer.MAGHRIB -> drawCircle(Color(0xFFFFD9A0), 17f, at(40f, 222f))
            Prayer.ISHA -> {
                translate(top = 88f * height / HEIGHT - 88f) { drawPath(crescent, Moonlight) }
                STARS.forEach { (x, y, r) -> drawCircle(Moonlight, r, at(x, y)) }
            }
        }
    }
}

private val STARS = listOf(
    Triple(30f, 90f, 1.6f), Triple(42f, 132f, 1.2f), Triple(70f, 140f, 1.8f),
    Triple(26f, 168f, 1.3f), Triple(58f, 182f, 1.2f), Triple(80f, 172f, 1.4f),
)

/** A prayer as a window: shuttered until it is logged, open when prayed alone, with a gold frame for jama'at. */
@Composable
fun WindowArt(prayer: Prayer, status: PrayerStatus, modifier: Modifier = Modifier) {
    val colors = AppTheme.colors
    val motion = if (AppTheme.reducedMotion) snap<Float>() else tween(SLIDE_MILLIS)
    val shut by animateFloatAsState(if (status == PrayerStatus.NONE) 1f else 0f, motion, label = "shutter")
    val gold by animateFloatAsState(if (status == PrayerStatus.JAMAAT) 1f else 0f, motion, label = "gold")
    Spacer(
        modifier.drawWithCache {
            val shapes = WindowShapes(size.height / size.width * WIDTH)
            onDrawBehind { with(shapes) { draw(prayer, shut, gold, colors) } }
        },
    )
}

/** The same window, small enough for a line of a list. */
@Composable
fun SmallWindow(prayer: Prayer, status: PrayerStatus, width: Dp, modifier: Modifier = Modifier) =
    WindowArt(prayer, status, modifier.width(width).aspectRatio(1 / 1.5f))

/** A whole day as one arch that fills with light, [light] from 0 to 1. */
@Composable
fun DayArch(light: Float, width: Dp, modifier: Modifier = Modifier) {
    val colors = AppTheme.colors
    val shown by animateFloatAsState(light, if (AppTheme.reducedMotion) snap() else tween(SLIDE_MILLIS), label = "light")
    Spacer(
        modifier.width(width).aspectRatio(1 / 1.9f).drawWithCache {
            val arch = archPath(0f, 0f, size.width, size.height)
            onDrawBehind {
                clipPath(arch) {
                    drawRect(colors.shutter)
                    drawRect(colors.gold, Offset(0f, size.height * (1 - shown)))
                    drawPath(arch, colors.frame, style = Stroke(size.width * 0.12f))
                }
            }
        },
    )
}

/** Only a whole day fills the pointed top; up to 4 of 5 the light stays below it. */
fun dayLight(prayed: Int): Float = if (prayed >= 5) 1f else prayed * 0.16f
