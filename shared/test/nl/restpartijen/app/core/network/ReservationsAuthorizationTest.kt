package nl.restpartijen.app.core.network

import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.test.runTest
import nl.restpartijen.app.core.model.Role
import nl.restpartijen.app.core.model.Session
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

// The example of a call that needs a role (L7): GET /reservations with a stored session. Built on FakeApi, so the
// real createHttpClient and ApiClient, with only the server fake. It checks what was really sent, not what the
// fake server decides. The role check itself is the server's job and is tested there.
class ReservationsAuthorizationTest {
    private val session = Session(token = "test-token", role = Role.COLLECTOR, supplierId = null)
    private val api = FakeApi(session)

    @AfterTest
    fun closeApi() = api.close()

    @Test
    fun getReservationsSendsTheSessionToken() = runTest {
        api.answers(HttpStatusCode.OK, "[]")

        // What a repository does.
        val result = api.apiClient.call { get("reservations").body<String>() }

        assertIs<ApiResult.Success<*>>(result)
        val request = assertNotNull(api.lastRequest)
        assertEquals(HttpMethod.Get, request.method)
        assertTrue(request.url.encodedPath.endsWith("/reservations"))
        assertEquals("Bearer ${session.token}", request.headers[HttpHeaders.Authorization])
    }
}
