package com.restpartijen.api.product.dto

import com.restpartijen.api.product.service.PlaceProductCommand
import com.restpartijen.api.shared.Money
import kotlinx.datetime.LocalDate
import kotlinx.serialization.Serializable
import nl.restpartijen.core.Allergen
import nl.restpartijen.core.ProductCategory
import nl.restpartijen.core.product.dto.PlaceProductRequest

/**
 * Turns the request into a command in domain types; it only translates.
 *
 * The shape was already checked by validatePlaceProductRequest in RequestValidation (400), so Money
 * receives a valid value here.
 */
fun PlaceProductRequest.toCommand(): PlaceProductCommand = PlaceProductCommand(
    category = category,
    name = name,
    originalPrice = Money.fromEuros(originalPrice),
    bestBeforeAt = bestBeforeAt.toBestBeforeAt(),
    quantity = quantity,
    barcode = barcode,
    allergens = allergens,
)
