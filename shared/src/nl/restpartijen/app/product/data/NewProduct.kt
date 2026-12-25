package nl.restpartijen.app.product.data

import kotlinx.datetime.LocalDate
import nl.restpartijen.core.Allergen
import nl.restpartijen.core.ProductCategory

/**
 * A product the supplier wants to place, as filled in on the screen Partij toevoegen (US-01, #158, FTD §5.1).
 * Kept apart from [SupplierProduct]: an id, a status, a pickup window and a current price only exist once the API
 * has stored the product. Kept apart from PlaceProductRequest as well, so the ViewModel never sees the API model;
 * the repository turns this into the request.
 *
 * No supplier: the API takes it from the token (FTD v3 §16.2). No pickup window: the API derives it from the opening
 * hours (US-10).
 *
 * @property category the product kind; it decides the longest shelf life and the discount tiers on the server
 * @property name the product name
 * @property originalPriceCents the price of the whole batch before any discount, in whole cents (FTD §11.1)
 * @property bestBeforeAt the best-before date on the label; a date without a time, as the API asks
 * @property quantity how many units are offered
 * @property barcode the barcode on the package, or null for a product without one
 * @property allergens the EU allergens the product contains; empty when none are given
 */
data class NewProduct(
    val category: ProductCategory,
    val name: String,
    val originalPriceCents: Long,
    val bestBeforeAt: LocalDate,
    val quantity: Int,
    val barcode: String?,
    val allergens: Set<Allergen>,
)
