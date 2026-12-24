package nl.restpartijen.app.core.network

import io.ktor.client.call.body
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.HttpRequestTimeoutException
import io.ktor.client.request.get
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.test.runTest
import java.net.ConnectException
import kotlin.coroutines.cancellation.CancellationException
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertSame

// One test per row of FTD §11.2 that reaches the app as an exception of Ktor (S3, #104).
class ApiCallTest {
    private val recorder = RecordingLogger()

    // The real client of the app, so expectSuccess turns an error status into an exception, as in a repository.
    private val clients = TestHttpClients()

    // A server that always gives this answer. The body is JSON unless the test says otherwise.
    private fun clientAnswering(
        status: HttpStatusCode,
        body: String,
        type: ContentType = ContentType.Application.Json,
    ) = clients.create { respond(body, status, headersOf(HttpHeaders.ContentType, type.toString())) }

    // A request that never gets an answer: the engine throws what Ktor throws in that case.
    private fun clientFailingWith(error: Throwable) = clients.create { throw error }

    @AfterTest
    fun closeClients() = clients.close()

    @Test
    fun turnsA400WithAFieldIntoAnHttpErrorWithThatField() = runTest {
        val client = clientAnswering(
            HttpStatusCode.BadRequest,
            """{"code":"VALIDATION_ERROR","message":"Quantity must be at least 1","field":"quantity"}""",
        )

        val result = apiCall { client.get("reservations").body<String>() }

        assertEquals(ApiResult.Failure(ApiError.Http(400, "Quantity must be at least 1", "quantity")), result)
    }

    // HttpTimeout throws this when the server is too slow. Thrown by the engine, so the test does not wait 15 s.
    @Test
    fun turnsATimeoutIntoANetworkError() = runTest {
        val client = clientFailingWith(HttpRequestTimeoutException("reservations", 15_000))

        val result = apiCall { client.get("reservations").body<String>() }

        assertEquals(ApiResult.Failure(ApiError.Network), result)
    }

    // Lonneke's plugin clears the session and passes the 401 on unchanged; this turns it into an error (A-27).
    @Test
    fun turnsA401IntoAnHttpErrorWithoutAField() = runTest {
        val client = clientAnswering(
            HttpStatusCode.Unauthorized,
            """{"code":"UNAUTHORIZED","message":"Missing or invalid token"}""",
        )

        val result = apiCall { client.get("reservations").body<String>() }

        assertEquals(ApiResult.Failure(ApiError.Http(401, "Missing or invalid token")), result)
    }

    @Test
    fun turnsA409IntoAnHttpErrorWithTheServerMessage() = runTest {
        val client = clientAnswering(
            HttpStatusCode.Conflict,
            """{"code":"CONFLICT","message":"Product is already reserved"}""",
        )

        val result = apiCall { client.get("reservations").body<String>() }

        assertEquals(ApiResult.Failure(ApiError.Http(409, "Product is already reserved")), result)
    }

    @Test
    fun turnsA500IntoAnHttpError() = runTest {
        val client = clientAnswering(
            HttpStatusCode.InternalServerError,
            """{"code":"INTERNAL_ERROR","message":"An error occurred"}""",
        )

        val result = apiCall { client.get("reservations").body<String>() }

        assertEquals(ApiResult.Failure(ApiError.Http(500, "An error occurred")), result)
    }

    // No server on the port: the request fails before any answer, like a time-out, but with another exception.
    @Test
    fun turnsARefusedConnectionIntoANetworkError() = runTest {
        val client = clientFailingWith(ConnectException("Connection refused"))

        val result = apiCall { client.get("reservations").body<String>() }

        assertEquals(ApiResult.Failure(ApiError.Network), result)
    }

    // An unknown path or something between app and server can answer without the API's JSON error body. The message
    // is then the description of the status, not the body: the body is not ours and can be a whole HTML page.
    @Test
    fun turnsAnErrorWithoutAJsonBodyIntoAnHttpErrorWithoutCrashing() = runTest {
        val client = clientAnswering(
            HttpStatusCode.NotFound,
            "<html><body>No such page</body></html>",
            ContentType.Text.Html,
        )

        val result = apiCall { client.get("no-such-path").body<String>() }

        assertEquals(ApiResult.Failure(ApiError.Http(404, "Not Found")), result)
    }

    // A proxy can answer with JSON of its own, without the code and message of the API.
    @Test
    fun turnsAnErrorWithAnotherJsonBodyIntoAnHttpErrorWithoutCrashing() = runTest {
        val client = clientAnswering(HttpStatusCode.BadGateway, """{"error":"upstream unavailable"}""")

        val result = apiCall { client.get("reservations").body<String>() }

        assertEquals(ApiResult.Failure(ApiError.Http(502, "Bad Gateway")), result)
    }

    // The server's message is English and never shown (§11.2); it goes to the log, and only with a logger: the app
    // passes one in debug only (debugModule, #96).
    @Test
    fun logsTheServerMessageOfAnError() = runTest {
        val client = clientAnswering(
            HttpStatusCode.BadRequest,
            """{"code":"VALIDATION_ERROR","message":"Quantity must be at least 1","field":"quantity"}""",
        )

        apiCall(recorder) { client.get("reservations").body<String>() }

        assertEquals(listOf("API error 400: Quantity must be at least 1 (field: quantity)"), recorder.lines)
    }

    @Test
    fun logsNothingForAGoodAnswer() = runTest {
        val client = clientAnswering(HttpStatusCode.OK, """{"id":1}""")

        apiCall(recorder) { client.get("reservations").body<String>() }

        assertEquals(emptyList(), recorder.lines)
    }

    // The API never redirects, and the client does not follow redirects, so a 3xx is an error like a 4xx (S-07).
    @Test
    fun turnsARedirectIntoAnHttpError() = runTest {
        val client = clients.create {
            respond(
                "<html><body>Moved</body></html>",
                HttpStatusCode.Found,
                headersOf(
                    HttpHeaders.ContentType to listOf(ContentType.Text.Html.toString()),
                    HttpHeaders.Location to listOf("https://elsewhere.example.test/reservations"),
                ),
            )
        }

        val result = apiCall { client.get("reservations").body<String>() }

        assertEquals(ApiResult.Failure(ApiError.Http(302, "Found")), result)
    }

    // A cancelled coroutine must stop, not become an error result (S-07).
    @Test
    fun passesACancellationThroughUnchanged() = runTest {
        val cancellation = CancellationException("cancelled")

        val thrown = assertFailsWith<CancellationException> { apiCall { throw cancellation } }

        assertSame(cancellation, thrown)
    }
}
