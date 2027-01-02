package nl.restpartijen.app.security.ui

/** The state of the login and register screens (US-12, US-13). */
sealed interface AuthUiState {
    /** The state after the user starts a login or registration, or null when that is not allowed now. */
    fun onStart(): AuthUiState? = Saving

    /** The state after the user answers the fingerprint offer, or null when there is no offer. */
    fun onOfferAnswered(): AuthUiState? = null

    /** The state after the login screen opens, or null when nothing changes. */
    fun onLoginScreenOpened(): AuthUiState? = null

    /** The state after the error message is shown, or null when there is no error. */
    fun onErrorShown(): AuthUiState? = null

    /** Waiting for the user to fill in the form and tap the button. */
    data object Waiting : AuthUiState

    /** The login or registration is busy: the request runs or the session is being saved. */
    data object Saving : AuthUiState {
        override fun onStart(): AuthUiState? = null
    }

    /** Logged in; the screen tells the navigation. */
    data object Done : AuthUiState {
        override fun onStart(): AuthUiState? = null
    }

    /** The server answered 401: one message that does not tell which field was wrong. */
    data object InvalidCredentials : AuthUiState

    /** Anything else went wrong: no network, a server error, or the session could not be saved. */
    data object Error : AuthUiState {
        override fun onErrorShown(): AuthUiState? = Waiting
    }

    /** After a login with the password: the user is asked whether to unlock with the fingerprint next time (US-14). */
    data object OfferingFingerprint : AuthUiState {
        override fun onStart(): AuthUiState? = null
        override fun onOfferAnswered(): AuthUiState? = Saving
    }

    /** The fingerprint did not unlock the app: the screen shows the normal login screen (US-14). */
    data object LoginRequired : AuthUiState {
        override fun onLoginScreenOpened(): AuthUiState? = Waiting
    }

    /** The server answered 400 for one input of the registration (B-56): the screen shows the text at [field]. */
    data class InvalidField(val field: String) : AuthUiState

    /** The server answered 409: an account with this email address already exists. */
    data object EmailTaken : AuthUiState

    /**
     * The account was made (201), but logging in afterwards failed. Registering again would give a 409, so the
     * screen tells the user to log in with the new account.
     */
    data object RegisteredNotLoggedIn : AuthUiState
}
