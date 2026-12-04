package nl.restpartijen.app.core.error

import io.ktor.client.call.body
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.request.post
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.test.runTest
import nl.restpartijen.app.core.network.ApiClient
import nl.restpartijen.app.core.network.ApiResult
import nl.restpartijen.app.core.network.createHttpClient
import nl.restpartijen.app.core.session.FakeSessionStore
import shared.generated.resources.Res
import shared.generated.resources.error_conflict
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

// The example for every repository test (S6, #107): one error from the server, the whole way to the text the screen
// shows. The same path as in the app: the real HttpClient, ApiClient.call, then toErrorMessage(). Only the server is
// fake. ApiCallTest and ErrorMessageTest test each step on its own; this test checks that the steps fit together.
class ServerErrorToTextTest {
    @Test
    fun aConflictFromTheServerBecomesTheConflictText() = runTest {
        // The server: the product was reserved by someone else in the meantime (409, FTD v3 §10.2).
        val engine = MockEngine {
            respond(
                """{"code":"CONFLICT","message":"Product is no longer available"}""",
                HttpStatusCode.Conflict,
                headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
            )
        }
        val httpClient = createHttpClient(engine, FakeSessionStore())
        val api = ApiClient(httpClient)

        try {
            // What a repository does.
            val result = api.call { post("reservations").body<String>() }

            // What a ViewModel does with a failure: choose the text, never the server's message (FTD §11.2).
            val failure = assertIs<ApiResult.Failure>(result)
            assertEquals(ErrorMessage(Res.string.error_conflict), failure.error.toErrorMessage())
        } finally {
            // The client does not close an engine it was given (manageEngine = false), so close both.
            httpClient.close()
            engine.close()
        }
    }
}
