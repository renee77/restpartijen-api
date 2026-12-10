package nl.restpartijen.app.product.data

import nl.restpartijen.core.Allergen

/**
 * The outcome of a barcode lookup (US-02): a suggestion for a new product. The form is filled in with it, and the
 * supplier checks it.
 *
 * @property name the suggested name, or null when there is no usable one
 * @property allergens the allergens found; an empty set does not prove that the product has none
 * @property manualEntryRequired true when the API had no suggestion at all, so the supplier fills in everything
 */
data class ProductLookup(val name: String?, val allergens: Set<Allergen>, val manualEntryRequired: Boolean)
