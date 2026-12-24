package nl.restpartijen.app.product.ui

import nl.restpartijen.app.product.data.SupplierProduct
import nl.restpartijen.app.product.data.SupplierProductDetail
import nl.restpartijen.core.Allergen
import nl.restpartijen.core.ProductCategory
import nl.restpartijen.core.ProductStatus

/**
 * One product of the offer of a supplier, for the tests of My offer (US-03): the ViewModel tests and the UI tests
 * share it, so both work with the same product. Only what a test varies is a parameter; the price is 249 cents and the
 * pickup window 16:00–17:00 UTC on 13 December 2026.
 */
internal fun supplierProduct(id: Long = 1, name: String = "Goudse kaas", status: ProductStatus = ProductStatus.LISTED) =
    SupplierProduct(
        id = id,
        name = name,
        currentPriceCents = 249,
        allergens = setOf(Allergen.MILK),
        pickupFrom = "2026-12-13T16:00:00Z",
        pickupUntil = "2026-12-13T17:00:00Z",
        status = status,
        quantity = 3,
        bestBeforeAt = "2026-12-14T23:00:00Z",
    )

/**
 * One product with every field, for the tests of the detail screen of My offer (US-03, #161). Same values as
 * [supplierProduct], plus what only the detail has. Only what a test varies is a parameter.
 */
internal fun supplierProductDetail(
    id: Long = 42,
    status: ProductStatus = ProductStatus.LISTED,
    currentPriceCents: Long? = 249,
    allergens: Set<Allergen> = setOf(Allergen.MILK),
    barcode: String? = "8712345678901",
) = SupplierProductDetail(
    id = id,
    name = "Goudse kaas",
    category = ProductCategory.FRESH,
    barcode = barcode,
    originalPriceCents = 498,
    currentPriceCents = currentPriceCents,
    allergens = allergens,
    pickupFrom = "2026-12-13T16:00:00Z",
    pickupUntil = "2026-12-13T17:00:00Z",
    status = status,
    quantity = 3,
    bestBeforeAt = "2026-12-14T23:00:00Z",
)
