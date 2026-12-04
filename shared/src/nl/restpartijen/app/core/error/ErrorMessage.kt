package nl.restpartijen.app.core.error

import nl.restpartijen.app.core.network.ApiError
import org.jetbrains.compose.resources.StringResource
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

/**
 * What the user sees for an [ApiError] (FTD §11.2): a [text] from strings.xml, and the [field] it belongs to when the
 * error is about one input. The screen turns [text] into words with `stringResource`, in the language of the device.
 */
data class ErrorMessage(val text: StringResource, val field: String? = null)

/**
 * The one place that picks the text for an error (S4, #105); the table is in samenwerken/android/fouttekst-tabel.md.
 * The server's message is never the text: it is English and only goes to the log (§11.2). What the app does next
 * (go back, refresh, offer Retry, open the login) is up to the ViewModel.
 */
fun ApiError.toErrorMessage(): ErrorMessage = when (this) {
    ApiError.Network -> ErrorMessage(Res.string.error_network)
    is ApiError.Http -> httpMessage()
}

// The order matters: a status with a field is checked before the same status without one.
private fun ApiError.Http.httpMessage(): ErrorMessage = when {
    // A field text is generic; a screen that wants its own text for its own field uses that instead.
    status == 400 && field != null -> ErrorMessage(Res.string.error_invalid_field, field)

    // Without a field the app itself sent something wrong, which the user cannot fix.
    status == 400 -> ErrorMessage(Res.string.error_unexpected)

    status == 401 -> ErrorMessage(Res.string.error_login_required)

    status == 403 -> ErrorMessage(Res.string.error_forbidden)

    status == 404 -> ErrorMessage(Res.string.error_not_found)

    status == 409 -> ErrorMessage(Res.string.error_conflict)

    status == 422 && field != null -> ErrorMessage(Res.string.error_rule_field, field)

    // A rule that is not about one input, such as a pickup window that has ended.
    status == 422 -> ErrorMessage(Res.string.error_rule)

    // Every 5xx is a problem of the server, where trying again can help.
    status in 500..599 -> ErrorMessage(Res.string.error_server)

    else -> ErrorMessage(Res.string.common_error)
}
