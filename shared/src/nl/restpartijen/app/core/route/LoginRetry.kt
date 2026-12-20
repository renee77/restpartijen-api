package nl.restpartijen.app.core.route

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import nl.restpartijen.app.core.session.SessionStore
import kotlin.coroutines.CoroutineContext

/**
 * K-A3 for one ViewModel (A-27, FTD §8.5): handles a 401 for an action, such as `{ reserveNow(42) }`. The ViewModel
 * creates it with its viewModelScope and gives [loginRequired] to its screen, in its UiState or as a StateFlow of its
 * own.
 *
 * 1. The ViewModel gets a 401 and calls [require] with the action.
 * 2. No session: the plugin has cleared it, so the token had expired. [loginRequired] becomes true; the screen calls
 *    its `onLoginRequired()` and then the ViewModel's [loginHandled].
 * 3. The login screen saves a session, and the action runs while the ViewModel waits under the login screen.
 * 4. The screen calls [onShown] each time it is shown. Still no session after the login was opened means the user
 *    went back instead of logging in: the action is dropped (#106), and [onShown] returns true.
 *
 * The screen does steps 2 and 4 with [LoginRequiredEffect].
 *
 * A session at step 2 means the 401 belonged to an older token: Lonneke's plugin clears the session before the 401
 * reaches the ViewModel, but only if the request carried the token of the current session (A-30). Then no login is
 * needed, and the action runs once more at once, with the current token. That is safe: the server refused the first
 * request, so nothing was done twice.
 *
 * The direct retry is limited per action: a 401 inside it gives up, while another action keeps its own retry. That
 * works only if the action is the suspend work itself, such as `{ reserveNow(42) }`, and not a function that launches
 * a coroutine of its own, such as `{ reserve(42) }`: the 401 then arrives outside the retry, so it is retried again.
 *
 * Use it from one thread only, the main thread of viewModelScope: its fields are not synchronised. That is also why
 * [onShown] can check them again after it has waited for the session without a lock.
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

    /**
     * Handles a 401 for [action]: asks for a login without a session, or runs the action once more with one. A new
     * call replaces an action that still waits for a login. Call it from the coroutine that got the 401, so it can
     * tell whether that coroutine is the direct retry.
     *
     * @return false if this call comes from the direct retry of an action that got a 401 again while there still is a
     *   session. Nothing more happens, so the ViewModel shows an error instead. Without a session the token really
     *   expired, so the user is asked to log in as usual.
     */
    suspend fun require(action: suspend () -> Unit): Boolean {
        // A 401 inside the direct retry gives up instead of retrying again: if the app never sends the token to our API
        // (a wrong host or protocol, A-30), the plugin never clears the session, and without this limit the action
        // would run forever. Only this coroutine of this instance counts, so another action still gets its own retry
        // (#151, S-02). A cleared session cannot loop: the login waits for a new one.
        val inDirectRetry = currentCoroutineContext()[DirectRetry] === directRetry
        if (inDirectRetry && sessionStore.session.first() != null) return false

        waiting?.cancel()
        loginOpened = false
        // The replaced action may have asked for a login that is no longer needed; without a session, the new one asks
        // again below.
        required.value = false
        // UNDISPATCHED: starts deciding in this call. With a session store that answers at once (a StateFlow), the
        // decision is about the moment of the 401; a store that has to read first decides a little later.
        waiting = scope.launch(start = CoroutineStart.UNDISPATCHED) {
            if (sessionStore.session.first() != null) {
                retryOnce(action)
            } else {
                required.value = true
                sessionStore.session.filterNotNull().first()
                // The session can arrive before the screen called loginHandled(); otherwise a needless login would
                // open later (#151, S-03).
                required.value = false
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

    /**
     * The screen is shown (again). Without a session after the login was opened, the user went back: drop the action.
     *
     * @return true only if this call dropped a waiting action, so the ViewModel can offer the way back in. False before
     *   the login was opened (such as a rotation, or the first load still reading the session), with a session, when
     *   nothing waits, and for a second call after a drop (#214).
     */
    suspend fun onShown(): Boolean {
        if (!loginOpened) return false
        // A shortcut before reading the session: with nothing waiting there is nothing to drop. The same check comes
        // again after the read, because the read can suspend.
        val job = waiting?.takeIf { it.isActive } ?: return false
        if (sessionStore.session.first() != null) return false
        // Reading the session can suspend: in the meantime the action may have started, or a new require() may have
        // replaced it. Neither may be dropped.
        if (!job.isActive || waiting !== job) return false
        job.cancel()
        waiting = null
        return true
    }

    // Runs the action once more, in a coroutine marked as the direct retry: a 401 inside it, with the session still
    // there, makes require() return false.
    private fun retryOnce(action: suspend () -> Unit) {
        scope.launch(directRetry, start = CoroutineStart.UNDISPATCHED) { action() }
    }

    // This instance's mark, so the direct retry of another LoginRetry is not taken for its own.
    private val directRetry = DirectRetry()

    // Marks the coroutine of a direct retry. A coroutine that the action starts in it inherits the mark; one started in
    // another scope, such as viewModelScope, does not.
    private class DirectRetry : CoroutineContext.Element {
        override val key: CoroutineContext.Key<*> get() = DirectRetry

        companion object : CoroutineContext.Key<DirectRetry>
    }
}
