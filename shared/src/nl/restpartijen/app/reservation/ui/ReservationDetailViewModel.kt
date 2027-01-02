package nl.restpartijen.app.reservation.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import nl.restpartijen.app.core.error.ErrorMessage
import nl.restpartijen.app.core.error.canRetry
import nl.restpartijen.app.core.error.toErrorMessage
import nl.restpartijen.app.core.model.Session
import nl.restpartijen.app.core.network.ApiResult
import nl.restpartijen.app.core.route.LoginRetry
import nl.restpartijen.app.core.session.SessionStore
import nl.restpartijen.app.reservation.data.CONFLICT
import nl.restpartijen.app.reservation.data.NOT_FOUND
import nl.restpartijen.app.reservation.data.OwnReservation
import nl.restpartijen.app.reservation.data.OwnReservationsRepository
import nl.restpartijen.app.reservation.data.RULE_BROKEN
import nl.restpartijen.app.reservation.data.UNAUTHORIZED
import nl.restpartijen.app.reservation.data.status
import nl.restpartijen.core.reservation.model.ReservationStatus
import shared.generated.resources.Res
import shared.generated.resources.error_login_required
import shared.generated.resources.error_not_found
import shared.generated.resources.reservation_confirm_conflict
import shared.generated.resources.reservation_confirm_outside_window

/**
 * Shows one own reservation and confirms its pick-up (US-11, FTD §5.5). The reservation comes from the same source as
 * the list of My reservations, because the API has no request for a single one. So what the list knows shows at once,
 * and the list follows a confirmed pick-up. Loading and confirming both need a login, so a 401 goes through
 * [LoginRetry] (K-A3).
 */
