package nl.restpartijen.app.product.data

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
