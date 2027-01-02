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
import nl.restpartijen.app.reservation.data.COLLECTED_AT
import nl.restpartijen.app.reservation.data.FakeOwnReservationsRepository
import nl.restpartijen.app.reservation.data.OwnReservation
import nl.restpartijen.app.reservation.data.ownReservation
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
import shared.generated.resources.reservation_confirm_conflict
import shared.generated.resources.reservation_confirm_outside_window
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

// The ViewModel test of Reservation detail (US-11, #171), in the shape of ReservationsViewModelTest: the real ViewModel
// and LoginRetry, with a fake repository and a session in memory. The reservation on the screen is the one with id 5.
@OptIn(ExperimentalCoroutinesApi::class)
class ReservationDetailViewModelTest {
    private val session = Session("test-token", Role.COLLECTOR, supplierId = null)
    private val otherSession = Session("other-token", Role.COLLECTOR, supplierId = null)
    private val sessionStore = FakeSessionStore(session)

    private val cheese = ownReservation(id = 5)
    private val collectedCheese = cheese.copy(status = ReservationStatus.COLLECTED, collectedAt = COLLECTED_AT)
    private val lapsedCheese = cheese.copy(status = ReservationStatus.LAPSED)
    private val bread = ownReservation(id = 6)

    // Not the first one in the list, so a ViewModel that ignores the id fails.
    private val repository = FakeOwnReservationsRepository(sessionStore, listOf(bread, cheese))
    private val viewModel by lazy { ReservationDetailViewModel(repository, sessionStore, reservationId = 5) }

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

