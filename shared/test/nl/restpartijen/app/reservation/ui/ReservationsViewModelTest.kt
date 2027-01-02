package nl.restpartijen.app.reservation.ui

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import nl.restpartijen.app.core.error.ErrorMessage
import nl.restpartijen.app.core.error.assertErrorMessage
import nl.restpartijen.app.core.model.Session
import nl.restpartijen.app.core.network.ApiError
import nl.restpartijen.app.core.network.ApiResult
import nl.restpartijen.app.core.session.FakeSessionStore
import nl.restpartijen.app.reservation.data.FakeOwnReservationsRepository
import nl.restpartijen.app.reservation.data.OwnReservation
import nl.restpartijen.app.reservation.data.ownReservation
import nl.restpartijen.app.reservation.data.reservedProduct
import nl.restpartijen.app.reservation.data.unauthorized
import nl.restpartijen.core.Role
import nl.restpartijen.core.reservation.model.ReservationStatus
import org.jetbrains.compose.resources.StringResource
import shared.generated.resources.Res
import shared.generated.resources.error_forbidden
import shared.generated.resources.error_login_required
import shared.generated.resources.error_network
import shared.generated.resources.error_not_found
import shared.generated.resources.error_server
import shared.generated.resources.reservations_cancel_conflict
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

// The ViewModel test of My reservations (US-06, #170): the real ViewModel and LoginRetry, with a fake repository and a
// session in memory. The part about the 401 is also the "expired token" scenario of #191.
@OptIn(ExperimentalCoroutinesApi::class)
class ReservationsViewModelTest {
    private val session = Session("test-token", Role.COLLECTOR, supplierId = null)
    private val otherSession = Session("other-token", Role.COLLECTOR, supplierId = null)
    private val sessionStore = FakeSessionStore(session)

    private val cheese = ownReservation(id = 5)
    private val bread = ownReservation(id = 6)
    private val repository = FakeOwnReservationsRepository(sessionStore, listOf(cheese, bread))
    private val viewModel by lazy { ReservationsViewModel(repository, sessionStore) }

    private val state get() = viewModel.uiState.value

    @BeforeTest
    fun setMainDispatcher() {
        // Unconfined: a launched coroutine runs straight away, so the state is final after each call.
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @AfterTest
    fun resetMainDispatcher() {
        Dispatchers.resetMain()
    }

    // The screen collecting uiState: only then does the ViewModel follow the session. The list that comes back gets
    // every state from here on.
    private fun TestScope.watch(): List<ReservationsUiState> {
        val states = mutableListOf<ReservationsUiState>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect { states += it } }
        return states
    }

    // Most tests start here: the screen is open and shows its first list.
    private fun TestScope.showLoadedList() {
        watch()
        viewModel.onShown()
        assertLoaded(cheese, bread)
    }

    private fun assertLoaded(vararg expected: OwnReservation) =
        assertEquals(ReservationList.Loaded(expected.toList()), state.list)

    private fun assertListError(text: StringResource, canRetry: Boolean) {
        val error = assertIs<ReservationList.Error>(state.list)
        assertErrorMessage(ErrorMessage(text), error.message)
        assertEquals(canRetry, error.canRetry)
    }

    private fun assertCancelError(text: StringResource) =
        assertErrorMessage(ErrorMessage(text), assertNotNull(state.cancelError))

    private fun conflict() = ApiResult.Failure(ApiError.Http(409, "Only an ACTIVE reservation can be cancelled"))

    // --- Loading the list ---

    // #230: nothing starts by itself.
    @Test
    fun loadsNothingBeforeTheScreenIsShown() = runTest {
        watch()

        assertEquals(0, repository.loads)
        assertEquals(ReservationsUiState(), state)
        assertEquals(ReservationList.Loading, state.list)
    }

    @Test
    fun showsLoadingAndThenTheReservations() = runTest {
        // Arrange
        val answer = CompletableDeferred<Unit>()
        repository.nextLoad {
            answer.await()
            ApiResult.Success(listOf(bread, cheese))
        }
        watch()

        // Act
        viewModel.onShown()

        // Assert
        assertEquals(ReservationList.Loading, state.list)

        // Act
        answer.complete(Unit)

        // Assert: in the order of the repository.
        assertLoaded(bread, cheese)
        assertEquals(1, repository.loads)
        assertFalse(viewModel.loginRequired.value)
    }

