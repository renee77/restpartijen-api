package nl.restpartijen.core.reservation.dto

import kotlinx.serialization.Serializable
import nl.restpartijen.core.PickupWindowResponse
import nl.restpartijen.core.ProductCategory

/**
 * One product in the search result (US-04). Prices in euros (B-25); the supplier's coordinates let the app compute
 * the distance (§18.1).
 *
 * @property id the product id
 * @property name the product name
 * @property category the product category; the JSON is the enum name
 * @property supplier name and location of the supplier
 * @property originalPrice the price without discount, in euros
 * @property discountPercentage the discount that applies now
 * @property currentPrice the price after discount, in euros
 * @property shelfLifeRemainingHours whole hours left until the best-before moment, rounded down
 * @property pickupWindow when the product can be collected
 */
@Serializable
data class SearchResultResponse(
    val id: Long,
    val name: String,
    val category: ProductCategory,
    val supplier: SupplierResponse,
    val originalPrice: Double,
    val discountPercentage: Int,
    val currentPrice: Double,
    val shelfLifeRemainingHours: Long,
    val pickupWindow: PickupWindowResponse,
)

/**
 * Name and location of the supplier, without personal data (§15).
 *
 * @property id the supplier id
 * @property name the supplier name
 * @property latitude the supplier's latitude, so the app can compute the distance
 * @property longitude the supplier's longitude, so the app can compute the distance
 */
@Serializable
data class SupplierResponse(val id: Long, val name: String, val latitude: Double, val longitude: Double)
