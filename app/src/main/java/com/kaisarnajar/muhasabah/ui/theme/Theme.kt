package com.kaisarnajar.muhasabah.ui.theme

import android.provider.Settings
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp

private val LocalColors = staticCompositionLocalOf { LightColors }
private val LocalType = staticCompositionLocalOf { AppType() }
private val LocalReducedMotion = staticCompositionLocalOf { false }

object AppTheme {
    val colors: AppColors @Composable @ReadOnlyComposable get() = LocalColors.current
    val type: AppType @Composable @ReadOnlyComposable get() = LocalType.current

    /** True when the user has turned animations off in the system settings. */
    val reducedMotion: Boolean @Composable @ReadOnlyComposable get() = LocalReducedMotion.current
}

/** True when text is so large that things side by side should go below each other. */
@Composable
@ReadOnlyComposable
fun isLargeText(): Boolean = LocalDensity.current.fontScale > 1.3f

object Space {
    val margin = 20.dp
    val group = 32.dp
    val item = 12.dp
}

object Radius {
    val control = RoundedCornerShape(12.dp)
    val panel = RoundedCornerShape(16.dp)
    val quote = RoundedCornerShape(22.dp)
    val band = RoundedCornerShape(bottomStart = 26.dp, bottomEnd = 26.dp)
    val sheet = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
}

/** Material parts (sheets, dialogs, fields, menus) take their colours from the app's own palette. */
private fun AppColors.toMaterial() = (if (isDark) darkColorScheme() else lightColorScheme()).copy(
    primary = accent,
    onPrimary = onAccent,
    primaryContainer = accentSoft,
    onPrimaryContainer = accent,
    secondary = quietText,
    onSecondary = background,
    secondaryContainer = accentSoft,
    onSecondaryContainer = accent,
    tertiary = accent,
    background = background,
    onBackground = text,
    surface = surface,
    onSurface = text,
    surfaceVariant = sunken,
    onSurfaceVariant = quietText,
    surfaceTint = surface,
    surfaceBright = surface,
    surfaceDim = background,
    surfaceContainerLowest = surface,
    surfaceContainerLow = surface,
    surfaceContainer = surface,
    surfaceContainerHigh = surface,
    surfaceContainerHighest = sunken,
    outline = outline,
    outlineVariant = line,
    error = negative,
    onError = if (isDark) background else surface,
    errorContainer = negativeSoft,
    onErrorContainer = negative,
    inverseSurface = text,
    inverseOnSurface = background,
    inversePrimary = if (isDark) LightColors.accent else DarkColors.accent,
)

private fun AppType.toMaterial() = Typography(
    displayLarge = display, displayMedium = display, displaySmall = figure,
    headlineLarge = figure, headlineMedium = title, headlineSmall = title,
    titleLarge = title, titleMedium = heading, titleSmall = heading,
    bodyLarge = body, bodyMedium = body, bodySmall = caption,
    labelLarge = label, labelMedium = label, labelSmall = caption,
)

@Composable
fun MuhasabahTheme(darkTheme: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    val colors = if (darkTheme) DarkColors else LightColors
    val type = remember { AppType() }
    val context = LocalContext.current
    val reducedMotion = remember(context) {
        Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
    }
    MaterialTheme(
        colorScheme = remember(colors) { colors.toMaterial() },
        typography = remember(type) { type.toMaterial() },
        shapes = Shapes(small = Radius.control, medium = Radius.panel, large = Radius.panel),
    ) {
        CompositionLocalProvider(
            LocalColors provides colors,
            LocalType provides type,
            LocalReducedMotion provides reducedMotion,
            LocalContentColor provides colors.text,
            LocalTextStyle provides type.body,
            content = content,
        )
    }
}