    // No reservations is not an error; the screen has a text for it.
    @Test
    fun showsAnEmptyList() = runTest {
        repository.reservations = emptyList()
        watch()

        viewModel.onShown()

        assertLoaded()
    }

    // The product was reserved on another tab, so showing the screen again must load again.
    @Test
    fun showingTheScreenAgainLoadsAgainAndKeepsTheListMeanwhile() = runTest {
        // Arrange
        showLoadedList()
        val new = ownReservation(id = 7)
        val answer = CompletableDeferred<Unit>()
        repository.nextLoad {
            answer.await()
            ApiResult.Success(listOf(new, cheese, bread))
        }

        // Act
        viewModel.onShown()

        // Assert
        assertLoaded(cheese, bread)

        // Act
        answer.complete(Unit)

        // Assert
        assertLoaded(new, cheese, bread)
    }

    @Test
    fun aFailedRefreshKeepsTheList() = runTest {
        showLoadedList()
        repository.nextLoad { ApiResult.Failure(ApiError.Network) }

        viewModel.onShown()

        assertEquals(2, repository.loads)
        assertLoaded(cheese, bread)
    }

    // #191, no network: the message with "Opnieuw", and a tap on it shows Loading and then the list.
    @Test
    fun tryingAgainAfterANetworkErrorLoadsTheList() = runTest {
        // Arrange
        repository.nextLoad { ApiResult.Failure(ApiError.Network) }
        watch()
        viewModel.onShown()
        assertListError(Res.string.error_network, canRetry = true)
        val answer = CompletableDeferred<Unit>()
        repository.nextLoad {
            answer.await()
            ApiResult.Success(listOf(cheese))
        }

        // Act
        viewModel.load()

        // Assert
        assertEquals(ReservationList.Loading, state.list)

        // Act
        answer.complete(Unit)

        // Assert
        assertLoaded(cheese)
    }

    @Test
    fun aServerErrorCanBeRetried() = runTest {
        repository.nextLoad { ApiResult.Failure(ApiError.Http(500, "Internal error")) }
        watch()

        viewModel.onShown()

        assertListError(Res.string.error_server, canRetry = true)
    }

    // A supplier has no reservations: the API answers 403, and trying again gives the same answer.
    @Test
    fun aSupplierGetsTheForbiddenTextWithoutRetry() = runTest {
        repository.nextLoad { ApiResult.Failure(ApiError.Http(403, "Forbidden")) }
        watch()

        viewModel.onShown()

        assertListError(Res.string.error_forbidden, canRetry = false)
        assertFalse(viewModel.loginRequired.value)
    }

    // --- Cancelling ---

    @Test
    fun cancellingRemovesTheReservationAndLoadsAgain() = runTest {
        // Arrange
        showLoadedList()
        val cancelAnswer = CompletableDeferred<Unit>()
        val loadAnswer = CompletableDeferred<Unit>()
        val breadNow = bread.copy(status = ReservationStatus.COLLECTED)
        repository.nextCancel {
            cancelAnswer.await()
            ApiResult.Success(Unit)
        }
        repository.nextLoad {
            loadAnswer.await()
            ApiResult.Success(listOf(breadNow))
        }

        // Act
        viewModel.cancel(5)

        // Assert: still in the list, because the server has not answered yet.
        assertEquals(5L, state.cancellingId)
        assertLoaded(cheese, bread)

        // Act
        cancelAnswer.complete(Unit)

        // Assert: gone at once, before the new list is there.
        assertLoaded(bread)
        assertEquals(2, repository.loads)

        // Act
        loadAnswer.complete(Unit)

        // Assert
        assertEquals(ReservationsUiState(ReservationList.Loaded(listOf(breadNow))), state)
        assertEquals(listOf(5L), repository.cancelRequests)
    }

    // The cancel succeeded, so a failed refresh after it must not bring the reservation back or look like an error.
    @Test
    fun theReservationStaysAwayWhenTheRefreshAfterCancellingFails() = runTest {
        showLoadedList()
        repository.nextLoad { ApiResult.Failure(ApiError.Network) }

        viewModel.cancel(5)

        assertEquals(ReservationsUiState(ReservationList.Loaded(listOf(bread))), state)
    }

