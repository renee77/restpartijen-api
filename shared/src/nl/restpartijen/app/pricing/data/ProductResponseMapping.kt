package nl.restpartijen.app.pricing.data

import nl.restpartijen.core.ProductStatus
import nl.restpartijen.core.eurosToCents
import nl.restpartijen.core.product.dto.ProductResponse

/**
 * Turns the answer of GET /products/{id} into the model the rest of the app uses; the prices go from euros to whole
 * cents. ProductResponse comes from core, the class the server sends it with (#154). Kept apart from [ProductDetail],
 * so a change in the API stays inside the repository. This screen uses only the name, the prices and the status.
 *
 * The prices go through eurosToCents, the one conversion that the server uses too (FTD v3 B-18, B-25); why it rounds
 * instead of cutting off is explained there. The model has whole cents, the unit
 * [nl.restpartijen.app.core.ui.formatPrice] takes.
 *
 * @throws IllegalStateException when a LISTED or RESERVED product has no discount or no current price. The server
 *   shows an expired one as EXPIRED (#213), so a missing price here means that app and server do not fit together:
 *   a programming error, not something to show or hide (A-22). A COLLECTED product past its best-before has none
 *   either, and that is normal: it keeps its status and the nulls.
 */
fun ProductResponse.toProductDetail(): ProductDetail {
    if (status == ProductStatus.LISTED || status == ProductStatus.RESERVED) {
        checkNotNull(discountPercentage) { "Product $id has no discount, but its status is $status" }
        checkNotNull(currentPrice) { "Product $id has no current price, but its status is $status" }
    }
    return ProductDetail(
        name = name,
        originalPriceCents = eurosToCents(originalPrice),
        discountPercentage = discountPercentage,
        currentPriceCents = currentPrice?.let(::eurosToCents),
        status = status,
        pickupFrom = pickupWindow.from,
        pickupUntil = pickupWindow.until,
    )
}
