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
 * @throws IllegalStateException when the product has no current price. Only an expired product has none (FTD v3
 *   B-18), and this endpoint leaves those out, so server and app disagree: a programming error, not a Failure (the
 *   note under A-22, FTD §11.2). Leaving the product out would hide it from the supplier without a sign.
 */
fun ProductResponse.toSupplierProduct() = SupplierProduct(
    id = id,
    name = name,
    currentPriceCents = eurosToCents(checkNotNull(currentPrice) { "Product $id in the offer has no current price" }),
    allergens = allergens,
    pickupFrom = pickupWindow.from,
    pickupUntil = pickupWindow.until,
    status = status,
    quantity = quantity,
    bestBeforeAt = bestBeforeAt,
)