    // A refresh that started before the cancel still has the cancelled reservation in its answer.
    @Test
    fun aLateAnswerFromBeforeTheCancelDoesNotBringTheReservationBack() = runTest {
        // Arrange
        showLoadedList()
        val answer = CompletableDeferred<Unit>()
        repository.nextLoad {
            answer.await()
            ApiResult.Success(listOf(cheese, bread))
        }
        viewModel.onShown()

        // Act
        viewModel.cancel(5)
        answer.complete(Unit)

        // Assert
        assertLoaded(bread)
    }

    // Collected or lapsed since the list was loaded. The message must outlive the refresh, or nobody could read it.
    @Test
    fun aConflictShowsTheMessageAndLoadsAgain() = runTest {
        // Arrange
        showLoadedList()
        val collected = cheese.copy(status = ReservationStatus.COLLECTED)
        val answer = CompletableDeferred<Unit>()
        repository.nextCancel { conflict() }
        repository.nextLoad {
            answer.await()
            ApiResult.Success(listOf(collected, bread))
        }

        // Act
        viewModel.cancel(5)

        // Assert
        assertCancelError(Res.string.reservations_cancel_conflict)
        assertLoaded(cheese, bread)
        assertEquals(2, repository.loads)

        // Act
        answer.complete(Unit)

        // Assert
        assertCancelError(Res.string.reservations_cancel_conflict)
        assertLoaded(collected, bread)
        assertNull(state.cancellingId)
    }

    @Test
    fun aReservationThatNoLongerExistsShowsTheNotFoundTextAndLoadsAgain() = runTest {
        showLoadedList()
        repository.nextCancel { ApiResult.Failure(ApiError.Http(404, "Reservation not found")) }
        repository.reservations = listOf(bread)

        viewModel.cancel(5)

        assertCancelError(Res.string.error_not_found)
        assertLoaded(bread)
        assertNull(state.cancellingId)
    }

    @Test
    fun aNetworkErrorWhileCancellingKeepsTheList() = runTest {
        showLoadedList()
        repository.nextCancel { ApiResult.Failure(ApiError.Network) }

        viewModel.cancel(5)

        assertCancelError(Res.string.error_network)
        assertLoaded(cheese, bread)
        assertNull(state.cancellingId)
    }

    @Test
    fun theMessageCanBeDismissed() = runTest {
        showLoadedList()
        repository.nextCancel { conflict() }
        viewModel.cancel(5)
        assertNotNull(state.cancelError)

        viewModel.dismissCancelError()

        assertNull(state.cancelError)
        assertLoaded(cheese, bread)
    }

    // An old message next to a new attempt would look like the answer to that attempt.
    @Test
    fun cancellingAgainClearsTheOldMessage() = runTest {
        // Arrange
        showLoadedList()
        repository.nextCancel { ApiResult.Failure(ApiError.Network) }
        viewModel.cancel(5)
        assertNotNull(state.cancelError)
        val answer = CompletableDeferred<Unit>()
        repository.nextCancel {
            answer.await()
            ApiResult.Success(Unit)
        }

        // Act
        viewModel.cancel(5)

        // Assert
        assertNull(state.cancelError)
        assertEquals(5L, state.cancellingId)
        // Lets the waiting call finish, so no coroutine stays open after the test.
        answer.complete(Unit)
    }

    // A double tap, or a tap on another card: one cancel at a time.
    @Test
    fun aSecondCancelWhileOneRunsSendsNoRequest() = runTest {
        // Arrange
        showLoadedList()
        val answer = CompletableDeferred<Unit>()
        repository.nextCancel {
            answer.await()
            ApiResult.Success(Unit)
        }
        viewModel.cancel(5)

        // Act
        viewModel.cancel(5)
        viewModel.cancel(6)

        // Assert
        assertEquals(listOf(5L), repository.cancelRequests)
        assertEquals(5L, state.cancellingId)

        // Act: once the first one is done, the next one may go.
        answer.complete(Unit)
        viewModel.cancel(6)

        // Assert
        assertEquals(listOf(5L, 6L), repository.cancelRequests)
    }

    // --- A failed refresh ---
    // The old list stays, so without refreshFailed nothing would tell the user that it may be out of date.

