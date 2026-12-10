package nl.restpartijen.app.core.network

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.request.HttpRequestData
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.URLProtocol
import kotlinx.coroutines.test.runTest
import nl.restpartijen.app.core.model.Role
import nl.restpartijen.app.core.model.Session
import nl.restpartijen.app.core.session.FakeSessionStore
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class SessionAuthorizationTest {
    private val session = Session(token = "test-token", role = Role.COLLECTOR, supplierId = null)

    // The last request that reached the engine; the tests look at its headers.
    private var lastRequest: HttpRequestData? = null

    // Every client that a test makes, so that @AfterTest can close them all.
    private val clients = mutableListOf<HttpClient>()

    @AfterTest
    fun closeClients() {
        // A client made from an engine instance does not close that engine itself, so we close both.
        clients.forEach {
            it.close()
            it.engine.close()
        }
    }

    // Creates a client with the SessionAuthorization plugin installed and a given session store.
    private fun clientWith(
        store: FakeSessionStore,
        host: String? = null,
        protocol: URLProtocol? = null,
        port: Int? = null,
    ) = HttpClient(
        MockEngine { request ->
            lastRequest = request
            respond(content = "", status = HttpStatusCode.OK)
        },
    ) {
        install(SessionAuthorization) {
            sessionStore = store
            allowedHost = host
            allowedProtocol = protocol
            allowedPort = port
        }
    }.also { clients += it }

    private fun authorization() = lastRequest?.headers?.get(HttpHeaders.Authorization)

    @Test
    fun sendsTheTokenWhenThereIsASession() = runTest {
        clientWith(FakeSessionStore(session)).get("https://api.example.test/products")

        assertEquals("Bearer test-token", authorization())
    }

    @Test
    fun sendsNoHeaderWithoutASession() = runTest {
        clientWith(FakeSessionStore()).get("https://api.example.test/products")

        assertNull(authorization())
    }

    @Test
    fun stopsSendingTheTokenAfterTheSessionIsCleared() = runTest {
        val store = FakeSessionStore(session)
        val client = clientWith(store)

        client.get("https://api.example.test/products")
        assertEquals("Bearer test-token", authorization())

        store.clear()
        client.get("https://api.example.test/products")
        assertNull(authorization())
    }

    @Test
    fun keepsAnAuthorizationHeaderThatIsAlreadySet() = runTest {
        clientWith(FakeSessionStore(session)).get("https://api.example.test/products") {
            header(HttpHeaders.Authorization, "Bearer other-token")
        }

        assertEquals("Bearer other-token", authorization())
    }

    @Test
    fun sendsTheTokenToTheAllowedHost() = runTest {
        clientWith(FakeSessionStore(session), host = "api.example.test").get("https://api.example.test/products")

        assertEquals("Bearer test-token", authorization())
    }

    @Test
    fun sendsNoTokenToAnotherHost() = runTest {
        clientWith(FakeSessionStore(session), host = "api.example.test").get("https://other.example.test/products")

        assertNull(authorization())
    }

    @Test
    fun sendsTheTokenOverTheAllowedProtocol() = runTest {
        clientWith(FakeSessionStore(session), protocol = URLProtocol.HTTPS).get("https://api.example.test/products")

        assertEquals("Bearer test-token", authorization())
    }

    // The case from the review of #117: the right host, but over plain http.
    @Test
    fun sendsNoTokenOverAnotherProtocol() = runTest {
        clientWith(FakeSessionStore(session), host = "api.example.test", protocol = URLProtocol.HTTPS)
            .get("http://api.example.test/products")

        assertNull(authorization())
    }

    @Test
    fun sendsTheTokenOverAnyProtocolWhenNoneIsSet() = runTest {
        clientWith(FakeSessionStore(session)).get("http://api.example.test/products")

        assertEquals("Bearer test-token", authorization())
    }

    @Test
    fun sendsTheTokenToTheAllowedPort() = runTest {
        clientWith(FakeSessionStore(session), port = 8443).get("https://api.example.test:8443/products")

        assertEquals("Bearer test-token", authorization())
    }

    @Test
    fun sendsNoTokenToAnotherPortOnTheSameHost() = runTest {
        // Same host, another service: the token must not go there (L-07).
        clientWith(FakeSessionStore(session), port = 8443).get("https://api.example.test:9000/products")

        assertNull(authorization())
    }

    @Test
    fun aUrlWithoutAPortUsesTheDefaultPortOfTheProtocol() = runTest {
        // No port in the URL means 443 for https, so the token goes along.
        clientWith(FakeSessionStore(session), port = 443).get("https://api.example.test/products")

        assertEquals("Bearer test-token", authorization())
    }
}
