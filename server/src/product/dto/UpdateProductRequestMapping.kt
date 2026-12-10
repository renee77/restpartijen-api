package com.restpartijen.api.product.dto

import com.restpartijen.api.product.service.UpdateProductCommand
import com.restpartijen.api.shared.Money
import kotlinx.datetime.LocalDate
import kotlinx.serialization.Serializable
import nl.restpartijen.core.Allergen
import nl.restpartijen.core.product.dto.UpdateProductRequest

/**
 * Turns the request into a command in domain types; it only translates.
 *
 * The shape was already checked by validateUpdateProductRequest in RequestValidation (400), so Money
 * receives a valid value here.
 */
fun UpdateProductRequest.toCommand(): UpdateProductCommand = UpdateProductCommand(
    name = name,
    originalPrice = Money.fromEuros(originalPrice),
    bestBeforeAt = bestBeforeAt.toBestBeforeAt(),
    quantity = quantity,
    barcode = barcode,
    allergens = allergens,
)