    @Test
    fun aFailedRefreshIsReportedAndKeepsTheList() = runTest {
        val list = ReservationList.Loaded(listOf(cheese, bread))
        showLoadedList()
        assertFalse(state.refreshFailed)
        repository.nextLoad { ApiResult.Failure(ApiError.Network) }

        viewModel.onShown()

        assertEquals(ReservationsUiState(list, refreshFailed = true), state)

        // The screen has told the user.
        viewModel.refreshFailureShown()

        assertEquals(ReservationsUiState(list, refreshFailed = false), state)
    }

    @Test
    fun everyFailedRefreshIsReported() = runTest {
        showLoadedList()
        repeat(2) { repository.nextLoad { ApiResult.Failure(ApiError.Network) } }
        viewModel.load()
        assertTrue(state.refreshFailed)
        viewModel.refreshFailureShown()

        viewModel.load()

        assertTrue(state.refreshFailed)
        assertLoaded(cheese, bread)
    }

    // The old failure says nothing about the new load. Not reported by the screen yet, so only the load can reset it.
    @Test
    fun aNewLoadForgetsTheOldFailureAtOnce() = runTest {
        // Arrange
        showLoadedList()
        repository.nextLoad { ApiResult.Failure(ApiError.Network) }
        viewModel.load()
        assertTrue(state.refreshFailed)
        val answer = CompletableDeferred<Unit>()
        repository.nextLoad {
            answer.await()
            ApiResult.Success(listOf(bread))
        }

        // Act
        viewModel.load()

        // Assert
        assertFalse(state.refreshFailed)

        // Act
        answer.complete(Unit)

        // Assert
        assertEquals(ReservationsUiState(ReservationList.Loaded(listOf(bread))), state)
    }

    // Without a list the error itself is on the screen, so a second message is not needed. Also not for "Opnieuw".
    @Test
    fun aFailureWithoutAListIsOnlyAnError() = runTest {
        repeat(2) { repository.nextLoad { ApiResult.Failure(ApiError.Network) } }
        watch()

        viewModel.onShown()

        assertListError(Res.string.error_network, canRetry = true)
        assertFalse(state.refreshFailed)

        viewModel.load()

        assertListError(Res.string.error_network, canRetry = true)
        assertFalse(state.refreshFailed)
    }

    @Test
    fun aFailedRefreshAfterAConflictIsReportedToo() =
        failRefreshAfterCancel(conflict(), Res.string.reservations_cancel_conflict)

    @Test
    fun aFailedRefreshAfterANotFoundIsReportedToo() = failRefreshAfterCancel(
        ApiResult.Failure(ApiError.Http(404, "Reservation not found")),
        Res.string.error_not_found,
    )

    // The cancel showed that the list is out of date, and now it stays that way: the user has to know both.
    private fun failRefreshAfterCancel(cancelAnswer: ApiResult<Unit>, message: StringResource) = runTest {
        showLoadedList()
        repository.nextCancel { cancelAnswer }
        repository.nextLoad { ApiResult.Failure(ApiError.Network) }

        viewModel.cancel(5)

        assertCancelError(message)
        assertTrue(state.refreshFailed)
        assertLoaded(cheese, bread)
    }

    // Only the refresh right after the cancel is silent (theReservationStaysAwayWhenTheRefreshAfterCancellingFails).
    @Test
    fun aLaterFailedRefreshAfterASuccessfulCancelIsReported() = runTest {
        showLoadedList()
        repeat(2) { repository.nextLoad { ApiResult.Failure(ApiError.Network) } }
        viewModel.cancel(5)
        assertFalse(state.refreshFailed)

        viewModel.onShown()

        assertEquals(ReservationsUiState(ReservationList.Loaded(listOf(bread)), refreshFailed = true), state)
    }

    // LoginRetry sends the refresh after the cancel once more. That is still the same refresh, so still silent.
    @Test
    fun theRefreshAfterASuccessfulCancelStaysSilentAfterA401() = runTest {
        showLoadedList()
        repository.nextLoad { unauthorized }
        repository.nextLoad { ApiResult.Failure(ApiError.Network) }

        viewModel.cancel(5)

        assertEquals(3, repository.loads)
        assertEquals(ReservationsUiState(ReservationList.Loaded(listOf(bread))), state)
    }

