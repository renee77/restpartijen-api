package nl.restpartijen.app.product.data

import nl.restpartijen.core.ProductStatus
import nl.restpartijen.core.eurosToCents
import nl.restpartijen.core.product.dto.ProductResponse

/**
 * Turns one product of GET /suppliers/{id}/products into the model of the list on My offer (US-03); the price goes
 * from euros to whole cents. ProductResponse comes from core, the class the server sends it with (#154).
 *
 * The price goes through eurosToCents, the one conversion that the server uses too (FTD v3 B-25); why it rounds
 * instead of cutting off is explained there.
 *
 * @throws IllegalStateException when the product has no current price. The server gives none for an expired
 *   product, but leaves it out of this list, a RESERVED one too (#219). A missing price therefore means that app and
 *   server do not fit together: a programming error, which is not shown as an error screen or hidden (#213, A-22).
 */
fun ProductResponse.toSupplierProduct(): SupplierProduct {
    val price = checkNotNull(currentPrice) { "Product $id has no current price, but My offer only gets priced ones" }
    return SupplierProduct(
        id = id,
        name = name,
        currentPriceCents = eurosToCents(price),
        allergens = allergens,
        pickupFrom = pickupWindow.from,
        pickupUntil = pickupWindow.until,
        status = status,
        quantity = quantity,
        bestBeforeAt = bestBeforeAt,
    )
}

/**
 * Turns the product of GET /products/{id} into the model of the detail screen of My offer (US-03, #161); both prices
 * go from euros to whole cents through eurosToCents, like the list (FTD v3 B-25). The supplier id and the discount
 * percentage are left out: the screen does not use them (decision Eva, 17 Dec).
 *
 * Unlike the list, a missing current price can be normal here: the product may have expired after the list was
 * loaded. The API then gives it as EXPIRED, and a COLLECTED product past its best-before keeps its status; both come
 * without a price (FTD v3 B-18, #213). The model keeps that null, and the ViewModel decides what the screen shows.
 *
 * @throws IllegalStateException when a LISTED or RESERVED product has no current price. The API always gives those
 *   one, so a missing price means that app and server do not fit together: a programming error (#213, A-22), handled
 *   the same way as on Productdetail.
 */
fun ProductResponse.toSupplierProductDetail(): SupplierProductDetail {
    if (status == ProductStatus.LISTED || status == ProductStatus.RESERVED) {
        checkNotNull(currentPrice) { "Product $id has no current price, but its status is $status" }
    }
    return SupplierProductDetail(
        id = id,
        name = name,
        category = category,
        barcode = barcode,
        originalPriceCents = eurosToCents(originalPrice),
        // eurosToCents only for a price that is there; a missing one stays null (see above).
        currentPriceCents = currentPrice?.let(::eurosToCents),
        allergens = allergens,
        pickupFrom = pickupWindow.from,
        pickupUntil = pickupWindow.until,
        status = status,
        quantity = quantity,
        bestBeforeAt = bestBeforeAt,
    )
}
