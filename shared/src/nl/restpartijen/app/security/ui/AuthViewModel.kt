package nl.restpartijen.app.security.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.io.IOException
import nl.restpartijen.app.core.model.Session
import nl.restpartijen.app.core.network.ApiError
import nl.restpartijen.app.core.network.ApiResult
import nl.restpartijen.app.core.session.SessionStore
import nl.restpartijen.app.security.data.AuthRepository
import nl.restpartijen.app.security.data.BiometricUnlock
import nl.restpartijen.app.security.data.UnlockResult

/**
 * Logs the user in and out (US-12), registers an account (US-13) and unlocks the app with a fingerprint (US-14). A
 * wrong email or password is one message, so the screen never tells which field was wrong (FTD §5.6); every other login
 * failure is the general error.
 *
 * The session is kept in up to three places (option 1):
 * - [sessionStore]: the session in use. The whole app reads it. It is always the first place a session goes to.
 * - [persistedSessionStore]: the ordinary encrypted store of the device. Only used on a device without a fingerprint.
 *   When a fingerprint is set up later, the copy in this store is removed at the next start (see
 *   [unlockWithFingerprint]).
 * - [biometricUnlock]: the session behind the fingerprint. Only when the user said yes to the offer.
 *
 * So nothing is kept on the device unless the user chose it (FTD §5.7), and a token that is behind the fingerprint is
 * not also in the ordinary store.
 */
