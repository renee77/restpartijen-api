package nl.restpartijen.app.core.network

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.ClientRequestException
import io.ktor.client.plugins.logging.Logger
import io.ktor.client.plugins.logging.Logging
import io.ktor.client.plugins.pluginOrNull
import io.ktor.client.request.HttpRequestData
import io.ktor.client.request.get
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import io.ktor.http.headersOf
import kotlinx.coroutines.test.runTest
import nl.restpartijen.app.core.model.Role
import nl.restpartijen.app.core.model.Session
import nl.restpartijen.app.core.session.FakeSessionStore
import java.io.IOException
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

// Request logging only in debug, without token or body (FTD §16.6, #96).
class HttpClientLoggingTest {
    // Collects every logged line, the way Ktor tests its own log format (OkHttpFormatTest, Ktor 3.6.0).
    private class RecordingLogger : Logger {
        val lines = mutableListOf<String>()

        override fun log(message: String) {
            lines += message.lines()
        }
    }

    private val recorder = RecordingLogger()

    // The last request that reached the engine, so a test can check what was really sent.
    private var lastRequest: HttpRequestData? = null

    private val clients = mutableListOf<HttpClient>()

    private fun clientAnswering(
        status: HttpStatusCode = HttpStatusCode.OK,
        body: String = "{}",
        session: Session? = null,
        logger: Logger? = recorder,
    ) = createHttpClient(
        MockEngine { request ->
            lastRequest = request
            respond(body, status, headersOf(HttpHeaders.ContentType, "application/json"))
        },
        FakeSessionStore(session),
        logger = logger,
    ).also { clients += it }

    // The client does not close an engine it was given (manageEngine = false), so close both.
    @AfterTest
    fun closeClients() {
        clients.forEach {
            it.close()
            it.engine.close()
        }
    }

    private fun log() = recorder.lines.joinToString("\n")

    @Test
    fun logsOneLineOutAndOneLineBack() = runTest {
        clientAnswering().get("products")

        assertEquals(2, recorder.lines.size, log())
        assertEquals("--> GET ${ApiConfig.BASE_URL}products", recorder.lines[0])
        assertTrue(recorder.lines[1].startsWith("<-- 200 OK ${ApiConfig.BASE_URL}products ("), recorder.lines[1])
    }

    // The worst leaks: the token in a header, the password in a request body, a token in a response body.
    @Test
    fun neverLogsTheTokenOrABody() = runTest {
        val client = clientAnswering(
            body = """{"token":"token-from-server"}""",
            session = Session(token = "secret-token", role = Role.COLLECTOR, supplierId = null),
        )

        client.post("auth/login") {
            contentType(ContentType.Application.Json)
            setBody("""{"email":"a@example.test","password":"secret-password"}""")
        }

        // The token was really sent, so its absence in the log below proves something.
        assertEquals("Bearer secret-token", lastRequest?.headers?.get(HttpHeaders.Authorization))
        // Logging works, so the missing secrets below are a real result and not an empty log. The exact line count
        // is logsOneLineOutAndOneLineBack's job; checking it here would fail first and hide which secret leaked.
        assertTrue(recorder.lines.isNotEmpty(), "nothing was logged")
        listOf("secret-token", "secret-password", "token-from-server", "Bearer").forEach {
            assertFalse(log().contains(it), "'$it' is in the log:\n${log()}")
        }
    }

    // Errors are what you most want to see in the log; expectSuccess turns them into exceptions.
    @Test
    fun logsAnErrorResponseWithoutItsBody() = runTest {
        val client = clientAnswering(HttpStatusCode.Unauthorized, """{"code":"UNAUTHORIZED","message":"No"}""")

        assertFailsWith<ClientRequestException> { client.get("reservations") }

        assertEquals(2, recorder.lines.size, log())
        assertEquals("--> GET ${ApiConfig.BASE_URL}reservations", recorder.lines[0])
        assertTrue(recorder.lines[1].startsWith("<-- 401 Unauthorized ${ApiConfig.BASE_URL}reservations ("), log())
        assertFalse(log().contains("UNAUTHORIZED"), "the error body is in the log:\n${log()}")
    }

    // A request without an answer (no network, time-out) still shows what was sent, then why it failed.
    @Test
    fun logsARequestThatGetsNoAnswer() = runTest {
        val client = createHttpClient(
            MockEngine { throw IOException("no network") },
            FakeSessionStore(),
            logger = recorder,
        ).also { clients += it }

        assertFailsWith<IOException> { client.get("products") }

        assertEquals(2, recorder.lines.size, log())
        assertEquals("--> GET ${ApiConfig.BASE_URL}products", recorder.lines[0])
        assertTrue(recorder.lines[1].startsWith("<-- HTTP FAILED: "), log())
    }

    // No logger is what a release build gets: then the plugin is not installed at all (OWASP MASTG-BEST-0002).
    @Test
    fun installsNoLoggingWithoutALogger() {
        assertNull(clientAnswering(logger = null).pluginOrNull(Logging))
    }
}
