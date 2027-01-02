package nl.restpartijen.app.reservation.data

import nl.restpartijen.app.core.model.Session

/**
 * What [KtorReservationRepository] remembers of the own reservations, and the rules for changing it. Immutable, so a
 * MutableStateFlow can replace it in one step while requests run side by side.
 *
 * A load takes a while, and its answer may be older than what is here by then: it can still hold a reservation that was
 * cancelled meanwhile. So every start of a load and every change gets the next [step], and the answer to a load only
 * counts when nothing newer came before it.
 *
 * @property session whose [reservations] these are; null before the first load
 * @property step the number of the last load that started or change that was made
 * @property lastLoad the step at which the load that gave [reservations] started
 * @property lastChange the step of the last cancel or confirm in [reservations]
 */
internal data class OwnReservationsSource(
    private val session: Session? = null,
    private val reservations: List<OwnReservation> = emptyList(),
    val step: Long = 0,
    private val lastLoad: Long = 0,
    private val lastChange: Long = 0,
) {
    /** The reservations of [session], or null when they have not been loaded. */
    fun reservationsOf(session: Session): List<OwnReservation>? = reservations.takeIf { this.session == session }

    /** A load starts now; its answer goes to [withLoaded] with the new [step]. */
    fun startLoad(): OwnReservationsSource = copy(step = step + 1)

    /** The answer to the load of [session] that started at step [load], unless something newer is here already. */
    fun withLoaded(session: Session, loaded: List<OwnReservation>, load: Long): OwnReservationsSource {
        val known = reservationsOf(session)
        // A change in the list of another session says nothing about this one.
        val outdated = load < lastLoad || (known != null && load < lastChange)
        if (outdated) return this
        return copy(session = session, reservations = loaded.keepProductsOf(known.orEmpty()), lastLoad = load)
    }

    /** The server has carried out a [change] of the reservations. */
    fun withChange(change: (List<OwnReservation>) -> List<OwnReservation>): OwnReservationsSource =
        copy(reservations = change(reservations), step = step + 1, lastChange = step + 1)

    // A product that could not be loaded this time keeps what the list already knew about it.
    private fun List<OwnReservation>.keepProductsOf(known: List<OwnReservation>): List<OwnReservation> {
        val knownById = known.filterNot { it.productLoadFailed }.associateBy { it.id }
        return map { new ->
            val old = knownById[new.id]
            if (new.productLoadFailed && old != null) {
                new.copy(product = old.product, productLoadFailed = false)
            } else {
                new
            }
        }
    }
}
