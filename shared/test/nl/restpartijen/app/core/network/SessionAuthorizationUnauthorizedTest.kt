package nl.restpartijen.app.core.network

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.ClientRequestException
import io.ktor.client.request.HttpRequestData
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import nl.restpartijen.app.core.model.Role
import nl.restpartijen.app.core.model.Session
import nl.restpartijen.app.core.session.FakeSessionStore
import nl.restpartijen.app.core.session.SessionStore
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull

class SessionAuthorizationUnauthorizedTest {
    private val session = Session(token = "test-token", role = Role.COLLECTOR, supplierId = null)
    private val url = "https://api.example.test/products"

    // The last request that reached the fake server; some tests look at its headers.
    private var lastRequest: HttpRequestData? = null

    // Every client that a test makes, so that @AfterTest can close them all.
    private val clients = mutableListOf<HttpClient>()

    @AfterTest
    fun closeClients() {
        clients.forEach {
            it.close()
            it.engine.close()
        }
    }

    private fun clientWith(
        store: SessionStore,
        status: HttpStatusCode,
        failOnError: Boolean,
        host: String? = null,
        duringRequest: suspend () -> Unit = {},
    ) = HttpClient(
        MockEngine { request ->
            lastRequest = request
            // Runs after the plugin has set the header and before the answer comes back.
            duringRequest()
            respond(content = "", status = status)
        },
    ) {
        expectSuccess = failOnError
        install(SessionAuthorization) {
            sessionStore = store
            allowedHost = host
        }
    }.also { clients += it }

    @Test
    fun `a401WithExpectSuccessThrowsAndClearsTheSession`() = runTest {
        val store = FakeSessionStore(session)
        val client = clientWith(store, HttpStatusCode.Unauthorized, failOnError = true)

        // The caller must still get the error, so the repository can turn it into ApiError.Http(401).
        val error = assertFailsWith<ClientRequestException> { client.get(url) }

        assertEquals(HttpStatusCode.Unauthorized, error.response.status)
        // The session is gone, because the request carried the token of the current session.
        assertNull(store.session.first())
    }

    @Test
    fun `a401WithoutExpectSuccessReturnsTheAnswerAndClearsTheSession`() = runTest {
        val store = FakeSessionStore(session)
        val client = clientWith(store, HttpStatusCode.Unauthorized, failOnError = false)

        val response = client.get(url)

        // Same behaviour when the setting is off: the 401 arrives as a normal answer.
        assertEquals(HttpStatusCode.Unauthorized, response.status)
        assertNull(store.session.first())
    }

    @Test
    fun `a200KeepsTheSession`() = runTest {
        val store = FakeSessionStore(session)
        val client = clientWith(store, HttpStatusCode.OK, failOnError = true)

        client.get(url)

        assertEquals(session, store.session.first())
    }

    @Test
    fun `a403KeepsTheSession`() = runTest {
        val store = FakeSessionStore(session)
        val client = clientWith(store, HttpStatusCode.Forbidden, failOnError = true)

        // 403 means "wrong kind of account" (FTD app §11.2), not "token expired".
        assertFailsWith<ClientRequestException> { client.get(url) }

        assertEquals(session, store.session.first())
    }

    @Test
    fun `a401WithoutASessionDoesNothing`() = runTest {
        // A visitor doing a protected action: no token, the server answers 401 (K-A3).
        val store = FakeSessionStore()
        val client = clientWith(store, HttpStatusCode.Unauthorized, failOnError = false)

        val response = client.get(url)

        // No crash, and the answer still reaches the caller.
        assertEquals(HttpStatusCode.Unauthorized, response.status)
        assertNull(store.session.first())
    }

    @Test
    fun `aRequestAfterA401CarriesNoHeader`() = runTest {
        val store = FakeSessionStore(session)
        val client = clientWith(store, HttpStatusCode.Unauthorized, failOnError = false)

        client.get(url)
        assertEquals("Bearer test-token", lastRequest?.headers?.get(HttpHeaders.Authorization))

        // The session was cleared by the first answer, so the second request has no header (L4 + L5).
        client.get(url)
        assertNull(lastRequest?.headers?.get(HttpHeaders.Authorization))
    }

    @Test
    fun `a401ForAnotherTokenKeepsTheSession`() = runTest {
        val store = FakeSessionStore(session)
        val client = clientWith(store, HttpStatusCode.Unauthorized, failOnError = false)

        // The caller sets its own token, which is not the token of the current session.
        // This stands for an old request answered after the user logged in again.
        client.get(url) { header(HttpHeaders.Authorization, "Bearer other-token") }

        assertEquals(session, store.session.first())
    }

    @Test
    fun `a401FromAnotherHostKeepsTheSession`() = runTest {
        val store = FakeSessionStore(session)
        val client =
            clientWith(store, HttpStatusCode.Unauthorized, failOnError = false, host = "api.example.test")

        // A third party must never be able to end our session.
        client.get("https://other.example.test/products")

        assertNull(lastRequest?.headers?.get(HttpHeaders.Authorization))
        assertEquals(session, store.session.first())
    }

    // A store whose clear() fails, as a disk error would.
    private class ClearFailsSessionStore(initial: Session?) : SessionStore {
        private val inner = FakeSessionStore(initial)

        override val session = inner.session

        override suspend fun save(session: Session) = inner.save(session)

        override suspend fun clear(): Unit = throw kotlinx.io.IOException("cannot write")
    }

    @Test
    fun `a401StillReachesTheCallerWhenTheSessionCannotBeCleared`() = runTest {
        val client = clientWith(ClearFailsSessionStore(session), HttpStatusCode.Unauthorized, failOnError = false)

        val response = client.get(url)

        // The caller must still see the 401, so the repository can ask for a login (K-A3).
        assertEquals(HttpStatusCode.Unauthorized, response.status)
    }

    @Test
    fun `a401KeepsASessionThatWasSavedDuringTheRequest`() = runTest {
        val store = FakeSessionStore(session)
        val newSession = Session(token = "new-token", role = Role.COLLECTOR, supplierId = null)
        val client = clientWith(
            store,
            HttpStatusCode.Unauthorized,
            failOnError = false,
            // The user logs in again while the old request is still on its way.
            duringRequest = { store.save(newSession) },
        )

        client.get(url)

        // The 401 belongs to the old token, so the new session must stay.
        assertEquals(newSession, store.session.first())
    }
}
