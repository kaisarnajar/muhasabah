package com.kaisarnajar.muhasabah

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kaisarnajar.muhasabah.ui.LocalContainer
import com.kaisarnajar.muhasabah.ui.lock.AppLock
import com.kaisarnajar.muhasabah.ui.lock.LockScreen
import com.kaisarnajar.muhasabah.ui.nav.AppRoot
import com.kaisarnajar.muhasabah.ui.theme.AppTheme
import com.kaisarnajar.muhasabah.ui.theme.MuhasabahTheme
import java.time.Instant

class MainActivity : FragmentActivity() {
    private val container get() = (application as MuhasabahApp).container

    override fun onCreate(savedInstanceState: Bundle?) {
        val splash = installSplashScreen()
        enableEdgeToEdge(statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT))
        super.onCreate(savedInstanceState)
        splash.setKeepOnScreenCondition { !container.ready.value }
        moveClock(intent)
        setContent {
            CompositionLocalProvider(LocalContainer provides container) {
                MuhasabahTheme {
                    AppRoot()
                    val device by container.device.state.collectAsStateWithLifecycle(null)
                    val session by container.session.session.collectAsStateWithLifecycle()
                    val locked by container.lock.locked.collectAsStateWithLifecycle()
                    LaunchedEffect(device?.appLock) { device?.let { AppLock.hideInRecents(this@MainActivity, it.appLock) } }
                    // Until the setting is read, the screen stays covered rather than showing for a moment.
                    if (device == null) Box(Modifier.fillMaxSize().background(AppTheme.colors.background))
                    else if (device?.appLock == true && session != null && locked) LockScreen(this@MainActivity) { container.lock.open() }
                    else if (session != null) LaunchedEffect(Unit) { container.lock.open() }
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        container.lock.onReturn()
    }

    override fun onStop() {
        super.onStop()
        if (!isChangingConfigurations) container.lock.onLeave()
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
