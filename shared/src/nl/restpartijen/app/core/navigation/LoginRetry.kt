package nl.restpartijen.app.core.navigation

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import nl.restpartijen.app.core.session.SessionStore

/**
 * K-A3 for one ViewModel (A-27, FTD §8.5): handles a 401 for an action, such as `{ reserve(42) }`. The ViewModel
 * creates it with its viewModelScope and puts [loginRequired] in its UiState.
 *
 * 1. The ViewModel gets a 401 and calls [require] with the action.
 * 2. No session: the plugin has cleared it, so the token had expired. [loginRequired] becomes true; the screen calls
 *    its `onLoginRequired()` and then the ViewModel's [loginHandled].
 * 3. The login screen saves a session, and the action runs while the ViewModel waits under the login screen.
 * 4. The screen calls [onShown] each time it is shown. Still no session after the login was opened means the user
 *    went back instead of logging in: the action is dropped (#106).
 *
 * A session at step 2 means the 401 belonged to an older token: Lonneke's plugin clears the session before the 401
 * reaches the ViewModel, but only if the request carried the token of the current session (A-30). Then no login is
 * needed, and the action runs once more at once, with the current token. That is safe: the server refused the first
 * request, so nothing was done twice.
 */
class LoginRetry(private val sessionStore: SessionStore, private val scope: CoroutineScope) {
    private val required = MutableStateFlow(false)

    /** True until the screen has opened the login; the screen opens LoginRoute when it sees true. */
    val loginRequired: StateFlow<Boolean> = required.asStateFlow()

    // The coroutine that decides what to do and, without a session, waits for a login. It only starts the action,
    // in a coroutine of its own: cancelling this one (a new require, or going back) never stops a running action.
    private var waiting: Job? = null

    // Whether the screen has opened the login for the waiting action. Before that, a screen shown without a session
    // is not a "back" (it can be a rotation), so onShown must not drop anything.
    private var loginOpened = false

    // True while an action runs as the direct retry. A 401 inside it gives up instead of retrying again: if the app
    // never sends the token to our API (a wrong host or protocol, A-30), the plugin never clears the session, and
    // without this limit the action would run forever.
    private var retrying = false

    /**
     * Handles a 401 for [action]: asks for a login without a session, or runs the action once more with one. A new
     * call replaces an action that still waits for a login.
     *
     * @return false if [action] was already the direct retry and got a 401 again. Nothing more happens, so the
     *   ViewModel shows an error instead.
     */
    fun require(action: suspend () -> Unit): Boolean {
        if (retrying) return false

        waiting?.cancel()
        loginOpened = false
        // UNDISPATCHED: reads the session in this call, so the decision is about the moment of the 401.
        waiting = scope.launch(start = CoroutineStart.UNDISPATCHED) {
            if (sessionStore.session.first() != null) {
                retryOnce(action)
            } else {
                required.value = true
                sessionStore.session.filterNotNull().first()
                scope.launch(start = CoroutineStart.UNDISPATCHED) { action() }
            }
        }
        return true
    }

    /** The screen has opened LoginRoute, so [loginRequired] goes back to false and the screen does not open it again. */
    fun loginHandled() {
        loginOpened = true
        required.value = false
    }

    /** The screen is shown (again). Without a session after the login was opened, the user went back: drop the action. */
    fun onShown() {
        if (!loginOpened) return
        val job = waiting ?: return
        scope.launch {
            if (sessionStore.session.first() == null) job.cancel()
        }
    }

    // Runs the action once more; a 401 inside it makes require() return false (see retrying).
    private fun retryOnce(action: suspend () -> Unit) {
        retrying = true
        scope.launch(start = CoroutineStart.UNDISPATCHED) {
            try {
                action()
            } finally {
                retrying = false
            }
        }
    }
}
