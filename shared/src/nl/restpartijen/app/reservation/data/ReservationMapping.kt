package nl.restpartijen.app.reservation.data

import nl.restpartijen.app.core.model.Reservation
import nl.restpartijen.core.eurosToCents
import nl.restpartijen.core.reservation.dto.ReservationResponse

/**
 * Turns the answer of POST /reservations into the model of the app (US-05). ReservationResponse comes from core, the
 * class the server sends it with (#154); the price goes from euros to whole cents through eurosToCents, the one
 * conversion that the server uses too (FTD v3 B-25).
 */
fun ReservationResponse.toReservation(): Reservation = Reservation(
    id = id,
    productId = productId,
    reservedPriceInCents = eurosToCents(reservedPrice),
    expiresAt = expiresAt,
)
