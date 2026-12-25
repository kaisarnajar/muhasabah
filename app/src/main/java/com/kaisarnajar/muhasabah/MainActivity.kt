package com.kaisarnajar.muhasabah

import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.CompositionLocalProvider
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.fragment.app.FragmentActivity
import com.kaisarnajar.muhasabah.ui.LocalContainer
import com.kaisarnajar.muhasabah.ui.nav.AppRoot
import com.kaisarnajar.muhasabah.ui.theme.MuhasabahTheme
import java.time.Instant

class MainActivity : FragmentActivity() {
    private val container get() = (application as MuhasabahApp).container

    override fun onCreate(savedInstanceState: Bundle?) {
        val splash = installSplashScreen()
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        splash.setKeepOnScreenCondition { !container.ready.value }
        moveClock(intent)
        setContent {
            CompositionLocalProvider(LocalContainer provides container) {
                MuhasabahTheme { AppRoot() }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        moveClock(intent)
    }

    /** Debug builds only: `adb shell am start … --es now 2026-12-25T10:30:00Z` shows the app at another time. */
    private fun moveClock(intent: Intent) {
        if (BuildConfig.DEBUG) intent.getStringExtra("now")?.let { container.clock.moveTo(Instant.parse(it)) }
    }
}
