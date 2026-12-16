package nl.restpartijen.app.core.error

import nl.restpartijen.app.core.network.ApiError

/**
 * Whether sending the same request again can help, so the screen offers "Opnieuw" (FTD §11.2). The one place for
 * this rule, next to [toErrorMessage], the one place for the text: every ViewModel that shows an error uses both.
 *
 * Only a network error and a 5xx can pass by themselves, so only those get the button. False means no "Opnieuw"
 * button, not that nothing happens next: a 401 goes to the login and back (K-A3), a 409 refreshes the data, and a
 * 404 or 403 would simply give the same answer again.
 */
fun ApiError.canRetry(): Boolean = when (this) {
    ApiError.Network -> true
    is ApiError.Http -> status in 500..599
}
