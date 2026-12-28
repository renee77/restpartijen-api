package nl.restpartijen.app.reservation.data

import nl.restpartijen.core.ProductCategory

/**
 * What the user filters on in Discover (US-04). Null means that the filter is off; a product has to match every filter
 * that is on. The server does the filtering, the app only sends the filters along.
 *
 * @property category only products of this kind
 * @property maxPriceCents the highest price, in whole cents; the server compares it with the price after the discount
 * @property minShelfLifeHours the fewest hours a product must still keep
 */
data class SearchFilter(
    val category: ProductCategory? = null,
    val maxPriceCents: Long? = null,
    val minShelfLifeHours: Int? = null,
)
