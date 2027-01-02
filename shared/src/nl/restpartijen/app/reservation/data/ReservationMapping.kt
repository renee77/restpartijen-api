package nl.restpartijen.app.reservation.data

import nl.restpartijen.app.core.model.Reservation
import nl.restpartijen.app.core.network.ApiResult
import nl.restpartijen.core.eurosToCents
import nl.restpartijen.core.product.dto.ProductResponse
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

/**
 * Turns one item of GET /reservations into the model of My reservations (US-06). [product] is the answer to the request
 * for its product. A 404 is a removed product (FTD v3 B-32), not an error. Any other failure only concerns this
 * reservation, so that one failed request does not cost the user the whole list.
 */
fun ReservationResponse.toOwnReservation(product: ApiResult<ReservedProduct>): OwnReservation = OwnReservation(
    id = id,
    status = status,
    reservedPriceCents = eurosToCents(reservedPrice),
    product = (product as? ApiResult.Success)?.data,
    productLoadFailed = product is ApiResult.Failure && product.status != NOT_FOUND,
    collectedAt = collectedAt,
)

/** What My reservations needs of GET /products/{id}: the reservation itself has no name and no pickup window. */
fun ProductResponse.toReservedProduct(): ReservedProduct = ReservedProduct(
    name = name,
    pickupFrom = pickupWindow.from,
    pickupUntil = pickupWindow.until,
)
