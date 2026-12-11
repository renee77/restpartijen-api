package nl.restpartijen.core.product.dto

import kotlinx.serialization.Serializable
import nl.restpartijen.core.Allergen
import nl.restpartijen.core.PickupWindowResponse
import nl.restpartijen.core.ProductCategory
import nl.restpartijen.core.ProductStatus

/**
 * JSON response for a single product (US-01, TC-01).
 *
 * Kept separate from the domain model so the API contract can change
 * without touching SurplusProduct, and vice versa.
 * The price is in euros (B-25); times are ISO-8601 text, like ReservationResponse.
 * Only the supplier id: the client needs nothing more about the supplier here.
 * discountPercentage and currentPrice come from PriceProvider (§5.7, §10.1); both are null when expired (B-18).
 *
 * @property id the id of the product
 * @property supplierId the id of the supplier that offers it
 * @property category the product kind, such as FRESH
 * @property name the product name
 * @property barcode the barcode on the package, or null
 * @property originalPrice the price in euros before any discount
 * @property bestBeforeAt the moment the best-before date ends, as ISO-8601 text
 * @property quantity how many units are offered
 * @property status the status to show, such as LISTED; EXPIRED for an expired LISTED product. Never REMOVED: a removed
 *   product is a 404 (B-32). An enum, so server and app know the same values (#154); the JSON is the enum name
 * @property pickupWindow when the product can be collected
 * @property allergens the EU allergens the product contains
 * @property discountPercentage the current discount, from 0 to 100; null when expired
 * @property currentPrice the price in euros after the discount; null when expired
 */
@Serializable
data class ProductResponse(
    val id: Long,
    val supplierId: Long,
    val category: ProductCategory,
    val name: String,
    val barcode: String?,
    val originalPrice: Double,
    val bestBeforeAt: String,
    val quantity: Int,
    val status: ProductStatus,
    val pickupWindow: PickupWindowResponse,
    val allergens: Set<Allergen>,
    val discountPercentage: Int?,
    val currentPrice: Double?,
)
