package nl.restpartijen.app.security.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.io.IOException
import nl.restpartijen.app.core.model.Session
import nl.restpartijen.app.core.network.ApiError
import nl.restpartijen.app.core.network.ApiResult
import nl.restpartijen.app.core.session.SessionStore
import nl.restpartijen.app.security.data.AuthRepository

/**
 * Logs the user in and out (US-12) and registers an account (US-13). A wrong email or password is one message, so
 * the screen never tells which field was wrong (FTD §5.6); every other login failure is the general error.
 */
class AuthViewModel(private val authRepository: AuthRepository, private val sessionStore: SessionStore) : ViewModel() {
    val uiState: StateFlow<AuthUiState>
        field = MutableStateFlow<AuthUiState>(AuthUiState.Waiting)

    /** Logs in. Does nothing while a login is busy or after it is done; after an error the user can try again. */
    fun login(email: String, password: String) {
        if (!startSaving()) return

        viewModelScope.launch {
            uiState.value = logIn(email, password)
        }
    }

    /**
     * Registers a collector account and logs in with it straight away (US-13). The server answers 201 without a
     * token, so a successful registration is followed by an ordinary login.
     */
    fun register(email: String, displayName: String, password: String) {
        if (!startSaving()) return

        viewModelScope.launch {
            uiState.value = when (val result = authRepository.register(email, displayName, password)) {
                is ApiResult.Success -> {
                    // The account exists now. If the login fails, registering again would give a 409.
                    val state = logIn(email, password)
                    if (state == AuthUiState.Done) state else AuthUiState.RegisteredNotLoggedIn
                }

                is ApiResult.Failure -> result.error.toRegisterUiState()
            }
        }
    }

    /** Removes the session. When that fails the user is still logged in, so the state becomes Error. */
    fun logout() {
        viewModelScope.launch {
            uiState.value = try {
                sessionStore.clear()
                AuthUiState.Waiting
            } catch (_: IOException) {
                AuthUiState.Error
            }
        }
    }

    // The login itself, for login() and for register(): it gives the state that follows.
    private suspend fun logIn(email: String, password: String): AuthUiState =
        when (val result = authRepository.login(email, password)) {
            is ApiResult.Success -> save(result.data)
            is ApiResult.Failure -> result.error.toUiState()
        }

    // Check and set in one step, before the coroutine starts, so two quick taps cannot both get through.
    private fun startSaving(): Boolean {
        while (true) {
            val current = uiState.value
            if (current == AuthUiState.Saving || current == AuthUiState.Done) return false
            if (uiState.compareAndSet(current, AuthUiState.Saving)) return true
        }
    }

    // Saving happens here and not in the repository, so a storage error is not reported as "no network".
    // Only an IOException is caught: CancellationException is how a coroutine is stopped and must pass through.
    private suspend fun save(session: Session): AuthUiState = try {
        sessionStore.save(session)
        AuthUiState.Done
    } catch (_: IOException) {
        AuthUiState.Error
    }

    // A sealed type, so adding a new kind of error forces a decision here.
    private fun ApiError.toUiState(): AuthUiState = when (this) {
        is ApiError.Http -> if (status == 401) AuthUiState.InvalidCredentials else AuthUiState.Error
        ApiError.Network -> AuthUiState.Error
    }

    // The registration: a 400 with a field is shown at that field (B-56), a 409 means the email is taken.
    private fun ApiError.toRegisterUiState(): AuthUiState = when (this) {
        is ApiError.Http -> when {
            status == 400 && field != null -> AuthUiState.InvalidField(field)
            status == 409 -> AuthUiState.EmailTaken
            else -> AuthUiState.Error
        }

        ApiError.Network -> AuthUiState.Error
    }
}
