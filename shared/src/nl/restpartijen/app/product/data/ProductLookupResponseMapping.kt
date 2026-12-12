package nl.restpartijen.app.product.data

import nl.restpartijen.core.product.dto.ProductLookupResponse

/**
 * Turns the answer of the API into the model the rest of the app uses; it only translates.
 *
 * [ProductLookupResponse] in core is the JSON as the server sends it. [ProductLookup] is kept apart from it, so a
 * change in the API stays inside the repository.
 */
fun ProductLookupResponse.toProductLookup() = ProductLookup(name, allergens, manualEntryRequired)
