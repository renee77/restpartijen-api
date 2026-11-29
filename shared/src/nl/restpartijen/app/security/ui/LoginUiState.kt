package nl.restpartijen.app.security.ui

/**
 * Represents the different states of the login process in the UI.
 *
 * The state indicates whether the login process is waiting to start, saving
 * the login result, completed successfully, or encountered an error.
 */
sealed interface LoginUiState {
    data object Waiting : LoginUiState

    data object Saving : LoginUiState

    data object Done : LoginUiState

    data object Error : LoginUiState
}
