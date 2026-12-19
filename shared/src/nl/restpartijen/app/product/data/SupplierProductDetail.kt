package nl.restpartijen.app.product.data

import nl.restpartijen.core.Allergen
import nl.restpartijen.core.ProductCategory
import nl.restpartijen.core.ProductStatus

/**
 * One product of the supplier with everything the detail screen of My offer shows, so the supplier can check that
 * it is right (US-03, #161, FTD §5.2). Kept apart from [SupplierProduct]: the list shows a short summary whose price
 * is always there, the detail shows every field and must handle a product that expired after the list was loaded
 * (decision Eva, 17 Dec). Kept apart from ProductResponse as well, so a change in the API stays inside the repository.
 *
 * No discount percentage: the screen does not show it. Should it ever be shown, it comes from the API, which
 * calculates it (PriceProvider), and the app does not work it out itself (decision Eva, 17 Dec).
 *
 * @property id the id of the product, to delete or change it
 * @property name the product name
 * @property category the product kind, such as FRESH
 * @property barcode the barcode on the package, or null when the supplier entered none
 * @property originalPriceCents the price before the discount, in whole cents (FTD §11.1)
 * @property currentPriceCents the price after the discount, in whole cents; null when the API gives none. That is an
 *   EXPIRED product, or a COLLECTED one past its best-before (#213). A LISTED or RESERVED product always has one
 * @property allergens the EU allergens the product contains
 * @property pickupFrom the start of the pickup window, as the ISO-8601 instant the API sends
 * @property pickupUntil the end of the pickup window, as the ISO-8601 instant the API sends
 * @property status the status the API shows; LISTED is the only one that can be deleted or changed (FTD v3 §5.3)
 * @property quantity how many units are offered
 * @property bestBeforeAt the moment the best-before date ends, as the ISO-8601 text the API sends
 */
data class SupplierProductDetail(
    val id: Long,
    val name: String,
    val category: ProductCategory,
    val barcode: String?,
    val originalPriceCents: Long,
    val currentPriceCents: Long?,
    val allergens: Set<Allergen>,
    val pickupFrom: String,
    val pickupUntil: String,
    val status: ProductStatus,
    val quantity: Int,
    val bestBeforeAt: String,
)
