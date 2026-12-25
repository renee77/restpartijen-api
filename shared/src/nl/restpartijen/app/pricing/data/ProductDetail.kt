package nl.restpartijen.app.pricing.data

import nl.restpartijen.core.ProductStatus

/**
 * What the product detail screen shows (US-07). The prices are in whole cents. The API leaves the discount and the
 * current price out for an expired product (FTD v3 B-18) and for a collected one past its best-before, so they are
 * null then. A LISTED or RESERVED product always has both: the mapping throws otherwise (#213).
 */
data class ProductDetail(
    val name: String,
    val originalPriceCents: Long,
    val discountPercentage: Int?,
    val currentPriceCents: Long?,
    val status: ProductStatus,
    val pickupFrom: String,
    val pickupUntil: String,
)
