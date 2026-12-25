package com.kaisarnajar.muhasabah.ui

import android.os.Looper
import androidx.activity.ComponentActivity
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelected
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.test.core.app.ApplicationProvider
import androidx.work.Configuration
import androidx.work.WorkManager
import com.kaisarnajar.muhasabah.AppContainer
import com.kaisarnajar.muhasabah.data.AppJson
import com.kaisarnajar.muhasabah.data.TokenCipher
import com.kaisarnajar.muhasabah.ui.nav.AppRoot
import com.kaisarnajar.muhasabah.ui.theme.MuhasabahTheme
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import mockwebserver3.Dispatcher
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import mockwebserver3.RecordedRequest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.Instant
import java.util.concurrent.CopyOnWriteArrayList

/** The whole app, pressed as a person would, against a small stand-in for the server. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(application = android.app.Application::class, sdk = [35], qualifiers = "w411dp-h891dp-xhdpi")
class AppFlowTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    private val server = MockWebServer()
    private var dashboard = AppJson.parseToJsonElement(javaClass.getResource("/dashboard.json")!!.readText()).jsonObject
    private val requests = CopyOnWriteArrayList<Pair<String, JsonObject>>()
    private lateinit var container: AppContainer

    private val plain = object : TokenCipher {
        override fun encrypt(text: String) = text
        override fun decrypt(text: String) = text
    }

    @Before
    fun setUp() {
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest) = answer(request.method, request.url.encodedPath.removePrefix("/api/v1/"), request.body?.utf8())
        }
        server.start()
        runCatching { WorkManager.initialize(ApplicationProvider.getApplicationContext(), Configuration.Builder().build()) }
        container = AppContainer(ApplicationProvider.getApplicationContext(), server.url("/").toString(), plain)
        container.clock.moveTo(Instant.parse("2026-12-25T13:00:00Z"))
        runBlocking {
            // The files outlive a single test.
            container.session.signOut()
            container.start()
        }
        rule.setContent {
            CompositionLocalProvider(LocalContainer provides container) { MuhasabahTheme { AppRoot() } }
        }
    }

    @After
    fun tearDown() = server.close()

    private fun json(code: Int, body: JsonElement) = MockResponse(code, body = body.toString())
    private fun JsonObject.with(vararg changes: Pair<String, JsonElement>) = JsonObject(this + changes)

    private fun answer(method: String, path: String, body: String?): MockResponse {
        val sent = body?.takeIf { it.isNotEmpty() }?.let { AppJson.parseToJsonElement(it).jsonObject } ?: JsonObject(emptyMap())
        if (method != "GET") requests += "$method $path" to sent
        val created = sent.with("id" to JsonPrimitive(900), "createdAt" to JsonPrimitive("2026-12-25T13:00:00Z"))
        return when {
            path == "auth/login" && sent["password"]?.jsonPrimitive?.content != "right" ->
                json(401, AppJson.parseToJsonElement("""{"error":{"code":"INVALID_CREDENTIALS","message":"Wrong email or password."}}"""))
            path == "auth/login" -> json(
                200, JsonObject(mapOf("token" to JsonPrimitive("t"), "expiresAt" to JsonPrimitive("2027-01-24T13:00:00Z"), "user" to dashboard["user"]!!)),
            )
            path == "dashboard" -> json(200, dashboard)
            path.startsWith("spiritual/days/") && method == "PUT" -> {
                val id = path.substringAfterLast('/').toInt()
                val status = sent["status"]!!.jsonPrimitive.content
                val day = dashboard["spiritual"]!!.jsonObject
                val habits = day["habits"]!!.jsonArray.map { it.jsonObject }.map {
                    if (it["id"]!!.jsonPrimitive.content != "$id") it
                    else it.with("isCompleted" to JsonPrimitive(status != "NONE"), "prayedWithJamaat" to JsonPrimitive(status == "JAMAAT"))
                }
                dashboard = dashboard.with("spiritual" to day.with("habits" to JsonArray(habits)))
                json(200, dashboard["spiritual"]!!)
            }
            path == "tasks" && method == "POST" -> json(201, created.with("isCompleted" to JsonPrimitive(false), "targetDate" to JsonPrimitive("2026-12-25")))
            method == "POST" -> json(201, created)
            else -> json(200, AppJson.parseToJsonElement("""{"items":[],"page":1,"pageSize":200,"total":0}"""))
        }
    }

    private fun until(condition: () -> Boolean) = rule.waitUntil(10_000) {
        // Robolectric runs what is queued for the main thread only when told to.
        shadowOf(Looper.getMainLooper()).idle()
        condition()
    }
    private fun shown(matcher: SemanticsMatcher) = rule.onAllNodes(matcher).fetchSemanticsNodes().isNotEmpty()
    private fun waitFor(matcher: SemanticsMatcher) = until { shown(matcher) }
    private fun press(matcher: SemanticsMatcher) {
        waitFor(matcher)
        rule.onNode(matcher).performClick()
    }
    private fun button(text: String) = hasText(text) and SemanticsMatcher.keyIsDefined(SemanticsActions.OnClick)
    private fun type(label: String, text: String) {
        waitFor(hasText(label) and hasSetTextAction())
        rule.onNode(hasText(label) and hasSetTextAction()).performTextInput(text)
    }
    private fun sent(call: String): JsonObject {
        until { requests.any { it.first == call } }
        return requests.single { it.first == call }.second
    }

    private fun signIn(password: String = "right") {
        type("Email", "me@example.com")
        type("Password", password)
        press(button("Sign in"))
    }

    @Test
    fun `a wrong password is explained, the right one opens Home`() {
        signIn("wrong")
        waitFor(hasText("Wrong email or password."))
        rule.onNode(hasText("Password") and hasSetTextAction()).performTextReplacement("right")
        press(button("Sign in"))
        waitFor(hasText("Today's prayers"))
    }

    @Test
    fun `a prayer is checked in from Home`() {
        signIn()
        press(hasContentDescription("Asr", substring = true) and SemanticsMatcher.keyIsDefined(SemanticsActions.OnClick) and hasContentDescription("3:35", substring = true))
        press(hasContentDescription("Asr: Individual"))
        waitFor(hasContentDescription("Asr: Individual") and isSelected())
        until { requests.any { it.first.startsWith("PUT spiritual/days/2026-12-25/habits/") } }
        assertEquals("INDIVIDUAL", requests.last { it.first.startsWith("PUT") }.second["status"]!!.jsonPrimitive.content)
    }

    @Test
    fun `an expense is added from Home, and a missing amount is asked for`() {
        signIn()
        press(hasContentDescription("Add something"))
        press(button("Expense or income"))
        type("What for", "Tea")
        press(button("Save"))
        assertTrue(requests.none { it.first == "POST transactions" })
        type("Amount", "12.50")
        press(button("Save"))
        val body = sent("POST transactions")
        assertEquals("12.50", body["amount"]!!.jsonPrimitive.content)
        assertEquals("2026-12-25", body["date"]!!.jsonPrimitive.content)
        until { !shown(hasText("New transaction")) }
    }

    @Test
    fun `a task is added from its tab and appears in the list`() {
        signIn()
        press(button("Tasks"))
        press(hasContentDescription("Add task"))
        type("Task", "Call home")
        press(button("Save"))
        assertEquals("Call home", sent("POST tasks")["title"]!!.jsonPrimitive.content)
        waitFor(hasText("Call home") and !hasSetTextAction())
    }
}
