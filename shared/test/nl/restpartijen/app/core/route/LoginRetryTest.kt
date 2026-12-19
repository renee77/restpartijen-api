package nl.restpartijen.app.core.route

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import nl.restpartijen.app.core.model.Session
import nl.restpartijen.app.core.session.FakeSessionStore
import nl.restpartijen.app.core.session.SessionStore
import nl.restpartijen.core.Role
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
        var nested: Boolean? = null
        lateinit var reserve: suspend () -> Unit
        reserve = {
            runs++
            nested = retry.require(reserve)
        }
        retry.require(reserve)
        runCurrent()

        retry.require(action)
        runCurrent()

        // The first action really gave up, so the second run is the new action and not another retry of the first.
        assertEquals(false, nested)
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

    // The limit is per action, not per ViewModel (S-02): while the direct retry of one action still waits for the
    // server, a 401 for another action is not the same action failing twice, so it gets its own direct retry.
    @Test
    fun anotherActionGetsItsOwnRetryWhileTheFirstRetryStillRuns() = runTest {
        val retry = retryWith(FakeSessionStore(session))
        val server = CompletableDeferred<Unit>()
        var secondRuns = 0

        retry.require {
            runs++
            server.await()
        }
        runCurrent()
        val accepted = retry.require { secondRuns++ }
        runCurrent()

        assertTrue(accepted)
        assertEquals(1, secondRuns)
        assertEquals(1, runs)
    }

    // A login screen can save the session before the screen has called loginHandled() (S-03). The login is done then,
    // so loginRequired must not stay true, or the screen would open a needless login later.
    @Test
    fun stopsAskingWhenTheSessionArrivesBeforeTheLoginWasHandled() = runTest {
        val store = FakeSessionStore()
        val retry = retryWith(store)

        retry.require(action)
        store.save(session)
        runCurrent()

        assertFalse(retry.loginRequired.value)
        assertEquals(1, runs)
    }

    // The screen can be shown again just as the login saves the session, before the waiting coroutine has woken up.
    // The screen's call goes through a launched coroutine, as in the ViewModels, so there is a session by the time
    // onShown looks: the user did not go back, so nothing may be cancelled (S-04).
    // When onShown looks before the session arrives, see keepsTheWaitingActionWhenItStartsWhileOnShownReads.
    @Test
    fun keepsTheWaitingActionWhenTheScreenIsShownAsTheSessionArrives() = runTest {
        val store = FakeSessionStore()
        val retry = retryWith(store)

        retry.require(action)
        retry.loginHandled()
        launch { retry.onShown() }
        store.save(session)
        runCurrent()

        assertEquals(1, runs)
    }

    // A second tap starts over: its login has not been opened yet, even if the first one's was. A rotation before the
    // login opens again shows the screen logged out, and that must not drop the new action (S-04).
    @Test
    fun keepsANewActionWhenTheScreenIsShownBeforeItsLoginOpened() = runTest {
        val store = FakeSessionStore()
        val retry = retryWith(store)
        var secondRuns = 0

        retry.require(action)
        retry.loginHandled()
        retry.require { secondRuns++ }
        retry.onShown()
        runCurrent()
        store.save(session)
        runCurrent()

        assertEquals(0, runs)
        assertEquals(1, secondRuns)
    }

    // An action after the login can take a while, like a real request. A new tap replaces only what still waits for
    // a login; it must not cancel a reservation that is already on its way to the server (S-04).
    @Test
    fun aNewRequestDoesNotCancelAnActionThatAlreadyRuns() = runTest {
        val store = FakeSessionStore()
        val retry = retryWith(store)
        val server = CompletableDeferred<Unit>()
        var finished = 0

        retry.require {
            runs++
            server.await()
            finished++
        }
        retry.loginHandled()
        store.save(session)
        runCurrent()
        retry.require {}
        runCurrent()
        server.complete(Unit)
        runCurrent()

        assertEquals(1, runs)
        assertEquals(1, finished)
    }

    // A login can save the session before the waiting coroutine has woken up, and a new 401 in that moment finds the
    // session, so it runs its action at once and replaces the waiting one. Nobody needs a login any more, so
    // loginRequired must go back to false, or the screen would open a needless login.
    @Test
    fun stopsAskingWhenANewRequestFindsTheSessionBeforeTheWaitingOneWokeUp() = runTest {
        val store = FakeSessionStore()
        val retry = retryWith(store)
        var secondRuns = 0

        retry.require(action)
        assertTrue(retry.loginRequired.value)
        // No runCurrent() here: the waiting coroutine has not resumed yet when the second 401 arrives.
        store.save(session)
        retry.require { secondRuns++ }
        runCurrent()

        assertFalse(retry.loginRequired.value)
        assertEquals(1, secondRuns)
        assertEquals(0, runs)
    }

    // A 401 in the direct retry after which the plugin cleared the session means the token really expired, not that
    // the token never reaches our API. That is no reason to give up: the user logs in and the action runs then.
    @Test
    fun asksForLoginWhenTheDirectRetryGetsA401WithoutASession() = runTest {
        val store = FakeSessionStore(session)
        val retry = retryWith(store)
        var accepted: Boolean? = null
        var nextRuns = 0

        retry.require {
            // The 401 of the direct retry; the plugin cleared the session before the ViewModel saw it.
            store.clear()
            accepted = retry.require { nextRuns++ }
        }
        runCurrent()

        assertEquals(true, accepted)
        assertTrue(retry.loginRequired.value)

        retry.loginHandled()
        store.save(session)
        runCurrent()

        assertEquals(1, nextRuns)
    }

    // Two ViewModels each have their own LoginRetry. The direct retry of one is not the direct retry of the other, so
    // a 401 that the other gets from inside it still gets its own retry.
    @Test
    fun anotherLoginRetryDoesNotTreatTheDirectRetryAsItsOwn() = runTest {
        val store = FakeSessionStore(session)
        val retryA = retryWith(store)
        val retryB = retryWith(store)
        var accepted: Boolean? = null
        var otherRuns = 0

        retryA.require {
            accepted = retryB.require { otherRuns++ }
        }
        runCurrent()

        assertEquals(true, accepted)
        assertEquals(1, otherRuns)
    }

    // The action that runs after a login is not a direct retry. If it gets a 401 while there is a session, the 401
    // belonged to an older token, so it gets its one direct retry like any other action.
    @Test
    fun theActionAfterALoginGetsItsOwnRetry() = runTest {
        val store = FakeSessionStore()
        val retry = retryWith(store)
        var afterLogin: Boolean? = null
        lateinit var reserve: suspend () -> Unit
        // Every attempt gets a 401, like a ViewModel that asks again each time.
        reserve = {
            runs++
            val attempt = runs
            val accepted = retry.require(reserve)
            if (attempt == 1) afterLogin = accepted
        }

        retry.require(reserve)
        retry.loginHandled()
        store.save(session)
        runCurrent()

        assertEquals(true, afterLogin)
        assertEquals(2, runs)
    }

    // The mark of the direct retry follows the coroutine: a child that the action starts in the same work still
    // belongs to the retry and gives up, while a coroutine started in another scope, such as viewModelScope, is
    // another action and gets its own retry.
    @Test
    fun onlyAChildCoroutineOfTheDirectRetryGivesUp() = runTest {
        val store = FakeSessionStore(session)
        val retry = retryWith(store)
        var child: Boolean? = null
        var otherScope: Boolean? = null
        var sessionAtChild = false
        var sessionAtOtherScope = false

        retry.require {
            coroutineScope {
                launch {
                    sessionAtChild = store.session.first() != null
                    child = retry.require {}
                }
            }
            backgroundScope.launch {
                sessionAtOtherScope = store.session.first() != null
                otherScope = retry.require {}
            }
        }
        runCurrent()

        assertTrue(sessionAtChild)
        assertTrue(sessionAtOtherScope)
        assertEquals(false, child)
        assertEquals(true, otherScope)
    }

    // The ViewModel shows "Log in om verder te gaan." only when an action was really dropped (Eva on #214). Back from
    // the login without a session is that moment, so onShown must say so.
    @Test
    fun onShownReportsThatItDroppedTheAction() = runTest {
        val store = FakeSessionStore()
        val retry = retryWith(store)

        retry.require(action)
        retry.loginHandled()
        val dropped = retry.onShown()
        store.save(session)
        runCurrent()

        assertTrue(dropped)
        assertEquals(0, runs)
    }

    // The race of Eva's comment on #214: the screen is shown (or rotated) before it opened the login. Nothing is
    // dropped, so the ViewModel must not show the error.
    @Test
    fun onShownReportsNothingDroppedBeforeTheLoginWasOpened() = runTest {
        val retry = retryWith(FakeSessionStore())

        retry.require(action)

        assertFalse(retry.onShown())
    }

    // Back from the login with a session: the user logged in, so the waiting action goes on and nothing was dropped.
    // No runCurrent() before onShown, so the action still waits when onShown looks.
    @Test
    fun onShownReportsNothingDroppedWithASession() = runTest {
        val store = FakeSessionStore()
        val retry = retryWith(store)

        retry.require(action)
        retry.loginHandled()
        store.save(session)
        val dropped = retry.onShown()
        runCurrent()

        assertFalse(dropped)
        assertEquals(1, runs)
    }

    // A screen without a 401 is shown all the time, logged out too. With no action waiting there is nothing to drop.
    @Test
    fun onShownReportsNothingDroppedWhenNothingWaits() = runTest {
        val retry = retryWith(FakeSessionStore())

        assertFalse(retry.onShown())
    }

    // The action already ran after a login, and the user logged out later. The login was opened and there is no
    // session, but the action is no longer waiting, so nothing is dropped.
    @Test
    fun onShownReportsNothingDroppedAfterTheActionRan() = runTest {
        val store = FakeSessionStore()
        val retry = retryWith(store)

        retry.require(action)
        retry.loginHandled()
        store.save(session)
        runCurrent()
        store.clear()

        assertFalse(retry.onShown())
        assertEquals(1, runs)
    }

    // A rotation after coming back without a login shows the screen again, still logged out. The action was already
    // dropped, so it must not be reported twice (the ViewModel would show the error again over a retry in progress).
    @Test
    fun onShownReportsADropOnlyOnce() = runTest {
        val retry = retryWith(FakeSessionStore())

        retry.require(action)
        retry.loginHandled()
        val first = retry.onShown()
        runCurrent()
        val second = retry.onShown()

        assertTrue(first)
        assertFalse(second)
    }

    // A store that reads from disk makes onShown wait for the session. A second tap in that moment replaces the
    // waiting action; onShown then still sees "no session", but what it looked at is gone. It must not report a drop,
    // and the new action must still run after a login (S-04).
    @Test
    fun keepsTheNewActionWhenItReplacesTheWaitingOneWhileOnShownReads() = runTest {
        val store = HeldSessionStore()
        val retry = LoginRetry(store, backgroundScope).also { runCurrent() }
        var secondRuns = 0
        var dropped: Boolean? = null

        retry.require(action)
        retry.loginHandled()
        store.holdNextRead()
        launch { dropped = retry.onShown() }
        runCurrent()
        retry.require { secondRuns++ }
        store.finishHeldRead()
        runCurrent()
        retry.loginHandled()
        store.save(session)
        runCurrent()

        assertEquals(false, dropped)
        assertEquals(0, runs)
        assertEquals(1, secondRuns)
    }

    // The same wait, but now the login saves the session while onShown reads, and the waiting coroutine starts the
    // action. onShown's read still answers "no session" from before, yet the user did log in: nothing was dropped, and
    // the action runs once (S-04).
    @Test
    fun keepsTheWaitingActionWhenItStartsWhileOnShownReads() = runTest {
        val store = HeldSessionStore()
        val retry = LoginRetry(store, backgroundScope).also { runCurrent() }
        var dropped: Boolean? = null

        retry.require(action)
        retry.loginHandled()
        store.holdNextRead()
        launch { dropped = retry.onShown() }
        runCurrent()
        store.save(session)
        runCurrent()
        store.finishHeldRead()
        runCurrent()

        assertEquals(false, dropped)
        assertEquals(1, runs)
    }
}

// A session store whose next read can be held, like a store that still reads from disk. Only the read that starts
// after holdNextRead() waits, so the coroutine that require() starts reads at once. The held read answers with the
// session of the moment it started, even if a login saved one in the meantime.
private class HeldSessionStore : SessionStore {
    private val current = MutableStateFlow<Session?>(null)
    private var holdNext = false
    private val release = CompletableDeferred<Unit>()

    override val session: Flow<Session?> = flow {
        if (holdNext) {
            holdNext = false
            val seen = current.value
            release.await()
            emit(seen)
        }
        emitAll(current)
    }

    override suspend fun save(session: Session) {
        current.value = session
    }

    override suspend fun clear() {
        current.value = null
    }

    fun holdNextRead() {
        holdNext = true
    }

    fun finishHeldRead() {
        release.complete(Unit)
    }
}
