package nl.restpartijen.app.reservation.data

import nl.restpartijen.core.ProductCategory

/**
 * One product in the list of Discover (US-04, FTD §5.3). Kept apart from SearchResultResponse, so a change in the API
 * stays inside the repository; toFoundProduct makes it.
 *
 * @property id the id of the product, to open Product detail
 * @property name the product name
 * @property category the kind of product
 * @property supplierId the id of the supplier, to group the products per supplier on the map
 * @property supplierName the name of the supplier
 * @property originalPriceCents the price before the discount, in whole cents
 * @property discountPercentage the discount that applies now; 0 when there is none
 * @property currentPriceCents the price after the discount, in whole cents
 * @property shelfLifeRemainingHours whole hours until the best-before moment, rounded down by the server
 * @property supplierLocation where the supplier is, for the distance and the map
 */
data class FoundProduct(
    val id: Long,
    val name: String,
    val category: ProductCategory,
    val supplierId: Long,
    val supplierName: String,
    val originalPriceCents: Long,
    val discountPercentage: Int,
    val currentPriceCents: Long,
    val shelfLifeRemainingHours: Long,
    val supplierLocation: Coordinates,
)
