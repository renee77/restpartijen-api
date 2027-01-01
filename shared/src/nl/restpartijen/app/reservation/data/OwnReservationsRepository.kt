package nl.restpartijen.app.reservation.data

import nl.restpartijen.app.core.network.ApiResult

/**
 * The reservations of the logged-in collector (US-06). Apart from ReservationRepository in core, which is the agreement
 * with Product detail (K-A2): only this feature needs these functions.
 */
interface OwnReservationsRepository {
    /**
     * The own reservations in the order of the API, which sends the newest first. Leaves out the cancelled ones, which
     * the API does send. A product that cannot be loaded only affects its own reservation, see [OwnReservation].
     */
    suspend fun getOwn(): ApiResult<List<OwnReservation>>

    /** Cancels an own reservation. The API answers 409 when it was already collected, cancelled or lapsed. */
    suspend fun cancel(reservationId: Long): ApiResult<Unit>
}
