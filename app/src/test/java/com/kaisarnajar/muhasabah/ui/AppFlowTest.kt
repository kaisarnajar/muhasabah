package com.kaisarnajar.muhasabah.ui

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelected
import androidx.compose.ui.test.performSemanticsAction
import com.kaisarnajar.muhasabah.data.AppJson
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
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.Instant
import java.util.concurrent.CopyOnWriteArrayList

/** The whole app, pressed as a person would, against a small stand-in for the server. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(application = android.app.Application::class, sdk = [35], qualifiers = "w411dp-h891dp-xhdpi")
class AppFlowTest : AppTest() {
    private val server = MockWebServer()
    private var dashboard = AppJson.parseToJsonElement(javaClass.getResource("/dashboard.json")!!.readText()).jsonObject
    private var goal = dashboard["topGoal"]!!.jsonObject
    private val requests = CopyOnWriteArrayList<Pair<String, JsonObject>>()

    @Before
    fun setUp() {
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest) = answer(request.method, request.url.encodedPath.removePrefix("/api/v1/"), request.body?.utf8())
        }
        server.start()
        open(server.url("/").toString()) { clock.moveTo(Instant.parse("2026-12-25T13:00:00Z")) }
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
            path == "goals" && method == "GET" ->
                json(200, JsonObject(mapOf("items" to JsonArray(listOf(goal)), "page" to JsonPrimitive(1), "pageSize" to JsonPrimitive(200), "total" to JsonPrimitive(1))))
            path == "goals/1" -> json(200, goal.with(*sent.toList().toTypedArray()).also { goal = it })
            path == "tasks" && method == "POST" -> json(201, created.with("isCompleted" to JsonPrimitive(false), "targetDate" to JsonPrimitive("2026-12-25")))
            method == "POST" -> json(201, created)
            else -> json(200, AppJson.parseToJsonElement("""{"items":[],"page":1,"pageSize":200,"total":0}"""))
        }
    }

    private fun sent(call: String): JsonObject {
        until { requests.any { it.first == call } }
        return requests.single { it.first == call }.second
    }

    @Test
    fun `a wrong password is explained, the right one opens Home`() {
        signIn(password = "wrong")
        waitFor(hasText("Wrong email or password."))
        type("Password", "right")
        press("Sign in")
        waitFor(hasContentDescription("Alerts", substring = true))
    }

    @Test
    fun `a prayer is checked in from Home`() {
        signIn()
        press(hasContentDescription("Asr", substring = true) and SemanticsMatcher.keyIsDefined(SemanticsActions.OnClick) and hasContentDescription("3:35", substring = true))
        press(hasContentDescription("Asr: Prayed alone"))
        waitFor(hasContentDescription("Asr: Prayed alone") and isSelected())
        until { requests.any { it.first.startsWith("PUT spiritual/days/2026-12-25/habits/") } }
        assertEquals("INDIVIDUAL", requests.last { it.first.startsWith("PUT") }.second["status"]!!.jsonPrimitive.content)
    }

    @Test
    fun `the progress of the leading goal is changed from Home`() {
        signIn()
        press("Update progress")
        rule.onNode(hasContentDescription("Progress of", substring = true)).performSemanticsAction(SemanticsActions.SetProgress) { it(80f) }
        press("Save progress")
        assertEquals("80", sent("PATCH goals/1")["progress"]!!.jsonPrimitive.content)
        waitFor(hasContentDescription("80 percent done"))
    }

    @Test
    fun `an expense is added from Home, and a missing amount is asked for`() {
        signIn()
        pressIcon("Add something")
        press("Expense or income")
        type("What for", "Tea")
        press("Save")
        assertTrue(requests.none { it.first == "POST transactions" })
        type("Amount", "12.50")
        press("Save")
        val body = sent("POST transactions")
        assertEquals("12.50", body["amount"]!!.jsonPrimitive.content)
        assertEquals("2026-12-25", body["date"]!!.jsonPrimitive.content)
        until { !shown(hasText("New transaction")) }
    }

    @Test
    fun `a task is added from its tab and appears in the list`() {
        signIn()
        press("Tasks")
        pressIcon("Add task")
        type("Task", "Call home")
        press("Save")
        assertEquals("Call home", sent("POST tasks")["title"]!!.jsonPrimitive.content)
        waitFor(hasText("Call home") and !hasSetTextAction())
    }
}
