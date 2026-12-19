package nl.restpartijen.app.product.data

import nl.restpartijen.core.Allergen
import nl.restpartijen.core.ProductStatus

/**
 * One product in the offer of a supplier, as the list of My offer shows it (US-03, FTD §5.2). Kept apart from
 * ProductResponse, so a change in the API stays inside the repository; toSupplierProduct makes it.
 *
 * @property id the id of the product, to open or delete it
 * @property name the product name
 * @property currentPriceCents the price after the discount, in whole cents (FTD §11.1). Never missing: the API gives
 *   every product of My offer a price, and toSupplierProduct throws when one is missing (#213)
 * @property allergens the EU allergens the product contains
 * @property pickupFrom the start of the pickup window, as the ISO-8601 instant the API sends
 * @property pickupUntil the end of the pickup window, as the ISO-8601 instant the API sends
 * @property status LISTED or RESERVED, the only two the API gives here; it decides whether the product can be
 *   changed and deleted
 * @property quantity how many units are offered
 * @property bestBeforeAt the moment the best-before date ends, as the ISO-8601 text the API sends
 */
data class SupplierProduct(
    val id: Long,
    val name: String,
    val currentPriceCents: Long,
    val allergens: Set<Allergen>,
    val pickupFrom: String,
    val pickupUntil: String,
    val status: ProductStatus,
    val quantity: Int,
    val bestBeforeAt: String,
)
