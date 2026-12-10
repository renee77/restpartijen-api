package nl.restpartijen.app.pricing.data

import nl.restpartijen.core.ProductStatus

/**
 * What the product detail screen shows (US-07). The prices are in whole cents. The API leaves the discount and the
 * current price out for an expired product (FTD v3 B-18), so they are null then.
 */
data class ProductDetail(
    val name: String,
    val originalPriceCents: Long,
    val discountPercentage: Int?,
    val currentPriceCents: Long?,
    val status: ProductStatus,
)
