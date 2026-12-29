package nl.restpartijen.app.reservation.data

import nl.restpartijen.core.eurosToCents
import nl.restpartijen.core.reservation.dto.SearchResultResponse

/**
 * Turns one product of GET /products into the model of the list on Discover (US-04). SearchResultResponse comes from
 * core, the class the server sends it with (#154); the prices go from euros to whole cents through eurosToCents, the
 * one conversion that the server uses too (FTD v3 B-25). The pickup window is left out: the list does not show it.
 */
fun SearchResultResponse.toFoundProduct(): FoundProduct = FoundProduct(
    id = id,
    name = name,
    category = category,
    supplierId = supplier.id,
    supplierName = supplier.name,
    originalPriceCents = eurosToCents(originalPrice),
    discountPercentage = discountPercentage,
    currentPriceCents = eurosToCents(currentPrice),
    shelfLifeRemainingHours = shelfLifeRemainingHours,
    supplierLocation = Coordinates(supplier.latitude, supplier.longitude),
)
