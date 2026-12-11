package nl.restpartijen.core.reservation.dto

import kotlinx.serialization.Serializable
import nl.restpartijen.core.reservation.model.ReservationStatus

/**
 * Answer to a reservation. No collector e-mail or other personal data (§15).
 *
 * @property id the reservation id
 * @property productId the reserved product
 * @property status the reservation status
 * @property reservedPrice the price fixed at the moment of reserving, in euros
 * @property reservedAt when the product was reserved, as an ISO-8601 instant
 * @property expiresAt when the reservation lapses if it is not collected, as an ISO-8601 instant
 * @property collectedAt when the product was collected; only set once collected (US-11), null for every other status
 */
@Serializable
data class ReservationResponse(
    val id: Long,
    val productId: Long,
    val status: ReservationStatus,
    val reservedPrice: Double,
    val reservedAt: String,
    val expiresAt: String,
    val collectedAt: String? = null,
)
