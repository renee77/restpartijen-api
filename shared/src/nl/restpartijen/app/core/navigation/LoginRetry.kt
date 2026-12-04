package nl.restpartijen.app.core.navigation

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.dropWhile
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import nl.restpartijen.app.core.session.SessionStore

/**
 * K-A3 for one ViewModel (A-27, FTD §8.5): remembers the action that needs a login and runs it once the user has
 * logged in. The ViewModel creates it with its viewModelScope and puts [loginRequired] in its UiState.
 *
 * 1. The ViewModel gets a 401 (or knows there is no session) and calls [require] with the action, such as
 *    `{ reserve(42) }`.
 * 2. The screen sees `loginRequired`, calls its `onLoginRequired()`, and then the ViewModel's [loginHandled].
 * 3. The login screen saves a session; the action runs, while the ViewModel waits under the login screen.
 * 4. The screen calls [onShown] each time it    is shown. Still no session after the login was opened means the user
 *    went back instead of logging in: the action is dropped (S5, decision 2).
 */
class LoginRetry(private val sessionStore: SessionStore, private val scope: CoroutineScope) {
    private val required = MutableStateFlow(false)

    /** True until the screen has opened the login; the screen opens LoginRoute when it sees true. */
    val loginRequired: StateFlow<Boolean> = required.asStateFlow()

    // The coroutine that waits for a login and then runs the action; null when nothing waits.
    private var waiting: Job? = null

    // Whether the screen has opened the login for the waiting action. Before that, a screen shown without a session
    // is not a "back" (it can be a rotation), so onShown must not drop anything.
    private var loginOpened = false

    /** Remembers [action] and asks for a login. A new call replaces an action that still waits. */
    fun require(action: suspend () -> Unit) {
        waiting?.cancel()
        loginOpened = false
        required.value = true
        // UNDISPATCHED: starts listening in this call, so a session saved right after it is never missed.
        waiting = scope.launch(start = CoroutineStart.UNDISPATCHED) {
            // Wait for a session that comes after a moment without one. After a 401 Lonneke's plugin clears the
            // session, maybe only after this call: the old session must not count as a login, or the action
            // would run at once and get the next 401.
            sessionStore.session.dropWhile { it != null }.filterNotNull().first()
            // From here the action runs on its own: a new require() must not cancel a reservation halfway.
            waiting = null
            action()
        }
    }

    /** The screen has opened LoginRoute, so [loginRequired] goes back to false and the screen does not open it again. */
    fun loginHandled() {
        loginOpened = true
        required.value = false
    }

    /** The screen is shown (again). Without a session after the login was opened, the user went back: drop the action. */
    fun onShown() {
        val job = waiting ?: return
        if (!loginOpened) return
        scope.launch {
            if (sessionStore.session.first() == null) {
                job.cancel()
                if (waiting === job) waiting = null
            }
        }
    }
}
