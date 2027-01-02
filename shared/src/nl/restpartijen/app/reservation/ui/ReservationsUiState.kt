package nl.restpartijen.app.reservation.ui

import nl.restpartijen.app.core.error.ErrorMessage
import nl.restpartijen.app.reservation.data.OwnReservation

/**
 * What My reservations shows (US-06, FTD §5.5).
 *
 * @property list the reservations, or why there are none to show
 * @property cancellingId the reservation that is being cancelled, also while that waits for a login; null for none
 * @property cancelError why the last cancel failed. Apart from [list], because the list stays and is loaded again
 * @property refreshFailed whether the last refresh failed while the list stayed, so it may be out of date. The screen
 * reports it once and then calls refreshFailureShown() on the ViewModel
 */
data class ReservationsUiState(
    val list: ReservationList = ReservationList.Loading,
    val cancellingId: Long? = null,
    val cancelError: ErrorMessage? = null,
    val refreshFailed: Boolean = false,
)

/** The list of My reservations: always exactly one of these. */
sealed interface ReservationList {
    data object Loading : ReservationList

    /** The own reservations, the newest first; empty is no error. */
    data class Loaded(val reservations: List<OwnReservation>) : ReservationList

    /** [canRetry] is true when trying again can help: a network error, a 5xx, and to open the login again. */
    data class Error(val message: ErrorMessage, val canRetry: Boolean) : ReservationList
}
