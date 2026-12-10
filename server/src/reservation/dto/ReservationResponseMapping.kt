package com.restpartijen.api.reservation.dto

import com.restpartijen.api.reservation.model.Reservation
import kotlinx.serialization.Serializable
import nl.restpartijen.core.reservation.dto.ReservationResponse
import nl.restpartijen.core.reservation.model.ReservationStatus

/** Maps a reservation to its JSON answer: the price in euros and the moments as ISO-8601 text. */
fun Reservation.toResponse() = ReservationResponse(
    id = id,
    productId = productId,
    status = status,
    reservedPrice = reservedPrice.toEuros(),
    reservedAt = reservedAt.toString(),
    expiresAt = expiresAt.toString(),
    collectedAt = collectedAt?.toString(),
)
