package nl.restpartijen.app.core.route

import kotlinx.serialization.Serializable

/**
 * Opens Reservation detail (US-11, FTD §5.5): a tap in My reservations puts it on the back stack. Only the
 * [reservationId], because the reservation itself changes: the screen reads the current one.
 */
@Serializable // Lets Navigation 3 save the back stack, so it survives rotation.
data class ReservationDetailRoute(val reservationId: Long) : AppRoute
