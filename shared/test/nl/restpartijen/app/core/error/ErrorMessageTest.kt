package nl.restpartijen.app.core.error

import nl.restpartijen.app.core.network.ApiError
import shared.generated.resources.Res
import shared.generated.resources.common_error
import shared.generated.resources.error_conflict
import shared.generated.resources.error_forbidden
import shared.generated.resources.error_invalid_field
import shared.generated.resources.error_login_required
import shared.generated.resources.error_network
import shared.generated.resources.error_not_found
import shared.generated.resources.error_rule
import shared.generated.resources.error_rule_field
import shared.generated.resources.error_server
import shared.generated.resources.error_unexpected
import kotlin.test.Test
import kotlin.test.assertEquals

// One test per row of the table in samenwerken/android/fouttekst-tabel.md (FTD §11.2, S4, #105).
class ErrorMessageTest {
    // What the server says. Every test passes it, so a test fails if the text ever comes from the server.
    private val serverMessage = "Some English text from the server"

    @Test
    fun givesAFieldTextForA400WithAField() {
        val message = ApiError.Http(400, serverMessage, field = "barcode").toErrorMessage()

        assertErrorMessage(ErrorMessage(Res.string.error_invalid_field, field = "barcode"), message)
    }

    // A 400 without a field means the app sent something wrong: the user cannot fix it.
    @Test
    fun givesAGeneralTextForA400WithoutAField() {
        val message = ApiError.Http(400, serverMessage).toErrorMessage()

        assertErrorMessage(ErrorMessage(Res.string.error_unexpected), message)
    }

    @Test
    fun asksToLogInForA401() {
        val message = ApiError.Http(401, serverMessage).toErrorMessage()

        assertErrorMessage(ErrorMessage(Res.string.error_login_required), message)
    }

    @Test
    fun saysAnotherAccountIsNeededForA403() {
        val message = ApiError.Http(403, serverMessage).toErrorMessage()

        assertErrorMessage(ErrorMessage(Res.string.error_forbidden), message)
    }

    @Test
    fun saysItIsNoLongerAvailableForA404() {
        val message = ApiError.Http(404, serverMessage).toErrorMessage()

        assertErrorMessage(ErrorMessage(Res.string.error_not_found), message)
    }

    @Test
    fun saysItHasChangedForA409() {
        val message = ApiError.Http(409, serverMessage).toErrorMessage()

        assertErrorMessage(ErrorMessage(Res.string.error_conflict), message)
    }

    @Test
    fun givesARuleTextForA422WithAField() {
        val message = ApiError.Http(422, serverMessage, field = "bestBeforeAt").toErrorMessage()

        assertErrorMessage(ErrorMessage(Res.string.error_rule_field, field = "bestBeforeAt"), message)
    }

    // A rule of the API that is not about one input, such as a pickup window that has ended.
    @Test
    fun saysItIsNotPossibleForA422WithoutAField() {
        val message = ApiError.Http(422, serverMessage).toErrorMessage()

        assertErrorMessage(ErrorMessage(Res.string.error_rule), message)
    }

    @Test
    fun saysTheServerHasAProblemForA500() {
        val message = ApiError.Http(500, serverMessage).toErrorMessage()

        assertErrorMessage(ErrorMessage(Res.string.error_server), message)
    }

    // Every 5xx is a problem of the server, such as a 503 while it starts: trying again can help, like with a 500.
    @Test
    fun saysTheServerHasAProblemForAnother5xx() {
        val message = ApiError.Http(503, serverMessage).toErrorMessage()

        assertErrorMessage(ErrorMessage(Res.string.error_server), message)
    }

    @Test
    fun saysTheServerCannotBeReachedForANetworkError() {
        val message = ApiError.Network.toErrorMessage()

        assertErrorMessage(ErrorMessage(Res.string.error_network), message)
    }

    // A status that is not in §11.2, such as 418, still gets a text of its own and never the server's message.
    @Test
    fun givesTheCommonTextForAnUnknownStatus() {
        val message = ApiError.Http(418, serverMessage).toErrorMessage()

        assertErrorMessage(ErrorMessage(Res.string.common_error), message)
    }

    // The decision of 12 November (§11.2): the text never depends on the server's message, also for a 409 and an
    // unknown status. Two different messages with the same status must give exactly the same result.
    @Test
    fun neverUsesTheServerMessage() {
        listOf(400, 401, 403, 404, 409, 422, 418, 500, 503).forEach { status ->
            val first = ApiError.Http(status, "Product is already reserved").toErrorMessage()
            val second = ApiError.Http(status, "Something completely different").toErrorMessage()

            assertEquals(
                first,
                second,
                "the text for $status depends on the server's message: ${first.describe()} and ${second.describe()}",
            )
        }
    }
}
