package nl.restpartijen.app.pricing.data

import nl.restpartijen.core.eurosToCents
import nl.restpartijen.core.product.dto.ProductResponse

/**
 * Turns the answer of GET /products/{id} into the model the rest of the app uses; the prices go from euros to whole
 * cents. ProductResponse comes from core, the class the server sends it with (#154). Kept apart from [ProductDetail],
 * so a change in the API stays inside the repository. This screen uses only the name, the prices and the status.
 *
 * The prices go through eurosToCents, the one conversion that the server uses too (FTD v3 B-25). It rounds instead
 * of cutting off the decimals: a Double cannot hold every price exactly, so 1.15 * 100 is 114.99999999999999 and
 * `toLong()` would show a price that is one cent too low ([nl.restpartijen.app.core.ui.formatPrice] takes cents).
 */
fun ProductResponse.toProductDetail() = ProductDetail(
    name = name,
    originalPriceCents = eurosToCents(originalPrice),
    discountPercentage = discountPercentage,
    // A missing price stays missing: the model has the same null as the API, and the ViewModel decides what it means.
    currentPriceCents = currentPrice?.let(::eurosToCents),
    status = status,
)