class ReservationDetailViewModel(
    private val repository: OwnReservationsRepository,
    private val sessionStore: SessionStore,
    private val reservationId: Long,
) : ViewModel() {
    private val loginRetry = LoginRetry(sessionStore, viewModelScope)

    /** True while the screen has to open the login (step 2 of K-A3); the screen then calls [loginHandled]. */
    val loginRequired: StateFlow<Boolean> = loginRetry.loginRequired

    // Everything on the screen that is not the reservation: how the last load and the last confirm went.
    private val progress = MutableStateFlow(Progress())

    /** Starts following the session when the screen first collects this, and goes on under the login screen (Lazily). */
    val uiState: StateFlow<ReservationDetailUiState> =
        combine(repository.currentReservations(sessionStore), progress) { reservations, progress ->
            progress.toUiState(reservations)
        }
            .onStart { viewModelScope.launch { followSession() } }
            .stateIn(viewModelScope, SharingStarted.Lazily, ReservationDetailUiState())

    // Counts the loads, as in ReservationsViewModel: only the newest one may report a failure.
    private var newestLoad = 0

    /**
     * Called by the screen each time it is shown. Refreshes the reservation. Not when the user left the login without
     * logging in, or has logged out: only "Opnieuw" then opens the login, or a rotation would open it again.
     */
    fun onShown() {
        viewModelScope.launch {
            if (loginRetry.onShown()) {
                progress.update { it.copy(loadError = LoginNeeded, isConfirming = false) }
            } else if (progress.value.loadError != LoginNeeded || sessionStore.session.first() != null) {
                loadNow()
            }
        }
    }

    /**
     * Loads the reservation; also for "Opnieuw". One that is on the screen stays when this fails, without a message:
     * the server checks its status again when the user confirms.
     */
    fun load() {
        viewModelScope.launch { loadNow() }
    }

    /**
     * Confirms the pick-up, after the user has said yes to the question. Does nothing while it already runs or waits
     * for a login, so a second tap sends no second request.
     */
    fun confirmPickup() {
        if (progress.value.isConfirming) return

        // Here and not only in confirmNow, so the next tap already sees it.
        progress.update { it.copy(isConfirming = true, confirmError = null) }
        viewModelScope.launch { confirmNow() }
    }

    /** Called by the screen once it has opened the login, so [loginRequired] is false again (§8.5). */
    fun loginHandled() = loginRetry.loginHandled()

    // A suspend function, so LoginRetry can run it as its action and see a second 401 inside it. So is confirmNow.
    private suspend fun loadNow() {
        newestLoad++
        val thisLoad = newestLoad
        progress.update { it.copy(loadError = null) }

        // Without a session there is nothing to ask the API for, so that counts as a 401.
        val result = sessionStore.session.first()?.let { repository.refreshOwnReservations(it) }

        // Before the check on the newest load: an expired token ends the session, which makes this load an old one, but
        // the login still has to open. A confirm in progress keeps its place in LoginRetry.
        if ((result == null || result.status == UNAUTHORIZED) && !progress.value.isConfirming) {
            if (loginRetry.require { loadNow() }) return
        }
        if (thisLoad != newestLoad) return

        val error = when (result) {
            null -> LoginNeeded
            is ApiResult.Success -> null
            is ApiResult.Failure -> ReservationDetail.Error(result.error.toErrorMessage(), result.error.canRetry())
        }
        progress.update { it.copy(loadError = error) }
    }

    private suspend fun confirmNow() {
        val result = repository.confirmPickup(reservationId)
        if (result.status == UNAUTHORIZED && loginRetry.require { confirmNow() }) return

        // After a 409 or 404 the reservation on the screen is out of date (§11.2). Before the message and not after it:
        // the refresh can show that it was collected after all, when the answer to an earlier confirm got lost.
        val outdated = result.status == CONFLICT || result.status == NOT_FOUND
        if (outdated && isLoggedIn()) loadNow()

        // Logged out while the request ran: a message would be for the next user.
        if (!isLoggedIn()) {
            progress.update { it.copy(isConfirming = false) }
            return
        }
        progress.update {
            it.copy(isConfirming = false, confirmError = (result as? ApiResult.Failure)?.toConfirmMessage())
        }

        // The repository has already changed the reservation. This load is for when a login came in between: the new
        // session has no list yet.
        if (result is ApiResult.Success) loadNow()
    }

    private suspend fun isLoggedIn(): Boolean = sessionStore.session.first() != null

    private suspend fun followSession() {
        var previous: Session? = null
        sessionStore.session.distinctUntilChanged().collect { session ->
            val hadSession = previous != null
            previous = session
            // A login after no session needs nothing here: LoginRetry or onShown loads the reservation.
            if (!hadSession) return@collect

            // From here on, a load of the old session no longer counts.
            newestLoad++
            progress.update { it.copy(loadError = if (session == null) LoginNeeded else null, confirmError = null) }
            if (session != null) load()
        }
    }

    // 422 and 409 have their own text: the general ones do not say what is wrong with the pick-up (FTD §5.5).
    private fun ApiResult.Failure.toConfirmMessage(): ErrorMessage = when (status) {
        RULE_BROKEN -> ErrorMessage(Res.string.reservation_confirm_outside_window)
        CONFLICT -> ErrorMessage(Res.string.reservation_confirm_conflict)
        else -> error.toErrorMessage()
    }

    private fun Progress.toUiState(reservations: List<OwnReservation>?): ReservationDetailUiState {
        val reservation = reservations?.find { it.id == reservationId }
        val detail = when {
            reservation != null -> ReservationDetail.Loaded(reservation)

            // There is a list, but not with this reservation: cancelled on another device, or of another account.
            reservations != null -> NotFound

            loadError != null -> loadError

            else -> ReservationDetail.Loading
        }
        return ReservationDetailUiState(
            detail = detail,
            isConfirming = isConfirming,
            confirmError = confirmError.takeIf { reservation?.status != ReservationStatus.COLLECTED },
        )
    }

    private data class Progress(
        val loadError: ReservationDetail.Error? = null,
        val isConfirming: Boolean = false,
        val confirmError: ErrorMessage? = null,
    )
}

// The screen without a session. "Opnieuw" opens the login.
private val LoginNeeded = ReservationDetail.Error(ErrorMessage(Res.string.error_login_required), canRetry = true)

private val NotFound = ReservationDetail.Error(ErrorMessage(Res.string.error_not_found), canRetry = false)
