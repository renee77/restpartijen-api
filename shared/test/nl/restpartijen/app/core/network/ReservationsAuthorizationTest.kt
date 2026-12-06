package nl.restpartijen.app.core.network

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.request.get
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.test.runTest
import nl.restpartijen.app.core.model.Role
import nl.restpartijen.app.core.model.Session
import nl.restpartijen.app.core.session.FakeSessionStore
import kotlin.test.Test
import kotlin.test.assertEquals

private const val RESERVATIONS_URL = "https://api.example.test/reservations"

class ReservationsAuthorizationTest {
    private val session = Session(token = "test-token", role = Role.COLLECTOR, supplierId = null)

    // Mimics the server: GET /reservations needs the token, otherwise 401.
    private fun clientWith(store: FakeSessionStore) = HttpClient(
        MockEngine { request ->
            if (request.headers[HttpHeaders.Authorization] == "Bearer test-token") {
                respond(
                    content = "[]",
                    status = HttpStatusCode.OK,
                    headers = headersOf(HttpHeaders.ContentType, "application/json"),
                )
            } else {
                respond(content = "", status = HttpStatusCode.Unauthorized)
            }
        },
    ) {
        install(SessionAuthorization) {
            sessionStore = store
        }
    }

    @Test
    fun getReservationsSucceedsWithASession() = runTest {
        val response = clientWith(FakeSessionStore(session)).get(RESERVATIONS_URL)

        assertEquals(HttpStatusCode.OK, response.status)
    }

    @Test
    fun getReservationsFailsWithoutASession() = runTest {
        val response = clientWith(FakeSessionStore()).get(RESERVATIONS_URL)

        assertEquals(HttpStatusCode.Unauthorized, response.status)
    }
}
