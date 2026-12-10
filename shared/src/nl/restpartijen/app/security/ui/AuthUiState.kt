package nl.restpartijen.app.security.ui

/** The state of the login screen (US-12). */
sealed interface AuthUiState {
    /** Waiting for the user to fill in the form and tap the button. */
    data object Waiting : AuthUiState

    /** The login is busy: the request runs or the session is being saved. */
    data object Saving : AuthUiState

    /** Logged in; the screen tells the navigation. */
    data object Done : AuthUiState

    /** The server answered 401: one message that does not tell which field was wrong. */
    data object InvalidCredentials : AuthUiState

    /** Anything else went wrong: no network, a server error, or the session could not be saved. */
    data object Error : AuthUiState
}
