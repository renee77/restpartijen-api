package com.restpartijen.api.product.dto

import com.restpartijen.api.product.service.ProductLookup
import kotlinx.serialization.Serializable
import nl.restpartijen.core.Allergen
import nl.restpartijen.core.product.dto.ProductLookupResponse

/** Maps the suggestion of the service to the API response; it only translates. */
fun ProductLookup.toResponse() = ProductLookupResponse(name, allergens, manualEntryRequired)