    // The screen collecting uiState. The list that comes back gets every state from here on.
    private fun TestScope.watch(): List<ReservationDetailUiState> {
        val states = mutableListOf<ReservationDetailUiState>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect { states += it } }
        return states
    }

    // Most tests start here: the screen is open and shows the reservation.
    private fun TestScope.showReservation() {
        watch()
        viewModel.onShown()
        assertLoaded(cheese)
    }

    private fun assertLoaded(expected: OwnReservation) = assertEquals(ReservationDetail.Loaded(expected), state.detail)

    // Exactly this reservation: nothing is being confirmed, and there is no message.
    private fun assertOnlyShows(expected: OwnReservation) =
        assertEquals(ReservationDetailUiState(ReservationDetail.Loaded(expected)), state)

    private fun assertDetailError(text: StringResource, canRetry: Boolean) {
        val error = assertIs<ReservationDetail.Error>(state.detail)
        assertErrorMessage(ErrorMessage(text), error.message)
        assertEquals(canRetry, error.canRetry)
    }

    private fun assertConfirmError(text: StringResource) =
        assertErrorMessage(ErrorMessage(text), assertNotNull(state.confirmError))

    private fun httpError(status: Int) = ApiResult.Failure(ApiError.Http(status, "Cannot be collected"))

    private val noNetwork = ApiResult.Failure(ApiError.Network)

    // --- Loading the reservation ---

    // #230: nothing starts by itself.
    @Test
    fun loadsNothingBeforeTheScreenIsShown() = runTest {
        watch()

        assertEquals(0, repository.loads)
        assertEquals(ReservationDetailUiState(), state)
        assertEquals(ReservationDetail.Loading, state.detail)
    }

    // No list yet, for example when Android restores the app on this screen.
    @Test
    fun withoutAListShowsLoadingAndThenTheReservation() = runTest {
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
        assertEquals(ReservationDetail.Loading, state.detail)

        // Act
        answer.complete(Unit)

        // Assert
        assertOnlyShows(cheese)
        assertEquals(1, repository.loads)
        assertFalse(viewModel.loginRequired.value)
    }

    // Opened from the list, so the reservation is known. The refresh only makes it newer.
    @Test
    fun showsWhatTheListAlreadyHasAndRefreshesIt() = runTest {
        // Arrange
        repository.refreshOwnReservations(session)
        val answer = CompletableDeferred<Unit>()
        repository.nextLoad {
            answer.await()
            ApiResult.Success(listOf(bread, lapsedCheese))
        }
        watch()

        // Act
        viewModel.onShown()

        // Assert
        assertLoaded(cheese)
        assertEquals(2, repository.loads)

        // Act
        answer.complete(Unit)

        // Assert
        assertOnlyShows(lapsedCheese)
    }

    @Test
    fun aFailedRefreshKeepsTheReservationWithoutAMessage() = runTest {
        showReservation()
        repository.nextLoad { noNetwork }

        viewModel.onShown()

        assertEquals(2, repository.loads)
        assertOnlyShows(cheese)
    }

    @Test
    fun tryingAgainAfterANetworkErrorShowsTheReservation() = runTest {
        // Arrange
        repository.nextLoad { noNetwork }
        watch()
        viewModel.onShown()
        assertDetailError(Res.string.error_network, canRetry = true)
        val answer = CompletableDeferred<Unit>()
        repository.nextLoad {
            answer.await()
            ApiResult.Success(listOf(cheese))
        }

        // Act
        viewModel.load()

        // Assert
        assertEquals(ReservationDetail.Loading, state.detail)

        // Act
        answer.complete(Unit)

        // Assert
        assertOnlyShows(cheese)
    }

    @Test
    fun aServerErrorCanBeRetried() = runTest {
        repository.nextLoad { httpError(500) }
        watch()

        viewModel.onShown()

        assertDetailError(Res.string.error_server, canRetry = true)
    }

    // A supplier has no reservations: trying again gives the same answer.
    @Test
    fun aSupplierGetsTheForbiddenTextWithoutRetry() = runTest {
        repository.nextLoad { httpError(403) }
        watch()

        viewModel.onShown()

        assertDetailError(Res.string.error_forbidden, canRetry = false)
        assertFalse(viewModel.loginRequired.value)
    }

    // The API has no request for one reservation, so "not found" means: not in the list.
    @Test
    fun anUnknownReservationIsNotFound() = runTest {
        repository.reservations = listOf(bread)
        watch()

        viewModel.onShown()

        assertDetailError(Res.string.error_not_found, canRetry = false)
    }

    // Cancelled on another device while this screen was open.
    @Test
    fun aReservationThatLeavesTheListIsNotFound() = runTest {
        showReservation()
        repository.reservations = listOf(bread)

        viewModel.onShown()

        assertDetailError(Res.string.error_not_found, canRetry = false)
    }

    // --- Confirming the pickup ---

    @Test
    fun confirmingShowsTheReservationAsCollectedAndRefreshesOnce() = runTest {
        // Arrange
        showReservation()
        val confirmAnswer = CompletableDeferred<Unit>()
        val loadAnswer = CompletableDeferred<Unit>()
        repository.nextConfirm {
            confirmAnswer.await()
            ApiResult.Success(Unit)
        }
        repository.nextLoad {
            loadAnswer.await()
            ApiResult.Success(listOf(bread, collectedCheese))
        }

        // Act
        viewModel.confirmPickup()

        // Assert: not collected before the server says so.
        assertEquals(ReservationDetailUiState(ReservationDetail.Loaded(cheese), isConfirming = true), state)

        // Act
        confirmAnswer.complete(Unit)

        // Assert: at once, because the supplier is waiting for it.
        assertLoaded(collectedCheese)

        // Act
        loadAnswer.complete(Unit)

        // Assert
        assertOnlyShows(collectedCheese)
        assertEquals(listOf(5L), repository.confirmRequests)
        assertEquals(2, repository.loads)
    }

    // The pickup is confirmed, so a failed refresh after it must not look like an error.
    @Test
    fun theConfirmationStaysWhenTheRefreshAfterItFails() = runTest {
        showReservation()
        repository.nextLoad { noNetwork }

        viewModel.confirmPickup()

        assertEquals(2, repository.loads)
        assertOnlyShows(collectedCheese)
    }

    // A refresh that started before the confirm still has the reservation as active.
    @Test
    fun aLateAnswerFromBeforeTheConfirmDoesNotUndoIt() = runTest {
        // Arrange
        showReservation()
        val answer = CompletableDeferred<Unit>()
        repository.nextLoad {
            answer.await()
            ApiResult.Success(listOf(bread, cheese))
        }
        viewModel.onShown()

        // Act
        viewModel.confirmPickup()
        answer.complete(Unit)

        // Assert
        assertOnlyShows(collectedCheese)
    }

    // 422: too early or too late. The reservation itself has not changed, so the list is still right.
    @Test
    fun outsideThePickupWindowShowsTheMessageAndKeepsTheReservation() = runTest {
        showReservation()
        repository.nextConfirm { httpError(422) }

        viewModel.confirmPickup()

        assertConfirmError(Res.string.reservation_confirm_outside_window)
        assertLoaded(cheese)
        assertFalse(state.isConfirming)
        assertEquals(1, repository.loads)
    }

    // 409: cancelled or lapsed since the list was loaded. The message waits for the refresh, because that can show that
    // the reservation was collected after all.
    @Test
    fun aConflictRefreshesFirstAndThenShowsTheMessage() = runTest {
        // Arrange
        showReservation()
        val answer = CompletableDeferred<Unit>()
        repository.nextConfirm { httpError(409) }
        repository.nextLoad {
            answer.await()
            ApiResult.Success(listOf(bread, lapsedCheese))
        }

        // Act
        viewModel.confirmPickup()

        // Assert
        assertEquals(2, repository.loads)
        assertNull(state.confirmError)

        // Act
        answer.complete(Unit)

        // Assert
        assertConfirmError(Res.string.reservation_confirm_conflict)
        assertLoaded(lapsedCheese)
        assertFalse(state.isConfirming)
    }

    @Test
    fun aConflictShowsTheMessageAlsoWhenTheRefreshFails() = runTest {
        showReservation()
        repository.nextConfirm { httpError(409) }
        repository.nextLoad { noNetwork }

        viewModel.confirmPickup()

        assertConfirmError(Res.string.reservation_confirm_conflict)
        assertLoaded(cheese)
        assertFalse(state.isConfirming)
    }

    // The first confirm reached the server, but its answer got lost. The second one gives a 409, while the pickup did
    // succeed: the supplier must see the confirmation, and no error, not even for a moment.
    @Test
    fun aConflictOnAReservationThatWasCollectedShowsNoError() = runTest {
        // Arrange
        showReservation()
        repository.nextConfirm { noNetwork }
        viewModel.confirmPickup()
        assertConfirmError(Res.string.error_network)
        assertLoaded(cheese)
        repository.reservations = listOf(bread, collectedCheese)
        repository.nextConfirm { httpError(409) }
        val states = watch()

        // Act
        viewModel.confirmPickup()

        // Assert
        assertOnlyShows(collectedCheese)
        val collected = states.filter { it.detail == ReservationDetail.Loaded(collectedCheese) }
        assertTrue(collected.isNotEmpty())
        assertTrue(collected.all { it.confirmError == null }, "An error next to the confirmation in $collected")
    }

    // The same, but found out by showing the screen again instead of by a second tap.
    @Test
    fun anOldMessageGoesAwayOnceTheReservationIsCollected() = runTest {
        showReservation()
        repository.nextConfirm { noNetwork }
        viewModel.confirmPickup()
        assertNotNull(state.confirmError)
        repository.reservations = listOf(bread, collectedCheese)

        viewModel.onShown()

        assertOnlyShows(collectedCheese)
    }

    @Test
    fun confirmingAReservationThatNoLongerExistsRefreshesAndSaysSo() = runTest {
        // Arrange
        showReservation()
        val answer = CompletableDeferred<Unit>()
        repository.nextConfirm { httpError(404) }
        repository.nextLoad {
            answer.await()
            ApiResult.Success(listOf(bread))
        }

        // Act
        viewModel.confirmPickup()

        // Assert
        assertEquals(2, repository.loads)
        assertNull(state.confirmError)

        // Act
        answer.complete(Unit)

        // Assert
        assertConfirmError(Res.string.error_not_found)
        assertDetailError(Res.string.error_not_found, canRetry = false)
        assertFalse(state.isConfirming)
    }

    @Test
    fun aNetworkErrorWhileConfirmingKeepsTheReservation() = runTest {
        showReservation()
        repository.nextConfirm { noNetwork }

        viewModel.confirmPickup()

        assertConfirmError(Res.string.error_network)
        assertLoaded(cheese)
        assertFalse(state.isConfirming)
    }

    // An old message next to a new attempt would look like the answer to that attempt.
    @Test
    fun confirmingAgainClearsTheOldMessage() = runTest {
        // Arrange
        showReservation()
        repository.nextConfirm { httpError(422) }
        viewModel.confirmPickup()
        assertNotNull(state.confirmError)
        val answer = CompletableDeferred<Unit>()
        repository.nextConfirm {
            answer.await()
            ApiResult.Success(Unit)
        }

        // Act
        viewModel.confirmPickup()

        // Assert
        assertNull(state.confirmError)
        assertTrue(state.isConfirming)

        // Act
        answer.complete(Unit)

        // Assert
        assertOnlyShows(collectedCheese)
    }

    @Test
    fun aDoubleTapSendsOneRequest() = runTest {
        // Arrange
        showReservation()
        val answer = CompletableDeferred<Unit>()
        repository.nextConfirm {
            answer.await()
            ApiResult.Success(Unit)
        }

        // Act
        viewModel.confirmPickup()
        viewModel.confirmPickup()
        answer.complete(Unit)

        // Assert
        assertEquals(listOf(5L), repository.confirmRequests)
        assertOnlyShows(collectedCheese)
    }

    // --- 401 while loading (K-A3) ---

    // The ViewModel asks for the login itself: without a session there is no list to ask the API for.
    @Test
    fun withoutASessionTheReservationLoadsAfterTheLogin() = runTest {
        // Arrange
        sessionStore.clear()
        watch()

        // Act
        viewModel.onShown()

        // Assert
        assertTrue(viewModel.loginRequired.value)
        assertEquals(0, repository.loads)

        // Act
        viewModel.loginHandled()

        // Assert: otherwise the screen would open the login again.
        assertFalse(viewModel.loginRequired.value)

        // Act: the login screen saves the session, and then this screen is shown again.
        sessionStore.save(session)
        viewModel.onShown()

        // Assert
        assertOnlyShows(cheese)
        assertFalse(viewModel.loginRequired.value)
    }

    // An expired token: the plugin clears the session first, and only then does the 401 reach the ViewModel (A-30).
    @Test
    fun anExpiredTokenOpensTheLoginAndTheReservationLoadsAfterIt() = runTest {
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
        assertOnlyShows(cheese)
        assertFalse(viewModel.loginRequired.value)
    }

    // The 401 belonged to an older token: the session is still there, so no login is needed.
    @Test
    fun withASessionA401LoadsOnceMore() = runTest {
        repository.nextLoad { unauthorized }
        watch()

        viewModel.onShown()

        assertEquals(2, repository.loads)
        assertOnlyShows(cheese)
        assertFalse(viewModel.loginRequired.value)
    }

    @Test
    fun aSecond401WithASessionShowsTheError() = runTest {
        repeat(2) { repository.nextLoad { unauthorized } }
        watch()

        viewModel.onShown()

        assertEquals(2, repository.loads)
        assertDetailError(Res.string.error_login_required, canRetry = false)
        assertFalse(viewModel.loginRequired.value)
    }

    // Back without logging in: a rotation then must not open the login again, but a tap on "Opnieuw" must.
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
        assertDetailError(Res.string.error_login_required, canRetry = true)
        assertFalse(viewModel.loginRequired.value)

        // Act: a rotation.
        viewModel.onShown()

        // Assert
        assertDetailError(Res.string.error_login_required, canRetry = true)
        assertFalse(viewModel.loginRequired.value)

        // Act
        viewModel.load()

        // Assert
        assertTrue(viewModel.loginRequired.value)
    }

    // --- 401 while confirming (K-A3) ---

    // The token expires while the screen is open. The confirm waits for the login and then still goes through.
    @Test
    fun anExpiredTokenOpensTheLoginAndTheConfirmGoesOnAfterIt() = runTest {
        // Arrange
        showReservation()
        val answer = CompletableDeferred<Unit>()
        repository.nextConfirm {
            sessionStore.clear()
            answer.await()
            unauthorized
        }

        // Act
        viewModel.confirmPickup()
        answer.complete(Unit)

        // Assert
        assertTrue(viewModel.loginRequired.value)
        assertTrue(state.isConfirming)

        // Act: it still waits, so another tap does nothing.
        viewModel.loginHandled()
        viewModel.confirmPickup()

        // Assert
        assertEquals(listOf(5L), repository.confirmRequests)

        // Act
        sessionStore.save(session)
        viewModel.onShown()

        // Assert
        assertEquals(listOf(5L, 5L), repository.confirmRequests)
        assertOnlyShows(collectedCheese)
        assertFalse(viewModel.loginRequired.value)
    }

    // LoginRetry keeps one action. A refresh with the same expired token must not take the place of the confirm, or the
    // confirm would never be sent and its button would stay off.
    @Test
    fun aLate401OfARefreshDoesNotReplaceTheWaitingConfirm() = runTest {
        // Arrange
        showReservation()
        val refreshAnswer = CompletableDeferred<Unit>()
        repository.nextLoad {
            refreshAnswer.await()
            unauthorized
        }
        repository.nextConfirm {
            sessionStore.clear()
            unauthorized
        }
        viewModel.onShown()
        viewModel.confirmPickup()
        assertTrue(viewModel.loginRequired.value)

        // Act
        refreshAnswer.complete(Unit)
        viewModel.loginHandled()
        sessionStore.save(session)

        // Assert
        assertEquals(listOf(5L, 5L), repository.confirmRequests)
        assertOnlyShows(collectedCheese)
        assertFalse(viewModel.loginRequired.value)
    }

    // Nobody expects a pickup to be confirmed at a later login, so going back drops it (#106).
    @Test
    fun comingBackWithoutALoginDropsTheConfirm() = runTest {
        // Arrange
        showReservation()
        repository.nextConfirm {
            sessionStore.clear()
            unauthorized
        }
        viewModel.confirmPickup()
        assertTrue(viewModel.loginRequired.value)
        viewModel.loginHandled()

        // Act
        viewModel.onShown()

        // Assert
        assertFalse(state.isConfirming)
        assertDetailError(Res.string.error_login_required, canRetry = true)

        // Act: a login later on, and the screen is shown.
        sessionStore.save(session)
        viewModel.onShown()

        // Assert
        assertEquals(listOf(5L), repository.confirmRequests)
        assertOnlyShows(cheese)
    }

    @Test
    fun withASessionA401ConfirmsOnceMore() = runTest {
        showReservation()
        repository.nextConfirm { unauthorized }

        viewModel.confirmPickup()

        assertEquals(listOf(5L, 5L), repository.confirmRequests)
        assertOnlyShows(collectedCheese)
        assertFalse(viewModel.loginRequired.value)
    }

    @Test
    fun aSecond401WhileConfirmingShowsTheError() = runTest {
        showReservation()
        repeat(2) { repository.nextConfirm { unauthorized } }

        viewModel.confirmPickup()

        assertEquals(listOf(5L, 5L), repository.confirmRequests)
        assertConfirmError(Res.string.error_login_required)
        assertLoaded(cheese)
        assertFalse(state.isConfirming)
        assertFalse(viewModel.loginRequired.value)
    }

    // --- Logout and another account ---

    @Test
    fun aLogoutClearsTheReservationAndTheMessageAtOnce() = runTest {
        // Arrange
        showReservation()
        repository.nextConfirm { httpError(422) }
        viewModel.confirmPickup()
        assertNotNull(state.confirmError)

        // Act
        sessionStore.clear()

        // Assert: the login does not open by itself, because the user just chose to log out.
        assertDetailError(Res.string.error_login_required, canRetry = true)
        assertNull(state.confirmError)
        assertFalse(viewModel.loginRequired.value)
    }

    @Test
    fun aLateAnswerAfterALogoutDoesNotShowTheReservation() = runTest {
        // Arrange
        showReservation()
        val answer = CompletableDeferred<Unit>()
        repository.nextLoad {
            answer.await()
            ApiResult.Success(listOf(bread, cheese))
        }
        viewModel.onShown()

        // Act
        sessionStore.clear()
        answer.complete(Unit)

        // Assert
        assertDetailError(Res.string.error_login_required, canRetry = true)
    }

    // Straight from one session to the next. The reservation belongs to the first account, so the second one gets
    // "not found", and never sees the old one meanwhile.
    @Test
    fun anotherAccountNeverSeesTheOldReservation() = runTest {
        // Arrange
        showReservation()
        val answer = CompletableDeferred<Unit>()
        repository.nextLoad {
            answer.await()
            ApiResult.Success(listOf(ownReservation(id = 20)))
        }

        // Act
        sessionStore.save(otherSession)

        // Assert: gone at once, before the answer.
        assertEquals(ReservationDetail.Loading, state.detail)

        // Act
        answer.complete(Unit)

        // Assert
        assertDetailError(Res.string.error_not_found, canRetry = false)
    }

    @Test
    fun aConfirmThatSucceedsAfterALogoutShowsNothing() = logOutDuringConfirm(ApiResult.Success(Unit))

    @Test
    fun aConfirmThatFailsAfterALogoutShowsNoMessage() = logOutDuringConfirm(httpError(409))

    // The answer arrives when nobody is logged in: a message would be for the next user, and a refresh would open the
    // login of someone who just logged out.
    private fun logOutDuringConfirm(result: ApiResult<Unit>) = runTest {
        // Arrange
        showReservation()
        val answer = CompletableDeferred<Unit>()
        repository.nextConfirm {
            answer.await()
            result
        }
        viewModel.confirmPickup()

        // Act
        sessionStore.clear()
        answer.complete(Unit)

        // Assert
        assertDetailError(Res.string.error_login_required, canRetry = true)
        assertNull(state.confirmError)
        assertFalse(state.isConfirming)
        assertFalse(viewModel.loginRequired.value)
        assertEquals(1, repository.loads)
    }
}