class AuthViewModel(
    private val authRepository: AuthRepository,
    private val sessionStore: SessionStore,
    private val biometricUnlock: BiometricUnlock,
    private val persistedSessionStore: SessionStore,
) : ViewModel() {
    val uiState: StateFlow<AuthUiState>
        field = MutableStateFlow<AuthUiState>(AuthUiState.Waiting)

    // The session of the login that is waiting for the answer to the fingerprint offer. Null at all other times.
    // When the user leaves the screen without answering, the session is discarded and the user remains logged out.
    private var pendingSession: Session? = null

    // True after the first call of unlockWithFingerprint(). The app asks for the fingerprint once for each start of the
    // process. A rotation builds the screen again and calls it again, and must not show a second question. A new
    // process has a new ViewModel, so it asks again, which is what restoring the session needs.
    private var appOpened = false

    // True once the session is being watched, so calling removeKeptCopiesWhenTheSessionEnds() again does nothing.
    private var watchingSession = false

    /** Logs in. Does nothing while a login is busy or after it is done; after an error the user can try again. */
    fun login(email: String, password: String) {
        if (!startSaving()) return

        viewModelScope.launch {
            uiState.value = logIn(email, password)
        }
    }

    /**
     * Registers a collector account and logs in with it straight away (US-13). The server answers 201 without a
     * token, so a successful registration is followed by an ordinary login, with the same offer of the fingerprint.
     */
    fun register(email: String, displayName: String, password: String) {
        if (!startSaving()) return

        viewModelScope.launch {
            uiState.value = when (val result = authRepository.register(email, displayName, password)) {
                is ApiResult.Success -> {
                    // The account exists now. If the login fails, registering again would give a 409.
                    val state = logIn(email, password)
                    // Done or the offer of the fingerprint: the user is logged in.
                    if (state == AuthUiState.Done || state == AuthUiState.OfferingFingerprint) {
                        state
                    } else {
                        AuthUiState.RegisteredNotLoggedIn
                    }
                }

                is ApiResult.Failure -> result.error.toRegisterUiState()
            }
        }
    }

    /**
     * Called when the app opens: brings back the session of the last time. First from the ordinary store (a user who
     * logged in on a device without a fingerprint), then by asking for the fingerprint when a session is stored
     * behind it (US-14). Does nothing while it is busy or after the user is logged in, so a second call (for example
     * after a rotation) does not show a second question.
     *
     * A session in the ordinary store is only restored on a device without a fingerprint. When the device has one by
     * now (the user set it up after logging in), the copy is removed and the user logs in with the password once, after
     * which the normal offer of the fingerprint follows (FTD §5.7: with a fingerprint the app only keeps a session
     * after a "yes").
     */
    fun unlockWithFingerprint() {
        if (appOpened) return
        appOpened = true
        if (!startSaving()) return

        viewModelScope.launch {
            val kept = persistedSessionStore.session.first()
            uiState.value = when {
                kept == null -> askTheFingerprint()

                // A fingerprint was set up after this session was kept in the ordinary store. The offer would never
                // come, because no new login follows, so the copy goes (FTD §5.7).
                biometricUnlock.isAvailable() -> removeOrdinaryCopy()

                // A session is in the ordinary store and the device has no fingerprint to ask. It goes in the store
                // in use.
                else -> save(kept)
            }
        }
    }

    /**
     * The user says yes to the offer after the first login: the session is stored behind the fingerprint. The user
     * stays logged in whatever the fingerprint does: when it is dismissed or fails, the session simply is not kept.
     */
    fun acceptFingerprintOffer() {
        val session = pendingSession ?: return
        // Check and set in one step, so a second tap while the fingerprint question is open does nothing.
        val current = uiState.value
        val next = current.onOfferAnswered() ?: return
        if (!uiState.compareAndSet(current, next)) return
        pendingSession = null

        viewModelScope.launch {
            biometricUnlock.store(session)
            uiState.value = finishOffer(session)
        }
    }

    /** The user says no to the offer: the session only lives in memory, and nothing is kept on the device. */
    fun declineFingerprintOffer() {
        val session = pendingSession ?: return
        val current = uiState.value
        val next = current.onOfferAnswered() ?: return
        if (!uiState.compareAndSet(current, next)) return
        pendingSession = null

        viewModelScope.launch {
            uiState.value = finishOffer(session)
        }
    }

    /**
     * Removes the session everywhere. Every place is tried, also when an earlier one fails, so no token stays behind.
     * When a store cannot be cleared the user may still be logged in, so the state becomes Error.
     */
    fun logout() {
        pendingSession = null
        // A new value first, so a failure is always a change, also when the state already was Error.
        uiState.value = AuthUiState.Saving

        viewModelScope.launch {
            // Both are tried: listOf evaluates both calls before all() looks at the answers.
            val cleared = listOf(sessionStore.tryClear(), persistedSessionStore.tryClearIfNotEmpty()).all { it }
            biometricUnlock.clear()
            uiState.value = if (cleared) AuthUiState.Waiting else AuthUiState.Error
        }
    }

    /** The login screen has opened for LoginRequired, so the state returns to Waiting and does not open it again. */
    fun loginScreenOpened() {
        val current = uiState.value
        val next = current.onLoginScreenOpened() ?: return
        uiState.compareAndSet(current, next)
    }

    /** The error has been shown, so the state returns to Waiting and the same error can be shown again. */
    fun errorShown() {
        val current = uiState.value
        val next = current.onErrorShown() ?: return
        uiState.compareAndSet(current, next)
    }

    /**
     * Removes saved session copies when the session in use ends, such as after a 401 or logout.
     * The initial empty state is ignored so a saved session can still be restored at startup.
     */
    fun removeKeptCopiesWhenTheSessionEnds() {
        if (watchingSession) return
        watchingSession = true

        viewModelScope.launch {
            var hadSession = false
            sessionStore.session.collect { current ->
                if (current != null) {
                    hadSession = true
                } else if (hadSession) {
                    hadSession = false
                    val ordinaryCopyCleared = persistedSessionStore.tryClearIfNotEmpty()
                    biometricUnlock.clear()
                    if (!ordinaryCopyCleared) uiState.value = AuthUiState.Error
                }
            }
        }
    }

    // The login itself, for login() and for register(): it gives the state that follows.
    private suspend fun logIn(email: String, password: String): AuthUiState =
        when (val result = authRepository.login(email, password)) {
            is ApiResult.Success -> startSession(result.data)
            is ApiResult.Failure -> result.error.toUiState()
        }

    // The session of a successful login starts here. On a device with a fingerprint it only starts after the user
    // answered the offer: the app reacts to a new session at once (the tabs follow the role, so the screen that asks
    // the question can be removed) and the question would disappear.
    private suspend fun startSession(session: Session): AuthUiState {
        if (biometricUnlock.isAvailable()) {
            // The user decides where the session is kept. Nothing is stored or started until the answer is there.
            pendingSession = session
            return AuthUiState.OfferingFingerprint
        }

        val inUse = save(session)
        if (inUse != AuthUiState.Done) return inUse

        // No fingerprint: the session is kept in the ordinary encrypted store, as before US-14 (O-18).
        return persist(session)
    }

    // Removes the session that is kept in the ordinary store, because the device has a fingerprint now. The user logs in
    // with the password (the same state as when the key of the fingerprint is no longer valid). When the copy cannot
    // be removed it must not be used either, so the state is Error and the session in use stays empty.
    private suspend fun removeOrdinaryCopy(): AuthUiState =
        if (persistedSessionStore.tryClear()) AuthUiState.LoginRequired else AuthUiState.Error

    private suspend fun askTheFingerprint(): AuthUiState = when (val result = biometricUnlock.unlock()) {
        // The session comes from behind the fingerprint, so it only goes in the store in use, not in the ordinary
        // store. save() gives Done, or Error when the session cannot be saved.
        is UnlockResult.Unlocked -> save(result.session)

        // Nothing to ask, or the user closed the question: carry on as a visitor, without a login screen (K-A3). An
        // action with a role opens the login later.
        UnlockResult.NothingStored, UnlockResult.Dismissed -> AuthUiState.Waiting

        // The key can never open the token again. Remove it, or the same error comes back at every start.
        UnlockResult.KeyInvalidated -> {
            biometricUnlock.clear()
            AuthUiState.LoginRequired
        }

        // The fingerprint did not work: the user logs in with the password. A failing Keystore is a state, not a
        // crash.
        UnlockResult.NotRecognised, UnlockResult.Unavailable, UnlockResult.Error -> AuthUiState.LoginRequired
    }

    // Check and set in one step, before the coroutine starts, so two quick taps cannot both get through. A login
    // that waits for the answer to the offer is also busy: a new login would overwrite the session that is waiting.
    private fun startSaving(): Boolean {
        while (true) {
            val current = uiState.value
            val next = current.onStart() ?: return false
            if (uiState.compareAndSet(current, next)) return true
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

    // Keeps the session in the ordinary store. When that fails the user is still logged in, but the session will not
    // survive a restart, so the user logs in again then. That is not an error of the login itself.
    private suspend fun persist(session: Session): AuthUiState {
        try {
            persistedSessionStore.save(session)
        } catch (_: IOException) {
            // Not kept on the device; see above.
        }
        return AuthUiState.Done
    }

    // After the answer to the offer, yes or no: the session starts. The token must not also sit in the ordinary store,
    // for example from before the fingerprint was set up on the device. When that copy cannot be removed the user is
    // told.
    private suspend fun finishOffer(session: Session): AuthUiState {
        val inUse = save(session)
        if (inUse != AuthUiState.Done) return inUse

        return if (persistedSessionStore.tryClearIfNotEmpty()) AuthUiState.Done else AuthUiState.Error
    }

    // Clears a store that holds a session. An empty store is left alone: clearing a DataStore writes a file, so clearing an
    // empty one would only make an empty session.bin appear.
    private suspend fun SessionStore.tryClearIfNotEmpty(): Boolean = if (session.first() == null) true else tryClear()

    // True when the store is cleared, false when it could not be. Only an IOException is caught, as in save().
    private suspend fun SessionStore.tryClear(): Boolean = try {
        clear()
        true
    } catch (_: IOException) {
        false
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
