package com.kaisarnajar.muhasabah.ui

import android.os.Looper
import androidx.activity.ComponentActivity
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextReplacement
import androidx.test.core.app.ApplicationProvider
import androidx.work.Configuration
import androidx.work.WorkManager
import com.kaisarnajar.muhasabah.AppContainer
import com.kaisarnajar.muhasabah.data.TokenCipher
import com.kaisarnajar.muhasabah.ui.nav.AppRoot
import com.kaisarnajar.muhasabah.ui.theme.MuhasabahTheme
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.robolectric.Shadows.shadowOf

/** Presses and types in the whole app, as a person would. */
abstract class AppTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()
    protected lateinit var container: AppContainer

    private val plain = object : TokenCipher {
        override fun encrypt(text: String) = text
        override fun decrypt(text: String) = text
    }

    protected fun open(server: String, prepare: AppContainer.() -> Unit = {}) {
        runCatching { WorkManager.initialize(ApplicationProvider.getApplicationContext(), Configuration.Builder().build()) }
        container = AppContainer(ApplicationProvider.getApplicationContext(), server, plain).apply(prepare)
        runBlocking {
            // The files outlive a single test.
            container.session.signOut()
            container.start()
        }
        rule.setContent {
            CompositionLocalProvider(LocalContainer provides container) { MuhasabahTheme { AppRoot() } }
        }
    }

    protected fun until(condition: () -> Boolean) = rule.waitUntil(10_000) {
        // Robolectric runs what is queued for the main thread only when told to.
        shadowOf(Looper.getMainLooper()).idle()
        condition()
    }
    protected fun shown(matcher: SemanticsMatcher) = rule.onAllNodes(matcher).fetchSemanticsNodes().isNotEmpty()
    protected fun waitFor(matcher: SemanticsMatcher) = until { shown(matcher) }

    /** The topmost match, which is in the open form or menu if there is one. */
    protected fun press(matcher: SemanticsMatcher) {
        waitFor(matcher)
        val node = rule.onAllNodes(matcher).onLast()
        runCatching { node.performScrollTo() }
        node.performClick()
    }
    protected fun press(text: String) = press(button(text))
    protected fun pressIcon(label: String) = press(hasContentDescription(label))
    protected fun button(text: String) = hasText(text) and SemanticsMatcher.keyIsDefined(SemanticsActions.OnClick)
    protected fun field(label: String) = hasText(label) and hasSetTextAction()

    protected fun type(label: String, text: String) {
        waitFor(field(label))
        val node = rule.onNode(field(label))
        runCatching { node.performScrollTo() }
        node.performTextReplacement(text)
    }

    /** Scrolls the list until the match is on screen. */
    protected fun find(matcher: SemanticsMatcher) = until {
        shown(matcher) || runCatching { rule.onAllNodes(hasScrollToNodeAction()).onLast().performScrollToNode(matcher) }.isSuccess
    }

    protected fun signIn(email: String = "me@example.com", password: String = "right") {
        type("Email", email)
        type("Password", password)
        press("Sign in")
    }
}
