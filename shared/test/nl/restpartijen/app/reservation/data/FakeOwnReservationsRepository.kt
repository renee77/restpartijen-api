package nl.restpartijen.app.reservation.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.flow.update
import nl.restpartijen.app.core.model.Session
import nl.restpartijen.app.core.network.ApiError
import nl.restpartijen.app.core.network.ApiResult
import nl.restpartijen.app.core.session.SessionStore
import nl.restpartijen.core.reservation.model.ReservationStatus

/** When the fake server says that a reservation was collected. */
const val COLLECTED_AT = "2026-12-30T16:30:00Z"

/**
 * Fake reservations for the tests of My reservations (US-06, #170) and Reservation detail (US-11, #171).
 *
 * [reservations] is what the server has, and the stream gives what the app has: like the real repository, this one
 * keeps one source, which changes after a successful refresh, [cancel] or [confirmPickup]. Without a session in
 * [sessionStore] every call gives a 401. Keeping the product of a reservation that failed to load is not in here:
 * ReservationRepositoryTest tests that on the real repository.
 *
 * A test gives one call another answer with [nextLoad], [nextCancel] or [nextConfirm]. The answer is a block, so it can
 * also wait for a CompletableDeferred, to look at the state while the call runs, or clear the session first, as the
 * plugin does when the token has expired (A-30).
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

    /** The reservation of every call to [confirmPickup], in the same way. */
    val confirmRequests = mutableListOf<Long>()

    private val loadAnswers = ArrayDeque<suspend () -> ApiResult<List<OwnReservation>>>()
    private val cancelAnswers = ArrayDeque<suspend () -> ApiResult<Unit>>()
    private val confirmAnswers = ArrayDeque<suspend () -> ApiResult<Unit>>()

    // What the app has, and for which session. Null until the first refresh has succeeded.
    private class Source(val session: Session, val reservations: List<OwnReservation>)

    private val source = MutableStateFlow<Source?>(null)

    // Numbers the refreshes and the changes in the order in which they happen. A refresh with a lower number than
    // lastApplied started too early, so its answer is too old to use.
    private var lastNumber = 0
    private var lastApplied = 0

    /** The answer for one refresh; a second call to this function is for the refresh after that. */
    fun nextLoad(answer: suspend () -> ApiResult<List<OwnReservation>>) {
        loadAnswers += answer
    }

    /** The answer for one call to [cancel], in the same way. */
    fun nextCancel(answer: suspend () -> ApiResult<Unit>) {
        cancelAnswers += answer
    }

    /** The answer for one call to [confirmPickup], in the same way. */
    fun nextConfirm(answer: suspend () -> ApiResult<Unit>) {
        confirmAnswers += answer
    }

    override fun getOwnReservationsStream(session: Session): Flow<List<OwnReservation>> =
        source.mapNotNull { if (it?.session == session) it.reservations else null }.distinctUntilChanged()

    override suspend fun refreshOwnReservations(session: Session): ApiResult<Unit> {
        loads++
        val number = ++lastNumber
        val nextAnswer = loadAnswers.removeFirstOrNull()
        val answer = when {
            nextAnswer != null -> nextAnswer()
            isLoggedIn() -> ApiResult.Success(reservations)
            else -> unauthorized
        }
        return when (answer) {
            is ApiResult.Success -> {
                if (number > lastApplied) {
                    lastApplied = number
                    source.value = Source(session, answer.data)
                }
                ApiResult.Success(Unit)
            }

            is ApiResult.Failure -> answer
        }
    }

    override suspend fun cancel(reservationId: Long): ApiResult<Unit> {
        cancelRequests += reservationId
        val result = answerOrDefault(cancelAnswers)
        if (result is ApiResult.Success) change { list -> list.filterNot { it.id == reservationId } }
        return result
    }

    override suspend fun confirmPickup(reservationId: Long): ApiResult<Unit> {
        confirmRequests += reservationId
        val result = answerOrDefault(confirmAnswers)
        if (result is ApiResult.Success) change { list -> list.collect(reservationId) }
        return result
    }

    private suspend fun answerOrDefault(answers: ArrayDeque<suspend () -> ApiResult<Unit>>): ApiResult<Unit> {
        answers.removeFirstOrNull()?.let { return it() }
        return if (isLoggedIn()) ApiResult.Success(Unit) else unauthorized
    }

    // A change on the server, and in what the app has. Every refresh that runs now has started too early.
    private fun change(block: (List<OwnReservation>) -> List<OwnReservation>) {
        reservations = block(reservations)
        lastApplied = ++lastNumber
        source.update { old -> old?.let { Source(it.session, block(it.reservations)) } }
    }

    private suspend fun isLoggedIn(): Boolean = sessionStore.session.first() != null
}

private fun List<OwnReservation>.collect(reservationId: Long): List<OwnReservation> = map {
    if (it.id == reservationId) it.copy(status = ReservationStatus.COLLECTED, collectedAt = COLLECTED_AT) else it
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
    collectedAt: String? = null,
) = OwnReservation(
    id = id,
    status = status,
    reservedPriceCents = reservedPriceCents,
    product = product,
    productLoadFailed = productLoadFailed,
    collectedAt = collectedAt,
)

/** The product of a reservation. */
fun reservedProduct(
    name: String = "Goudse kaas",
    pickupFrom: String = "2026-12-30T16:00:00Z",
    pickupUntil: String = "2026-12-30T17:00:00Z",
) = ReservedProduct(name = name, pickupFrom = pickupFrom, pickupUntil = pickupUntil)
