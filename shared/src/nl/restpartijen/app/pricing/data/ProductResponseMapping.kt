package nl.restpartijen.app.pricing.data

import nl.restpartijen.core.eurosToCents
import nl.restpartijen.core.product.dto.ProductResponse

/**
 * Turns the answer of GET /products/{id} into the model the rest of the app uses; the prices go from euros to whole
 * cents. ProductResponse comes from core, the class the server sends it with (#154). Kept apart from [ProductDetail],
 * so a change in the API stays inside the repository. This screen uses only the name, the prices and the status.
 *
 * The prices go through eurosToCents, the one conversion that the server uses too (FTD v3 B-25); why it rounds
 * instead of cutting off is explained there. The model has whole cents, the unit
 * [nl.restpartijen.app.core.ui.formatPrice] takes.
 */
fun ProductResponse.toProductDetail() = ProductDetail(
    name = name,
    originalPriceCents = eurosToCents(originalPrice),
    discountPercentage = discountPercentage,
    // A missing price stays missing: the model has the same null as the API, and the ViewModel decides what it means.
    currentPriceCents = currentPrice?.let(::eurosToCents),
    status = status,
)
