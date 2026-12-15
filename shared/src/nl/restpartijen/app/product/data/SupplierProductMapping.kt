package nl.restpartijen.app.product.data

import nl.restpartijen.core.eurosToCents
import nl.restpartijen.core.product.dto.ProductResponse

/**
 * Turns one product of GET /suppliers/{id}/products into the model of the list on My offer (US-03); the price goes
 * from euros to whole cents. ProductResponse comes from core, the class the server sends it with (#154). Kept apart
 * from [SupplierProduct], so a change in the API stays inside the repository.
 *
 * The price goes through eurosToCents, the one conversion that the server uses too (FTD v3 B-25); why it rounds
 * instead of cutting off is explained there.
 *
 * @return null when the product has no current price, so the repository leaves it out. That is a RESERVED product past
 *   its best-before date: the server gives no price after it (PricingService) and only turns a LISTED product into
 *   EXPIRED. Its reservation has lapsed as well, since it ends with the pickup window, so nobody can collect it any
 *   more (decision Eva, 15 Dec).
 */
fun ProductResponse.toSupplierProduct(): SupplierProduct? {
    val price = currentPrice ?: return null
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
