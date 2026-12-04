package nl.restpartijen.app.product.data

/**
 * A suggestion for a new product after a scan (US-02): the form is filled in with it, and the supplier checks it.
 *
 * @property name the suggested name, or null when there is no usable one
 * @property allergens the allergens found; an empty set does not prove that the product has none
 * @property manualEntryRequired true when the API had no suggestion at all, so the supplier fills in everything
 */
data class ProductSuggestion(
    val name: String?,
    val allergens: Set<Allergen>,
    val manualEntryRequired: Boolean,
)
