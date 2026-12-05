package nl.restpartijen.app.core.error

import io.ktor.client.call.body
import io.ktor.client.request.post
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.test.runTest
import nl.restpartijen.app.core.network.ApiResult
import nl.restpartijen.app.core.network.FakeApi
import shared.generated.resources.Res
import shared.generated.resources.error_conflict
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertIs

// The example of an error from the server to its text (S6, #107): one error, the whole way to the text the screen
// shows. The example for every repository test is ProductRepositoryTest (#97); both use FakeApi, so the real
// HttpClient and ApiClient, with only the server fake. ApiCallTest and ErrorMessageTest test each step on its own;
// this test checks that the steps fit together: ApiClient.call, then toErrorMessage().
class ServerErrorToTextTest {
    private val api = FakeApi()

    @AfterTest
    fun closeApi() = api.close()

    @Test
    fun aConflictFromTheServerBecomesTheConflictText() = runTest {
        // The server: the product was reserved by someone else in the meantime (409, FTD v3 §10.2).
        api.answers(HttpStatusCode.Conflict, """{"code":"CONFLICT","message":"Product is no longer available"}""")

        // What a repository does.
        val result = api.apiClient.call { post("reservations").body<String>() }

        // What a ViewModel does with a failure: choose the text, never the server's message (FTD §11.2).
        val failure = assertIs<ApiResult.Failure>(result)
        assertErrorMessage(ErrorMessage(Res.string.error_conflict), failure.error.toErrorMessage())
    }
}