    // The newer list is already there, so the failure of the older load no longer matters.
    @Test
    fun anOutdatedLoadThatFailsIsNotReported() = runTest {
        // Arrange
        showLoadedList()
        val answer = CompletableDeferred<Unit>()
        repository.nextLoad {
            answer.await()
            ApiResult.Failure(ApiError.Network)
        }
        viewModel.onShown()
        viewModel.load()

        // Act
        answer.complete(Unit)

        // Assert
        assertEquals(3, repository.loads)
        assertEquals(ReservationsUiState(ReservationList.Loaded(listOf(cheese, bread))), state)
    }

    // The login opens and the refresh goes on after it, so nothing has failed yet.
    @Test
    fun anExpiredTokenIsNotAFailedRefresh() = runTest {
        // Arrange
        showLoadedList()
        repository.nextLoad {
            sessionStore.clear()
            unauthorized
        }

        // Act
        viewModel.onShown()

        // Assert
        assertTrue(viewModel.loginRequired.value)
        assertFalse(state.refreshFailed)

        // Act
        viewModel.loginHandled()
        sessionStore.save(session)

        // Assert
        assertEquals(ReservationsUiState(ReservationList.Loaded(listOf(cheese, bread))), state)
    }

    // The message is about a list that is no longer there, and could show up for the next user.
    @Test
    fun aLogoutForgetsAFailedRefresh() = runTest {
        showLoadedList()
        repository.nextLoad { ApiResult.Failure(ApiError.Network) }
        viewModel.onShown()
        assertTrue(state.refreshFailed)

        sessionStore.clear()

        assertFalse(state.refreshFailed)
        assertListError(Res.string.error_login_required, canRetry = true)
    }

    @Test
    fun aRefreshThatFailsAfterALogoutIsNotReported() = runTest {
        // Arrange
        showLoadedList()
        val answer = CompletableDeferred<Unit>()
        repository.nextLoad {
            answer.await()
            ApiResult.Failure(ApiError.Network)
        }
        viewModel.onShown()

        // Act
        sessionStore.clear()
        answer.complete(Unit)

        // Assert
        assertFalse(state.refreshFailed)
        assertListError(Res.string.error_login_required, canRetry = true)
    }

    // --- A product that could not be loaded ---
    // The reservations came in, but the request for one of the products failed. Only that card is affected.

    // Nothing better is known yet, also not after a second failure. The other card is complete.
    @Test
    fun aProductThatNeverLoadedStaysMarked() = runTest {
        val failed = ownReservation(id = 5, product = null, productLoadFailed = true)
        repository.reservations = listOf(failed, bread)
        watch()

        viewModel.onShown()

        assertEquals(ReservationsUiState(ReservationList.Loaded(listOf(failed, bread))), state)

        viewModel.load()

        assertEquals(2, repository.loads)
        assertLoaded(failed, bread)
    }

    // Two products and another order, so a product that is kept by its place in the list ends up on the wrong card. The
    // status and the price differ too: only the product may come from the old list.
    @Test
    fun aFailedProductKeepsTheOneOnTheScreen() = runTest {
        // Arrange
        val apples = ownReservation(id = 5, product = reservedProduct(name = "Appels"))
        val pears = ownReservation(id = 6, product = reservedProduct(name = "Peren"))
        repository.reservations = listOf(apples, pears)
        watch()
        viewModel.onShown()
        val applesNow = ownReservation(
            id = 5,
            status = ReservationStatus.COLLECTED,
            reservedPriceCents = 100,
            product = null,
            productLoadFailed = true,
        )
        val pearsNow = pears.copy(product = reservedProduct(name = "Rijpe peren"))
        repository.reservations = listOf(pearsNow, applesNow)
        val expected = applesNow.copy(product = reservedProduct(name = "Appels"), productLoadFailed = false)

        // Act
        viewModel.onShown()

        // Assert
        assertLoaded(pearsNow, expected)

        // Act: it fails once more, so the kept product has to be kept again.
        viewModel.load()

        // Assert
        assertEquals(3, repository.loads)
        assertLoaded(pearsNow, expected)
    }

    // That the product was removed is known too, and it does not come back.
    @Test
    fun aFailedProductThatWasRemovedStaysRemoved() = runTest {
        val removed = ownReservation(id = 5, product = null)
        repository.reservations = listOf(removed, bread)
        watch()
        viewModel.onShown()
        repository.reservations = listOf(removed.copy(productLoadFailed = true), bread)

        viewModel.onShown()

        assertEquals(2, repository.loads)
        assertLoaded(removed, bread)
    }

