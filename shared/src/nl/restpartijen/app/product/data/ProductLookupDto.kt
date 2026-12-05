package nl.restpartijen.app.product.data

import kotlinx.serialization.Serializable

/**
 * The JSON of GET /products/lookup/{barcode}, exactly as the API sends it
 * (server/src/product/dto/ProductLookupResponse.kt).
 *
 * Kept apart from [ProductLookup], the model the rest of the app uses, so a change in the API stays inside the
 * repository. The field names are the contract with the server: kotlinx.serialization reads each JSON key into the
 * field with the same name.
 *
 * @property name null when there is no usable name; the server always sends the key, also when it is null
 */
@Serializable
data class ProductLookupDto(val name: String?, val allergens: Set<Allergen>, val manualEntryRequired: Boolean)

/** Turns the answer of the API into the model the rest of the app uses; it only translates. */
fun ProductLookupDto.toProductLookup() = ProductLookup(name, allergens, manualEntryRequired)
