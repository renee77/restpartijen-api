package nl.restpartijen.app.reservation.data

import kotlinx.coroutines.flow.first
import nl.restpartijen.app.core.network.ApiError
import nl.restpartijen.app.core.network.ApiResult
import nl.restpartijen.app.core.session.SessionStore
import nl.restpartijen.core.reservation.model.ReservationStatus

/**
 * Fake reservations for the tests of My reservations (US-06, #170). It answers like the server: [getOwn] gives
 * [reservations], [cancel] removes one from it, and without a session in [sessionStore] both give a 401.
 *
 * A test gives one call another answer with [nextLoad] or [nextCancel]. The answer is a block, so it can also wait for
 * a CompletableDeferred, to look at the state while the call runs, or clear the session first, as the plugin does when
 * the token has expired (A-30).
 */
class FakeOwnReservationsRepository(
    private val sessionStore: SessionStore,
    var reservations: List<OwnReservation> = emptyList(),
) : OwnReservationsRepository {
    /** How often the list was asked for. */
    var loads = 0
        private set

    /** The reservation of every call to [cancel], in order, also when it failed. */
    val cancelRequests = mutableListOf<Long>()

    private val loadAnswers = ArrayDeque<suspend () -> ApiResult<List<OwnReservation>>>()
    private val cancelAnswers = ArrayDeque<suspend () -> ApiResult<Unit>>()

    /** The answer for one call to [getOwn]; a second call to this function is for the call after that. */
    fun nextLoad(answer: suspend () -> ApiResult<List<OwnReservation>>) {
        loadAnswers += answer
    }

    /** The answer for one call to [cancel], in the same way. */
    fun nextCancel(answer: suspend () -> ApiResult<Unit>) {
        cancelAnswers += answer
    }

    override suspend fun getOwn(): ApiResult<List<OwnReservation>> {
        loads++
        loadAnswers.removeFirstOrNull()?.let { return it() }
        return if (isLoggedIn()) ApiResult.Success(reservations) else unauthorized
    }

    override suspend fun cancel(reservationId: Long): ApiResult<Unit> {
        cancelRequests += reservationId
        cancelAnswers.removeFirstOrNull()?.let { return it() }
        if (!isLoggedIn()) return unauthorized
        reservations = reservations.filterNot { it.id == reservationId }
        return ApiResult.Success(Unit)
    }

    private suspend fun isLoggedIn(): Boolean = sessionStore.session.first() != null
}

/** The answer of the API without a valid token. */
val unauthorized = ApiResult.Failure(ApiError.Http(401, "Token expired"))

/** A reservation in the list; a test only fills in what it is about. */
fun ownReservation(
    id: Long = 1,
    status: ReservationStatus = ReservationStatus.ACTIVE,
    reservedPriceCents: Long = 249,
    product: ReservedProduct? = reservedProduct(),
    productLoadFailed: Boolean = false,
) = OwnReservation(
    id = id,
    status = status,
    reservedPriceCents = reservedPriceCents,
    product = product,
    productLoadFailed = productLoadFailed,
)

/** The product of a reservation. */
fun reservedProduct(
    name: String = "Goudse kaas",
    pickupFrom: String = "2026-12-30T16:00:00Z",
    pickupUntil: String = "2026-12-30T17:00:00Z",
) = ReservedProduct(name = name, pickupFrom = pickupFrom, pickupUntil = pickupUntil)
