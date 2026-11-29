package nl.restpartijen.app.core.network

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.ClientRequestException
import io.ktor.client.plugins.logging.Logger
import io.ktor.client.plugins.logging.Logging
import io.ktor.client.plugins.pluginOrNull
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

    private val logger = RecordingLogger()

    private val clients = mutableListOf<HttpClient>()

    private fun clientAnswering(
        status: HttpStatusCode = HttpStatusCode.OK,
        body: String = "{}",
        session: Session? = null,
        logger: Logger? = this.logger,
    ) = createHttpClient(
        MockEngine { respond(body, status, headersOf(HttpHeaders.ContentType, "application/json")) },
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

    @Test
    fun logsOneLineOutAndOneLineBack() = runTest {
        clientAnswering().get("products")

        assertEquals(2, logger.lines.size, "lines: ${logger.lines}")
        assertEquals("--> GET ${ApiConfig.BASE_URL}products", logger.lines[0])
        assertTrue(logger.lines[1].startsWith("<-- 200 OK ${ApiConfig.BASE_URL}products ("), logger.lines[1])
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

        val log = logger.lines.joinToString("\n")
        // Logging works, so the missing secrets below are a real result and not an empty log.
        assertEquals(2, logger.lines.size, log)
        listOf("secret-token", "secret-password", "token-from-server", "Bearer").forEach {
            assertFalse(log.contains(it), "'$it' is in the log:\n$log")
        }
    }

    // Errors are what you most want to see in the log; expectSuccess turns them into exceptions.
    @Test
    fun logsAnErrorResponseToo() = runTest {
        val client = clientAnswering(HttpStatusCode.Unauthorized, """{"code":"UNAUTHORIZED","message":"No"}""")

        assertFailsWith<ClientRequestException> { client.get("reservations") }

        assertTrue(
            logger.lines.last().startsWith("<-- 401 Unauthorized ${ApiConfig.BASE_URL}reservations ("),
            "lines: ${logger.lines}",
        )
    }

    // No logger is what a release build gets: then the plugin is not installed at all (OWASP MASTG-BEST-0002).
    @Test
    fun installsNoLoggingWithoutALogger() {
        assertNull(clientAnswering(logger = null).pluginOrNull(Logging))
    }
}
