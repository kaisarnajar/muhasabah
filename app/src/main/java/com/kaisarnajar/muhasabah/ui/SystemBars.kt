package com.kaisarnajar.muhasabah.ui

import androidx.activity.compose.LocalActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.core.view.WindowCompat
import com.kaisarnajar.muhasabah.ui.theme.AppTheme

/** Light status bar icons while the sky is behind them. Leaving the screen puts back what the theme needs. */
@Composable
fun StatusBarOverSky(overSky: Boolean) {
    val activity = LocalActivity.current ?: return
    val dark = AppTheme.colors.isDark
    DisposableEffect(activity, overSky, dark) {
        val bars = WindowCompat.getInsetsController(activity.window, activity.window.decorView)
        bars.isAppearanceLightStatusBars = !dark && !overSky
        onDispose { bars.isAppearanceLightStatusBars = !dark }
    }
}
