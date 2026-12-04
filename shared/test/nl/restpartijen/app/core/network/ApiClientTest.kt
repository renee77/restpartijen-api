package nl.restpartijen.app.core.network

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.logging.Logger
import io.ktor.client.request.get
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.test.runTest
import nl.restpartijen.app.core.session.FakeSessionStore
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals

// ApiClient is the only way a repository reaches the API (A-34). Each outcome is tested in ApiCallTest; these tests
// only check that call() runs the request on its own client and hands it to apiCall with its own logger.
class ApiClientTest {
    private class RecordingLogger : Logger {
        val lines = mutableListOf<String>()

        override fun log(message: String) {
            lines += message
        }
    }

    private val recorder = RecordingLogger()

    private val clients = mutableListOf<HttpClient>()

    // The real client of the app, behind a server that always gives this answer.
    private fun httpClientAnswering(status: HttpStatusCode, body: String) = createHttpClient(
        MockEngine {
            respond(body, status, headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()))
        },
        FakeSessionStore(),
    ).also { clients += it }

    // ApiClient keeps its HttpClient private, so the test closes the one it passed in, and its engine.
    @AfterTest
    fun closeClients() {
        clients.forEach {
            it.close()
            it.engine.close()
        }
    }

    @Test
    fun givesTheBodyOfAGoodAnswer() = runTest {
        val api = ApiClient(httpClientAnswering(HttpStatusCode.OK, """{"id":1}"""))

        val result = api.call { get("products").body<String>() }

        assertEquals(ApiResult.Success("""{"id":1}"""), result)
    }

    @Test
    fun turnsAnErrorStatusIntoAFailure() = runTest {
        val api = ApiClient(
            httpClientAnswering(HttpStatusCode.NotFound, """{"code":"NOT_FOUND","message":"Product not found"}"""),
        )

        val result = api.call { get("products/7").body<String>() }

        assertEquals(ApiResult.Failure(ApiError.Http(404, "Product not found", null)), result)
    }

    @Test
    fun logsTheServerMessageWithItsLogger() = runTest {
        val api = ApiClient(
            httpClientAnswering(HttpStatusCode.NotFound, """{"code":"NOT_FOUND","message":"Product not found"}"""),
            recorder,
        )

        api.call { get("products/7").body<String>() }

        assertEquals(listOf("API error 404: Product not found"), recorder.lines)
    }
}
