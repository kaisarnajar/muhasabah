package com.kaisarnajar.muhasabah.ui.lock

import android.app.Activity
import android.app.KeyguardManager
import android.os.Build
import android.os.SystemClock
import android.view.WindowManager
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_WEAK
import androidx.biometric.BiometricManager.Authenticators.DEVICE_CREDENTIAL
import androidx.biometric.BiometricPrompt
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.content.ContextCompat
import androidx.core.content.getSystemService
import androidx.core.view.WindowCompat
import androidx.fragment.app.FragmentActivity
import com.kaisarnajar.muhasabah.ui.components.Deep
import com.kaisarnajar.muhasabah.ui.components.FocusRing
import com.kaisarnajar.muhasabah.ui.components.PrimaryButton
import com.kaisarnajar.muhasabah.ui.theme.AppTheme
import kotlinx.coroutines.flow.MutableStateFlow

/** Leaving for a moment, such as to a file picker, doesn't ask again. */
private const val GRACE_MILLIS = 30_000L
private const val ALLOWED = BIOMETRIC_WEAK or DEVICE_CREDENTIAL

/** Keeps the app closed until the phone knows it is you. The phone checks; the app never sees a fingerprint or PIN. */
class AppLock {
    val locked = MutableStateFlow(true)
    private var leftAt: Long? = null

    fun onLeave() {
        if (!locked.value) leftAt = SystemClock.elapsedRealtime()
    }

    fun onReturn() {
        val left = leftAt ?: return
        leftAt = null
        if (SystemClock.elapsedRealtime() - left > GRACE_MILLIS) locked.value = true
    }

    fun open() {
        locked.value = false
    }

    companion object {
        /** False when the phone has no fingerprint, face or screen lock to ask for. */
        fun available(activity: Activity) = BiometricManager.from(activity).canAuthenticate(ALLOWED) == BiometricManager.BIOMETRIC_SUCCESS

        fun ask(activity: FragmentActivity, title: String, onSuccess: () -> Unit) {
            val callback = object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) = onSuccess()
            }
            BiometricPrompt(activity, ContextCompat.getMainExecutor(activity), callback).authenticate(
                BiometricPrompt.PromptInfo.Builder().setTitle(title).setAllowedAuthenticators(ALLOWED).build(),
            )
        }

        /** With the lock on, the list of recent apps doesn't show what was on screen. */
        fun hideInRecents(activity: Activity, hide: Boolean) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) activity.setRecentsScreenshotEnabled(!hide)
            else if (hide) activity.window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
            else activity.window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }
    }
}

/** Covers everything, open forms too, without closing them. */
@Composable
fun LockScreen(activity: FragmentActivity, onOpen: () -> Unit) {
    val ask = {
        // A phone whose screen lock was removed can't ask any more. Keeping its owner out would help nobody.
        if (activity.getSystemService<KeyguardManager>()?.isDeviceSecure == false) onOpen()
        else AppLock.ask(activity, "Open Muhasabah", onOpen)
    }
    LaunchedEffect(Unit) { ask() }
    Dialog({ activity.moveTaskToBack(true) }, DialogProperties(dismissOnClickOutside = false, usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        val window = (LocalView.current.parent as? DialogWindowProvider)?.window
        SideEffect { window?.let { WindowCompat.getInsetsController(it, it.decorView).isAppearanceLightStatusBars = false } }
        Deep(Modifier.fillMaxSize()) {
            Column(
                Modifier.align(Alignment.Center).padding(32.dp),
                Arrangement.spacedBy(24.dp, Alignment.CenterVertically), Alignment.CenterHorizontally,
            ) {
                FocusRing(1f, Modifier.size(180.dp)) { Icon(Icons.Rounded.Lock, null, Modifier.size(44.dp), tint = AppTheme.colors.goldLight) }
                Text("Muhasabah is locked", style = AppTheme.type.title)
                PrimaryButton("Unlock", ask)
            }
        }
    }
}
