package nl.restpartijen.app.reservation.ui

import nl.restpartijen.app.core.error.ErrorMessage
import nl.restpartijen.app.reservation.data.OwnReservation

/**
 * What Reservation detail shows (US-11, FTD §5.5).
 *
 * @property detail the reservation, or why there is none to show
 * @property isConfirming whether the pick-up is being confirmed, also while that waits for a login
 * @property confirmError why the last confirm failed. Apart from [detail], because the reservation stays on the screen.
 * Always null for a collected reservation: the supplier must not see an error next to the confirmation
 */
data class ReservationDetailUiState(
    val detail: ReservationDetail = ReservationDetail.Loading,
    val isConfirming: Boolean = false,
    val confirmError: ErrorMessage? = null,
)

/** The reservation of Reservation detail: always exactly one of these. */
sealed interface ReservationDetail {
    data object Loading : ReservationDetail

    /** A collected reservation is drawn as the confirmation for the supplier. */
    data class Loaded(val reservation: OwnReservation) : ReservationDetail

    /** [canRetry] is true when trying again can help: a network error, a 5xx, and to open the login again. */
    data class Error(val message: ErrorMessage, val canRetry: Boolean) : ReservationDetail
}
