package nl.restpartijen.app.core.reservation

import nl.restpartijen.app.core.model.Reservation
import nl.restpartijen.app.core.network.ApiResult

/** Answers every reservation with the [result] it was created with, for example a Failure with status 409. */
class FakeReservationRepository(private val result: ApiResult<Reservation>) : ReservationRepository {
    override suspend fun reserve(productId: Long): ApiResult<Reservation> = result
}