    @Test
    fun aLaterGoodLoadReplacesTheFailedProduct() = runTest {
        val failed = ownReservation(id = 5, product = null, productLoadFailed = true)
        repository.reservations = listOf(failed, bread)
        watch()
        viewModel.onShown()
        assertLoaded(failed, bread)
        repository.reservations = listOf(cheese, bread)

        viewModel.load()

        assertLoaded(cheese, bread)
    }

    // A kept product is only for when nothing newer is known: here the product was removed in the meantime.
    @Test
    fun aLaterGoodLoadReplacesTheKeptProduct() = runTest {
        // Arrange
        showLoadedList()
        repository.reservations = listOf(cheese.copy(product = null, productLoadFailed = true), bread)
        viewModel.load()
        assertLoaded(cheese, bread)
        val removed = cheese.copy(product = null)
        repository.reservations = listOf(removed, bread)

        // Act
        viewModel.load()

        // Assert
        assertLoaded(removed, bread)
    }

    // --- 401 while loading (K-A3, #191) ---

    // Opening the tab without a login.
    @Test
    fun withoutASessionTheListLoadsAfterTheLogin() = runTest {
        // Arrange
        sessionStore.clear()
        watch()

        // Act
        viewModel.onShown()

        // Assert
        assertTrue(viewModel.loginRequired.value)

        // Act
        viewModel.loginHandled()

        // Assert: otherwise the screen would open the login again.
        assertFalse(viewModel.loginRequired.value)

        // Act: the login screen saves the session, and then My reservations is shown again.
        sessionStore.save(session)
        viewModel.onShown()

        // Assert
        assertLoaded(cheese, bread)
        assertFalse(viewModel.loginRequired.value)
    }

    // An expired token: the plugin clears the session first, and only then does the 401 reach the ViewModel (A-30). The
    // ViewModel sees the session go away in between, as with a logout, but it must still open the login.
    @Test
    fun anExpiredTokenOpensTheLoginAndTheListLoadsAfterIt() = runTest {
        // Arrange
        val answer = CompletableDeferred<Unit>()
        repository.nextLoad {
            sessionStore.clear()
            answer.await()
            unauthorized
        }
        watch()
        viewModel.onShown()

        // Act
        answer.complete(Unit)

        // Assert
        assertTrue(viewModel.loginRequired.value)

        // Act: without onShown(), so this is the waiting load that goes on.
        viewModel.loginHandled()
        sessionStore.save(session)

        // Assert
        assertLoaded(cheese, bread)
        assertFalse(viewModel.loginRequired.value)
    }

    // The 401 belonged to an older token: the session is still there, so no login is needed.
    @Test
    fun withASessionA401LoadsOnceMore() = runTest {
        repository.nextLoad { unauthorized }
        watch()

        viewModel.onShown()

        assertEquals(2, repository.loads)
        assertLoaded(cheese, bread)
        assertFalse(viewModel.loginRequired.value)
    }

    @Test
    fun aSecond401WithASessionShowsTheError() = runTest {
        repeat(2) { repository.nextLoad { unauthorized } }
        watch()

        viewModel.onShown()

        assertEquals(2, repository.loads)
        assertListError(Res.string.error_login_required, canRetry = false)
        assertFalse(viewModel.loginRequired.value)
    }

    // Back without logging in: the text with "Opnieuw". A rotation then must not open the login again, but a tap on
    // "Opnieuw" must.
    @Test
    fun comingBackWithoutALoginShowsTheLoginTextWithRetry() = runTest {
        // Arrange
        sessionStore.clear()
        watch()
        viewModel.onShown()
        viewModel.loginHandled()

        // Act
        viewModel.onShown()

        // Assert
        assertListError(Res.string.error_login_required, canRetry = true)
        assertFalse(viewModel.loginRequired.value)

        // Act: a rotation.
        viewModel.onShown()

        // Assert
        assertListError(Res.string.error_login_required, canRetry = true)
        assertFalse(viewModel.loginRequired.value)

        // Act
        viewModel.load()

        // Assert
        assertTrue(viewModel.loginRequired.value)
    }

    // --- 401 while cancelling (K-A3, #191) ---

