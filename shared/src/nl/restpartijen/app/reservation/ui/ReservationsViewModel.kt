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
import nl.restpartijen.app.reservation.data.UNAUTHORIZED
import nl.restpartijen.app.reservation.data.status
import shared.generated.resources.Res
import shared.generated.resources.error_login_required
import shared.generated.resources.reservations_cancel_conflict

/**
 * Shows the reservations of the logged-in collector and cancels one (US-06, FTD §5.5). The list itself comes from the
 * source in the repository, so a pick-up confirmed on Reservation detail shows here without a new load (FTD §8.2).
 * Nothing is loaded until the screen calls [onShown] (#230). Loading and cancelling both need a login, so a 401 goes
 * through [LoginRetry] (K-A3).
 *
 * The ViewModel of a tab lives as long as the app, longer than a session. So it follows the session, and lets the list
 * go as soon as that session ends: the next user must not see it.
 */
class ReservationsViewModel(
    private val repository: OwnReservationsRepository,
    private val sessionStore: SessionStore,
) : ViewModel() {
    private val loginRetry = LoginRetry(sessionStore, viewModelScope)

    /** True while the screen has to open the login (step 2 of K-A3); the screen then calls [loginHandled]. */
    val loginRequired: StateFlow<Boolean> = loginRetry.loginRequired

    // Everything on the screen that is not the list: how the last load and the last cancel went.
    private val progress = MutableStateFlow(Progress())

    /** Starts following the session when the screen first collects this, and goes on while the tab is hidden (Lazily). */
    val uiState: StateFlow<ReservationsUiState> =
        combine(repository.currentReservations(sessionStore), progress) { reservations, progress ->
            ReservationsUiState(
                list = progress.listOf(reservations),
                cancellingId = progress.cancellingId,
                cancelError = progress.cancelError,
                refreshFailed = progress.refreshFailed,
            )
        }
            .onStart { viewModelScope.launch { followSession() } }
            .stateIn(viewModelScope, SharingStarted.Lazily, ReservationsUiState())

    // Counts the loads. Only the newest one may report a failure: an older one can belong to a session that has ended.
    // Which answer may change the list is up to the repository.
    private var newestLoad = 0

    /**
     * Called by the screen each time it is shown. Loads again, so a product that was just reserved is in the list. Not
     * when the user left the login without logging in, or has logged out: the screen then says so, and only "Opnieuw"
     * opens the login. Otherwise a rotation would open it again.
     */
    fun onShown() {
        viewModelScope.launch {
            if (loginRetry.onShown()) {
                progress.update { it.copy(loadError = LoginNeeded, cancellingId = null) }
            } else if (progress.value.loadError != LoginNeeded || sessionStore.session.first() != null) {
                loadNow()
            }
        }
    }

    /**
     * Loads the reservations; also for "Opnieuw". A list that is on the screen stays until the new one is there, and
     * also when this fails: a rotation without network must not lose it (FTD §5.8). The state then says that the refresh
     * failed, because the list may be out of date.
     */
    fun load() {
        viewModelScope.launch { loadNow() }
    }

    /**
     * Cancels the reservation, after the user has confirmed it. Does nothing while another cancel runs or waits for a
     * login, so a second tap sends no second request.
     */
    fun cancel(reservationId: Long) {
        if (progress.value.cancellingId != null) return

        // Here and not only in cancelNow, so the next tap already sees it.
        progress.update { it.copy(cancellingId = reservationId, cancelError = null) }
        viewModelScope.launch { cancelNow(reservationId) }
    }

    /** The user has read why the cancel failed. */
    fun dismissCancelError() = progress.update { it.copy(cancelError = null) }

    /** Called by the screen once the user has been told that the refresh failed. */
    fun refreshFailureShown() = progress.update { it.copy(refreshFailed = false) }

    /** Called by the screen once it has opened the login, so [loginRequired] is false again (§8.5). */
    fun loginHandled() = loginRetry.loginHandled()

    // A suspend function, so LoginRetry can run it as its action and see a second 401 inside it. So is cancelNow.
    // reportFailure is false when the list is right without this load, so that its failure is nothing to tell the user.
    private suspend fun loadNow(reportFailure: Boolean = true) {
        newestLoad++
        val thisLoad = newestLoad
        progress.update { it.copy(loadError = null, refreshFailed = false) }

        // Without a session there is nothing to ask the API for, so that counts as a 401.
        val result = sessionStore.session.first()?.let { repository.refreshOwnReservations(it) }

        // Before the check on the newest load: an expired token ends the session, which makes this load an old one, but
        // the login still has to open. A cancel in progress keeps its place in LoginRetry, and loads the list itself.
        if ((result == null || result.status == UNAUTHORIZED) && progress.value.cancellingId == null) {
            if (loginRetry.require { loadNow(reportFailure) }) return
        }
        if (thisLoad != newestLoad) return

        when (result) {
            null -> progress.update { it.copy(loadError = LoginNeeded) }

            // The new list comes through the stream.
            is ApiResult.Success -> Unit

            is ApiResult.Failure -> {
                val listShown = uiState.value.list is ReservationList.Loaded
                progress.update {
                    if (listShown) {
                        it.copy(refreshFailed = reportFailure)
                    } else {
                        it.copy(
                            loadError = ReservationList.Error(result.error.toErrorMessage(), result.error.canRetry()),
                        )
                    }
                }
            }
        }
    }

    private suspend fun cancelNow(reservationId: Long) {
        val result = repository.cancel(reservationId)
        if (result.status == UNAUTHORIZED && loginRetry.require { cancelNow(reservationId) }) return

        // Logged out while the request ran: there is no list any more, and a message would be for the next user.
        if (sessionStore.session.first() == null) {
            progress.update { it.copy(cancellingId = null) }
            return
        }

        // After a success the repository has already taken the reservation out of the list.
        progress.update {
            it.copy(cancellingId = null, cancelError = (result as? ApiResult.Failure)?.toCancelMessage())
        }

        // After a 409 or 404 the list is out of date (§11.2). After a success it is right, and a message about a failed
        // refresh would look as if the cancel had failed. That load is still needed when a login came in between: the
        // new session has no list yet.
        val listChanged = result is ApiResult.Success || result.status == CONFLICT || result.status == NOT_FOUND
        if (listChanged) loadNow(reportFailure = result !is ApiResult.Success)
    }

    private suspend fun followSession() {
        var previous: Session? = null
        sessionStore.session.distinctUntilChanged().collect { session ->
            val hadSession = previous != null
            previous = session
            // A login after no session needs nothing here: LoginRetry or onShown loads the list.
            if (!hadSession) return@collect

            // From here on, a load of the old session no longer counts.
            newestLoad++
            progress.update {
                it.copy(
                    loadError = if (session == null) LoginNeeded else null,
                    cancelError = null,
                    refreshFailed = false,
                )
            }
            if (session != null) load()
        }
    }

    // 409 has its own text: the general one does not say that the reservation was already handled (FTD §5.5).
    private fun ApiResult.Failure.toCancelMessage(): ErrorMessage = if (status == CONFLICT) {
        ErrorMessage(Res.string.reservations_cancel_conflict)
    } else {
        error.toErrorMessage()
    }

    private data class Progress(
        val loadError: ReservationList.Error? = null,
        val cancellingId: Long? = null,
        val cancelError: ErrorMessage? = null,
        val refreshFailed: Boolean = false,
    ) {
        // A list that is there goes before an error: it stays on the screen when a refresh fails.
        fun listOf(reservations: List<OwnReservation>?): ReservationList = when {
            reservations != null -> ReservationList.Loaded(reservations)
            loadError != null -> loadError
            else -> ReservationList.Loading
        }
    }
}

// The list without a session. "Opnieuw" opens the login.
private val LoginNeeded = ReservationList.Error(ErrorMessage(Res.string.error_login_required), canRetry = true)
