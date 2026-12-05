package nl.restpartijen.app.core.navigation

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import nl.restpartijen.app.core.model.Role
import nl.restpartijen.app.core.model.Session
import nl.restpartijen.app.core.session.FakeSessionStore
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

// The four steps of K-A3 (A-27, FTD §8.5): the ViewModel asks for login and remembers the action, the screen opens
// LoginRoute and says so, and the action runs once a session arrives. Plus two choices of #106: a 401 while there is
// a session runs the action once more at once, and going back from the login screen drops the action.
// runCurrent() is still experimental in kotlinx-coroutines-test, but it is the way to let waiting coroutines run
// without moving the virtual clock.
@OptIn(ExperimentalCoroutinesApi::class)
class LoginRetryTest {
    private val session = Session("test-token", Role.COLLECTOR, supplierId = null)

    private var runs = 0
    private val action: suspend () -> Unit = { runs++ }

    // The helper runs in backgroundScope, like in viewModelScope; runCurrent() lets it react.
    private fun TestScope.retryWith(store: FakeSessionStore) = LoginRetry(store, backgroundScope).also { runCurrent() }

    @Test
    fun asksForLoginWithoutRunningTheAction() = runTest {
        val retry = retryWith(FakeSessionStore())

        retry.require(action)
        runCurrent()

        assertTrue(retry.loginRequired.value)
        assertEquals(0, runs)
    }

    // Otherwise the screen would open LoginRoute again every time it sees the state (§8.5).
    @Test
    fun stopsAskingOnceTheScreenHasOpenedTheLogin() = runTest {
        val retry = retryWith(FakeSessionStore())

        retry.require(action)
        retry.loginHandled()

        assertFalse(retry.loginRequired.value)
    }

    @Test
    fun runsTheActionOnceAfterLogin() = runTest {
        val store = FakeSessionStore()
        val retry = retryWith(store)

        retry.require(action)
        retry.loginHandled()
        store.save(session)
        runCurrent()
        store.clear()
        store.save(session)
        runCurrent()

        assertEquals(1, runs)
    }

    // Lonneke's plugin clears the session before the 401 reaches the ViewModel, but only if the request carried the
    // token of the current session (A-30). A session at require() means the 401 belonged to an older token: no login
    // is needed, the action runs once more, now with the current token.
    @Test
    fun runsTheActionAgainAtOnceWhenThereIsASession() = runTest {
        val retry = retryWith(FakeSessionStore(session))

        retry.require(action)
        runCurrent()

        assertEquals(1, runs)
        assertFalse(retry.loginRequired.value)
    }

    // Eva's case from the review of #145: the session goes straight from old to new, without null in between. The
    // action must have run once, not wait forever.
    @Test
    fun runsOnceWhenTheSessionIsReplacedWithoutALogout() = runTest {
        val store = FakeSessionStore(Session("old-token", Role.COLLECTOR, supplierId = null))
        val retry = retryWith(store)

        retry.require(action)
        retry.loginHandled()
        store.save(Session("new-token", Role.COLLECTOR, supplierId = null))
        runCurrent()

        assertEquals(1, runs)
    }

    // If the app never sends the token to our API (a wrong host or protocol, A-30), the plugin never clears the
    // session, and every attempt gets a 401 with a session. Without a limit the action would run again forever.
    @Test
    fun givesUpWhenTheActionGetsA401AgainWithASession() = runTest {
        val retry = retryWith(FakeSessionStore(session))
        var gaveUp = false
        lateinit var reserve: suspend () -> Unit
        // Every attempt gets a 401, so the action asks again, like a ViewModel does.
        reserve = {
            runs++
            if (!retry.require(reserve)) gaveUp = true
        }

        retry.require(reserve)
        runCurrent()

        assertEquals(1, runs)
        assertTrue(gaveUp)
        assertFalse(retry.loginRequired.value)
    }

    // The limit is per action: a new tap after giving up gets its own direct retry.
    @Test
    fun aNewActionAfterGivingUpRunsAgain() = runTest {
        val retry = retryWith(FakeSessionStore(session))
        lateinit var reserve: suspend () -> Unit
        reserve = {
            runs++
            retry.require(reserve)
        }
        retry.require(reserve)
        runCurrent()

        retry.require(action)
        runCurrent()

        assertEquals(2, runs)
    }

    // Going back from the login screen: the screen is visible again without a session, so the user went back instead
    // of logging in (#106).
    @Test
    fun dropsTheActionWhenTheScreenIsShownLoggedOut() = runTest {
        val store = FakeSessionStore()
        val retry = retryWith(store)

        retry.require(action)
        retry.loginHandled()
        retry.onShown()
        runCurrent()
        store.save(session)
        runCurrent()

        assertEquals(0, runs)
    }

    // Rotating before the screen opened LoginRoute shows the screen again too, still logged out. The user has not
    // been to the login yet, so nothing may be dropped.
    @Test
    fun keepsTheActionWhenTheScreenIsShownBeforeTheLoginOpened() = runTest {
        val store = FakeSessionStore()
        val retry = retryWith(store)

        retry.require(action)
        retry.onShown()
        runCurrent()
        retry.loginHandled()
        store.save(session)
        runCurrent()

        assertEquals(1, runs)
    }

    // After a login the screen is shown too, with a session: that must not drop anything.
    @Test
    fun keepsTheActionWhenTheScreenIsShownLoggedIn() = runTest {
        val store = FakeSessionStore()
        val retry = retryWith(store)
        var secondRuns = 0

        retry.require(action)
        retry.loginHandled()
        store.save(session)
        runCurrent()
        retry.onShown()
        runCurrent()

        store.clear()
        retry.require { secondRuns++ }
        retry.loginHandled()
        store.save(session)
        runCurrent()

        assertEquals(1, runs)
        assertEquals(1, secondRuns)
    }

    // Only the last action waits: a second tap must not reserve twice after login.
    @Test
    fun aNewRequestReplacesTheWaitingOne() = runTest {
        val store = FakeSessionStore()
        val retry = retryWith(store)
        var secondRuns = 0

        retry.require(action)
        retry.require { secondRuns++ }
        store.save(session)
        runCurrent()

        assertEquals(0, runs)
        assertEquals(1, secondRuns)
    }
}
