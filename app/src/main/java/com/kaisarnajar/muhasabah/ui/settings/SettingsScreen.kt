package com.kaisarnajar.muhasabah.ui.settings

import android.Manifest
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kaisarnajar.muhasabah.BuildConfig
import com.kaisarnajar.muhasabah.data.DeviceState
import com.kaisarnajar.muhasabah.data.User
import com.kaisarnajar.muhasabah.domain.CALCULATION_METHODS
import com.kaisarnajar.muhasabah.domain.Prayer
import com.kaisarnajar.muhasabah.domain.appDate
import com.kaisarnajar.muhasabah.ui.LocalContainer
import com.kaisarnajar.muhasabah.ui.LocalSnackbar
import com.kaisarnajar.muhasabah.ui.OnVisible
import com.kaisarnajar.muhasabah.ui.components.Band
import com.kaisarnajar.muhasabah.ui.components.Field
import com.kaisarnajar.muhasabah.ui.components.GroupTitle
import com.kaisarnajar.muhasabah.ui.components.ItemRow
import com.kaisarnajar.muhasabah.ui.components.QuietText
import com.kaisarnajar.muhasabah.ui.components.SwitchRow
import com.kaisarnajar.muhasabah.ui.components.TopBar
import com.kaisarnajar.muhasabah.ui.forms.Confirm
import com.kaisarnajar.muhasabah.ui.forms.Editor
import com.kaisarnajar.muhasabah.ui.forms.Sentences
import com.kaisarnajar.muhasabah.ui.forms.rememberSaver
import com.kaisarnajar.muhasabah.ui.lock.AppLock
import com.kaisarnajar.muhasabah.ui.nav.LocalNavigator
import com.kaisarnajar.muhasabah.ui.theme.Space
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen() {
    val container = LocalContainer.current
    val activity = LocalActivity.current as? FragmentActivity
    val snackbar = LocalSnackbar.current
    val scope = rememberCoroutineScope()
    val session by container.session.session.collectAsStateWithLifecycle()
    val device by container.device.state.collectAsStateWithLifecycle(DeviceState())
    var editingProfile by rememberSaveable { mutableStateOf(false) }
    var editingTimes by rememberSaveable { mutableStateOf(false) }
    var signingOut by rememberSaveable { mutableStateOf(false) }
    // The reminder that waits for the permission.
    var wanted by rememberSaveable { mutableStateOf<Prayer?>(null) }
    var allowed by remember { mutableStateOf(container.notifier.allowed) }
    var exact by remember { mutableStateOf(container.alarms.canBeExact) }
    val user = session?.user ?: return
    fun say(text: String) = scope.launch { snackbar.showSnackbar(text) }
    fun remind(prayer: Prayer, on: Boolean) = container.scope.launch {
        container.device.update { it.copy(reminders = if (on) it.reminders + prayer else it.reminders - prayer) }
        container.home.prayerTimes.run { if (get() == null) refresh() }
        container.reminders.schedule()
    }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        allowed = container.notifier.allowed
        if (granted) wanted?.let { remind(it, true) } else say("Reminders need the permission to show notifications.")
        wanted = null
    }
    OnVisible {
        allowed = container.notifier.allowed
        exact = container.alarms.canBeExact
        container.account.refreshUser()
    }

    Column(Modifier.fillMaxSize()) {
        Band { TopBar("Settings", LocalNavigator.current.back) }
        Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = Space.margin).padding(bottom = Space.group)) {
            GroupTitle("Profile")
            ItemRow(user.name, details = "${user.email}\nMember since ${memberSince(user)}", onClick = { editingProfile = true }, maxLines = 3) {
                TextButton({ editingProfile = true }) { Text("Edit") }
            }
            GroupTitle("Prayer times")
            ItemRow(
                user.settings.locationName ?: if (user.settings.latitude == null) "No place set" else "${user.settings.latitude}, ${user.settings.longitude}",
                details = CALCULATION_METHODS[user.settings.calculationMethod], onClick = { editingTimes = true },
            ) { TextButton({ editingTimes = true }) { Text("Edit") } }

            GroupTitle("Reminders on this phone")
            if (user.settings.latitude == null) QuietText("Set your place first, so the times are known.", Modifier.padding(vertical = 8.dp))
            Prayer.entries.forEach { prayer ->
                SwitchRow(prayer.habit, prayer in device.reminders && allowed, enabled = user.settings.latitude != null) { on ->
                    when {
                        !on || allowed -> remind(prayer, on)
                        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU -> {
                            wanted = prayer
                            permission.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                        else -> say("Turn on notifications for Muhasabah in Android's settings.")
                    }
                }
            }
            if (device.reminders.isNotEmpty() && !exact && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                ItemRow("Reminders may come late", details = "Android may hold them back for up to an hour. Allow exact alarms to get them on time.", maxLines = 3) {
                    TextButton({
                        runCatching { activity?.startActivity(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, "package:${BuildConfig.APPLICATION_ID}".toUri())) }
                    }) { Text("Allow") }
                }
            }

            GroupTitle("Privacy")
            SwitchRow("Lock the app", device.appLock, details = "Ask for your fingerprint, face or screen lock, and hide the app's content in the list of recent apps.") { on ->
                when {
                    activity == null -> Unit
                    !AppLock.available(activity) -> say("Set a screen lock on your phone first.")
                    else -> AppLock.ask(activity, if (on) "Lock Muhasabah" else "Remove the lock") {
                        container.scope.launch { container.device.update { it.copy(appLock = on) } }
                    }
                }
            }
            GroupTitle("About")
            ItemRow("Muhasabah ${BuildConfig.VERSION_NAME}", details = "Fonts: Source Serif 4 and Poppins, under the SIL Open Font License, and AlQuran IndoPak by QuranWBW.", maxLines = 3)
            TextButton({ signingOut = true }, Modifier.padding(top = 16.dp)) { Text("Sign out") }
        }
    }
    if (editingProfile) ProfileEditor(user) { editingProfile = false }
    if (editingTimes) PrayerSettingsEditor { editingTimes = false }
    if (signingOut) {
        Confirm(
            "Sign out?", "What is saved on this phone is removed: the offline copy, reminders and the app lock. Your data stays in your account.",
            "Sign out", { signingOut = false },
        ) { container.scope.launch { container.session.signOut() } }
    }
}

private fun memberSince(user: User): String = user.createdAt.appDate().format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH))

@Composable
private fun ProfileEditor(user: User, onClose: () -> Unit) {
    val account = LocalContainer.current.account
    val saver = rememberSaver()
    var name by rememberSaveable { mutableStateOf(user.name) }
    var email by rememberSaveable { mutableStateOf(user.email) }
    Editor("Edit profile", saver, name != user.name || email != user.email, {
        val problems = listOfNotNull(
            ("name" to "Enter your name.").takeIf { name.isBlank() }, ("email" to "Enter your email address.").takeIf { email.isBlank() },
        )
        if (problems.isNotEmpty()) saver.reject(*problems.toTypedArray()) else saver.save(onClose) { account.saveProfile(name.trim(), email.trim()) }
    }, onClose) {
        Field(name, { name = it }, "Name", error = saver.problem("name"), keyboard = Sentences)
        Field(email, { email = it }, "Email", error = saver.problem("email"), keyboard = KeyboardOptions(keyboardType = KeyboardType.Email))
        QuietText("You sign in with this address, on the website too.")
    }
}