    // The token expires while the list is open. The cancel waits for the login and then still goes through.
    @Test
    fun anExpiredTokenOpensTheLoginAndTheCancelGoesOnAfterIt() = runTest {
        // Arrange
        showLoadedList()
        val answer = CompletableDeferred<Unit>()
        repository.nextCancel {
            sessionStore.clear()
            answer.await()
            unauthorized
        }

        // Act
        viewModel.cancel(5)
        answer.complete(Unit)

        // Assert
        assertTrue(viewModel.loginRequired.value)
        assertEquals(5L, state.cancellingId)

        // Act: it still waits, so another cancel does nothing.
        viewModel.loginHandled()
        viewModel.cancel(6)

        // Assert
        assertEquals(listOf(5L), repository.cancelRequests)

        // Act
        sessionStore.save(session)
        viewModel.onShown()

        // Assert
        assertEquals(listOf(5L, 5L), repository.cancelRequests)
        assertEquals(ReservationsUiState(ReservationList.Loaded(listOf(bread))), state)
        assertFalse(viewModel.loginRequired.value)
    }

    // LoginRetry keeps one action. A refresh with the same expired token must not take the place of the cancel, or the
    // cancel would never be sent and its button would stay off.
    @Test
    fun aLate401OfARefreshDoesNotReplaceTheWaitingCancel() = runTest {
        // Arrange
        showLoadedList()
        val refreshAnswer = CompletableDeferred<Unit>()
        repository.nextLoad {
            refreshAnswer.await()
            unauthorized
        }
        repository.nextCancel {
            sessionStore.clear()
            unauthorized
        }
        viewModel.onShown()
        viewModel.cancel(5)
        assertTrue(viewModel.loginRequired.value)

        // Act
        refreshAnswer.complete(Unit)
        viewModel.loginHandled()
        sessionStore.save(session)

        // Assert
        assertEquals(listOf(5L, 5L), repository.cancelRequests)
        assertEquals(ReservationsUiState(ReservationList.Loaded(listOf(bread))), state)
        assertFalse(viewModel.loginRequired.value)
    }

    // Nobody expects a reservation to disappear at a later login, so going back drops the cancel (#106).
    @Test
    fun comingBackWithoutALoginDropsTheCancel() = runTest {
        // Arrange
        showLoadedList()
        repository.nextCancel {
            sessionStore.clear()
            unauthorized
        }
        viewModel.cancel(5)
        assertTrue(viewModel.loginRequired.value)
        viewModel.loginHandled()

        // Act
        viewModel.onShown()

        // Assert
        assertNull(state.cancellingId)
        assertListError(Res.string.error_login_required, canRetry = true)

        // Act: a login later on, and the screen is shown.
        sessionStore.save(session)
        viewModel.onShown()

        // Assert
        assertEquals(listOf(5L), repository.cancelRequests)
        assertLoaded(cheese, bread)
    }

    @Test
    fun withASessionA401CancelsOnceMore() = runTest {
        showLoadedList()
        repository.nextCancel { unauthorized }

        viewModel.cancel(5)

        assertEquals(listOf(5L, 5L), repository.cancelRequests)
        assertEquals(ReservationsUiState(ReservationList.Loaded(listOf(bread))), state)
        assertFalse(viewModel.loginRequired.value)
    }

    @Test
    fun aSecond401WhileCancellingShowsTheError() = runTest {
        showLoadedList()
        repeat(2) { repository.nextCancel { unauthorized } }

        viewModel.cancel(5)

        assertEquals(listOf(5L, 5L), repository.cancelRequests)
        assertCancelError(Res.string.error_login_required)
        assertLoaded(cheese, bread)
        assertNull(state.cancellingId)
        assertFalse(viewModel.loginRequired.value)
    }

    // --- Logout and another account ---
    // The ViewModel of the tab lives as long as the app, so it has to follow the session.

    @Test
    fun aLogoutClearsTheListAndTheMessageAtOnce() = runTest {
        // Arrange
        showLoadedList()
        repository.nextCancel { conflict() }
        viewModel.cancel(5)
        assertNotNull(state.cancelError)

        // Act
        sessionStore.clear()

        // Assert: the login does not open by itself, because the user just chose to log out.
        assertListError(Res.string.error_login_required, canRetry = true)
        assertNull(state.cancelError)
        assertFalse(viewModel.loginRequired.value)
    }

