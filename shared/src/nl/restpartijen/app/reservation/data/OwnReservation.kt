package nl.restpartijen.app.reservation.data

import nl.restpartijen.core.reservation.model.ReservationStatus

/**
 * A reservation as My reservations shows it (US-06, FTD §5.5). The price is in whole cents and was fixed at the moment
 * of reserving. [product] is null when the product was removed from the platform: the reservation then still exists. It
 * is also null when [productLoadFailed]: the product may still be there, but the app could not get it. [collectedAt] is
 * the moment of the pick-up in ISO 8601, null for every status but collected (US-11).
 */
data class OwnReservation(
    val id: Long,
    val status: ReservationStatus,
    val reservedPriceCents: Long,
    val product: ReservedProduct?,
    val productLoadFailed: Boolean = false,
    val collectedAt: String? = null,
)

/** What the screens show of the reserved product. The pickup window is in ISO 8601, as formatPickupWindow expects it. */
data class ReservedProduct(val name: String, val pickupFrom: String, val pickupUntil: String)
