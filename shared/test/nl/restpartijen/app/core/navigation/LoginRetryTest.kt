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
// LoginRoute and says so, and the action runs once a new session arrives. Plus decision 2 of S5: backing out of the
// login screen drops the action.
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

    // A 401 with a session: Lonneke's plugin clears it, maybe after require(). The old session must not count as a
    // login, or the action would run again at once and get the next 401.
    @Test
    fun waitsForANewSessionWhenTheOldOneIsStillThere() = runTest {
        val store = FakeSessionStore(session)
        val retry = retryWith(store)

        retry.require(action)
        runCurrent()
        assertEquals(0, runs)

        store.clear()
        // A StateFlow passes on only its latest value. In the app the user taps a login button between clear() and
        // save(), so the helper sees the null; runCurrent() is that pause.
        runCurrent()
        store.save(session)
        runCurrent()

        assertEquals(1, runs)
    }

    // Decision 2: the screen is visible again without a session, so the user went back instead of logging in.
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