    @Test
    fun aLateAnswerAfterALogoutDoesNotFillTheList() = runTest {
        // Arrange
        showLoadedList()
        val answer = CompletableDeferred<Unit>()
        repository.nextLoad {
            answer.await()
            ApiResult.Success(listOf(cheese, bread))
        }
        viewModel.onShown()

        // Act
        sessionStore.clear()
        answer.complete(Unit)

        // Assert
        assertListError(Res.string.error_login_required, canRetry = true)
    }

    // Collects every state after the switch, so a short flash of the old list fails too.
    @Test
    fun anotherAccountNeverSeesTheOldReservations() = runTest {
        // Arrange
        showLoadedList()
        val other = ownReservation(id = 20)
        val answer = CompletableDeferred<Unit>()
        repository.nextLoad {
            answer.await()
            ApiResult.Success(listOf(other))
        }
        sessionStore.clear()
        val states = watch()
        repository.reservations = listOf(other)

        // Act
        sessionStore.save(otherSession)
        viewModel.onShown()
        answer.complete(Unit)

        // Assert
        assertLoaded(other)
        val shown = states.mapNotNull { it.list as? ReservationList.Loaded }.flatMap { it.reservations }
        assertEquals(setOf(other), shown.toSet())
    }

    // Straight from one session to the next, while the list of the first account is still on its way.
    @Test
    fun aLateAnswerForTheOldAccountDoesNotReplaceTheNewList() = runTest {
        // Arrange
        val answer = CompletableDeferred<Unit>()
        repository.nextLoad {
            answer.await()
            ApiResult.Success(listOf(cheese, bread))
        }
        watch()
        viewModel.onShown()
        val other = ownReservation(id = 20)
        repository.reservations = listOf(other)

        // Act
        sessionStore.save(otherSession)
        answer.complete(Unit)

        // Assert
        assertLoaded(other)
    }

    // Straight from one session to the next, while the new list cannot be loaded. A failed refresh normally keeps the
    // list on the screen, but this one belongs to the first account.
    @Test
    fun aFailedLoadForTheNewAccountDoesNotKeepTheOldList() = runTest {
        // Arrange
        showLoadedList()
        val answer = CompletableDeferred<Unit>()
        repository.nextLoad {
            answer.await()
            ApiResult.Failure(ApiError.Network)
        }

        // Act
        sessionStore.save(otherSession)

        // Assert: gone at once, before the answer.
        assertEquals(ReservationList.Loading, state.list)

        // Act
        answer.complete(Unit)

        // Assert
        assertListError(Res.string.error_network, canRetry = true)
    }

    @Test
    fun aFailedProductIsNotFilledInAfterALogout() = failProductForAnotherAccount(logOutFirst = true)

    @Test
    fun aFailedProductIsNotFilledInForTheNextAccount() = failProductForAnotherAccount(logOutFirst = false)

    // The server never gives two accounts the same reservation. The ids are equal here, because only then would a product
    // that was kept for too long show up.
    private fun failProductForAnotherAccount(logOutFirst: Boolean) = runTest {
        // Arrange
        showLoadedList()
        val failed = ownReservation(id = 5, product = null, productLoadFailed = true)
        repository.reservations = listOf(failed)

        // Act
        if (logOutFirst) sessionStore.clear()
        sessionStore.save(otherSession)
        viewModel.onShown()

        // Assert
        assertLoaded(failed)
    }

    @Test
    fun aCancelThatSucceedsAfterALogoutChangesNothing() = logOutDuringCancel(ApiResult.Success(Unit))

    @Test
    fun aCancelThatFailsAfterALogoutShowsNoMessage() = logOutDuringCancel(conflict())

    // The answer arrives when nobody is logged in: a message would be for the next user, and loading the list again
    // would open the login of someone who just logged out.
    private fun logOutDuringCancel(result: ApiResult<Unit>) = runTest {
        // Arrange
        showLoadedList()
        val answer = CompletableDeferred<Unit>()
        repository.nextCancel {
            answer.await()
            result
        }
        viewModel.cancel(5)

        // Act
        sessionStore.clear()
        answer.complete(Unit)

        // Assert
        assertListError(Res.string.error_login_required, canRetry = true)
        assertNull(state.cancelError)
        assertNull(state.cancellingId)
        assertFalse(viewModel.loginRequired.value)
        assertEquals(1, repository.loads)
    }
}
