package nl.restpartijen.app.reservation.data

import kotlinx.coroutines.flow.Flow
import nl.restpartijen.app.core.model.Session
import nl.restpartijen.app.core.network.ApiResult

/**
 * The reservations of the logged-in collector (US-06, US-11). Apart from ReservationRepository in core, which is the
 * agreement with Product detail (K-A2): only this feature needs these functions. Works like ProductRepository of My
 * offer (FTD §8.2): a stream with the data, and suspend functions that only tell whether they worked.
 */
interface OwnReservationsRepository {
    /**
     * The own reservations as they change, in the order of the API, which sends the newest first. Leaves out the
     * cancelled ones, which the API does send. Gives nothing until [refreshOwnReservations] has worked once for
     * [session], and nothing of a list that was loaded for another session. Never asks the API itself.
     *
     * The key is the whole [session], because the app has no id of a collector. A new login gives a new token, and so
     * an empty start.
     */
    fun getOwnReservationsStream(session: Session): Flow<List<OwnReservation>>

    /**
     * Fetches the reservations of [session] again; [getOwnReservationsStream] then gives the new list. A failure leaves
     * the last list as it was. A product that cannot be loaded only affects its own reservation, which then keeps the
     * product the list already knew, see [OwnReservation].
     */
    suspend fun refreshOwnReservations(session: Session): ApiResult<Unit>

    /**
     * Cancels an own reservation, which then leaves the stream. The API answers 409 when it was already collected,
     * cancelled or lapsed. Once started it always finishes, also when the caller is cancelled.
     */
    suspend fun cancel(reservationId: Long): ApiResult<Unit>

    /**
     * Confirms that an own reservation was picked up (US-11); in the stream it is then collected. The API answers 422
     * outside the pickup window, and 409 when the reservation was already collected, cancelled or lapsed. Once started
     * it always finishes, also when the caller is cancelled.
     */
    suspend fun confirmPickup(reservationId: Long): ApiResult<Unit>
}
