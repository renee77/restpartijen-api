package nl.restpartijen.app.core.network

import io.ktor.client.call.body
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.ClientRequestException
import io.ktor.client.plugins.HttpTimeoutCapability
import io.ktor.client.plugins.RedirectResponseException
import io.ktor.client.request.HttpRequestData
import io.ktor.client.request.get
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.URLBuilder
import io.ktor.http.URLProtocol
import io.ktor.http.Url
import io.ktor.http.headersOf
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.Serializable
import nl.restpartijen.app.core.model.Role
import nl.restpartijen.app.core.model.Session
import nl.restpartijen.core.error.ErrorCode
import nl.restpartijen.core.error.ErrorResponse
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull

class HttpClientTest {
    // Test-only body; the real DTOs come with the repositories.
    @Serializable
    private data class Item(val id: Long, val name: String)

    private val session = Session(token = "test-token", role = Role.COLLECTOR, supplierId = null)

    // The last request that reached the engine; the tests look at its URL and headers.
    private var lastRequest: HttpRequestData? = null

    private val clients = TestHttpClients()

    private fun clientAnswering(
        status: HttpStatusCode = HttpStatusCode.OK,
        body: String = "{}",
        session: Session? = null,
    ) = clients.create(session) { request ->
        lastRequest = request
        respond(
            content = body,
            status = status,
            headers = headersOf(HttpHeaders.ContentType, "application/json"),
        )
    }

    @AfterTest
    fun closeClients() = clients.close()

    private fun authorization() = lastRequest?.headers?.get(HttpHeaders.Authorization)

    @Test
    fun readsAGoodResponseAndIgnoresUnknownFields() = runTest {
        val client = clientAnswering(body = """{"id":1,"name":"Cheese","extra":"new"}""")

        val item: Item = client.get("items/1").body()

        assertEquals(Item(id = 1, name = "Cheese"), item)
    }

    // The error body stays readable after the exception, so the conversion to ApiResult (A-22) can read it.
    @Test
    fun throwsOnAClientErrorWithAReadableErrorBody() = runTest {
        val client = clientAnswering(HttpStatusCode.NotFound, """{"code":"NOT_FOUND","message":"Item not found"}""")

        val error = assertFailsWith<ClientRequestException> { client.get("items/9") }

        assertEquals(ErrorResponse(ErrorCode.NOT_FOUND, "Item not found"), error.response.body<ErrorResponse>())
    }

    // The client holds no address of its own: it sends to the host it was given (testApiConfig here, the
    // emulator's address in the Android app). The URL is written out, so the port and the path are checked too.
    @Test
    fun sendsARelativePathToTheApiAddressItWasGiven() = runTest {
        clientAnswering().get("products")

        assertEquals("https://api.example.test:8443/api/v1/products", lastRequest?.url.toString())
    }

    // The time-outs of the quality scenario "Geen netwerk": 5 s to connect, 15 s for the whole request (FTD §8.7).
    // HttpTimeout hands them to the engine with every request, so the test reads them there instead of waiting.
    @Test
    fun givesEveryRequestTheTimeoutsOfTheApp() = runTest {
        clientAnswering().get("products")

        val timeouts = lastRequest?.getCapabilityOrNull(HttpTimeoutCapability)
        assertEquals(5_000, timeouts?.connectTimeoutMillis)
        assertEquals(15_000, timeouts?.requestTimeoutMillis)
    }

    // SessionAuthorization itself is tested in SessionAuthorizationTest; these two check that it is installed
    // with the API host as allowedHost.
    @Test
    fun sendsTheTokenToTheApi() = runTest {
        clientAnswering(session = session).get("products")

        assertEquals("Bearer test-token", authorization())
    }

    // The API never redirects, so the client must report a redirect as an error instead of following it.
    @Test
    fun doesNotFollowARedirect() = runTest {
        var requests = 0
        val client = clients.create(session) {
            requests++
            respond(
                content = "",
                status = HttpStatusCode.Found,
                headers = headersOf(HttpHeaders.Location, "https://other.example.test/products"),
            )
        }

        assertFailsWith<RedirectResponseException> { client.get("products") }
        assertEquals(1, requests)
    }

    @Test
    fun sendsNoTokenToAnotherHost() = runTest {
        clientAnswering(session = session).get("https://other.example.test/products")

        assertNull(authorization())
    }

    // The same host and port as the API, but the other protocol: http if the API is https, and the other way round.
    // Built from testApiConfig, so the test keeps working if the protocol of the API changes.
    @Test
    fun sendsNoTokenOverTheOtherProtocol() = runTest {
        val apiUrl = Url(testApiConfig.baseUrl)
        val otherProtocol = if (apiUrl.protocol == URLProtocol.HTTPS) URLProtocol.HTTP else URLProtocol.HTTPS
        val otherUrl = URLBuilder(apiUrl).apply { protocol = otherProtocol }.buildString()

        clientAnswering(session = session).get("${otherUrl}products")

        assertNull(authorization())
    }
}
