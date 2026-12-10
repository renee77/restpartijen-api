package com.restpartijen.api.product.dto

import com.restpartijen.api.product.service.ProductDetail
import kotlinx.serialization.Serializable
import nl.restpartijen.core.Allergen
import nl.restpartijen.core.PickupWindowResponse
import nl.restpartijen.core.product.dto.ProductResponse

/**
 * Maps a product with its price to the API response; it only translates.
 * The status comes from the detail, not from the product, so an expired LISTED product shows as EXPIRED.
 */
fun ProductDetail.toResponse(): ProductResponse = ProductResponse(
    id = product.id,
    name = product.name,
    category = product.category.name,
    supplierId = product.supplier.id,
    barcode = product.barcode,
    originalPrice = product.originalPrice.toEuros(),
    bestBeforeAt = product.bestBeforeAt.toString(),
    quantity = product.quantity,
    status = status.name,
    pickupWindow = PickupWindowResponse(
        from = product.pickupWindow.from.toString(),
        until = product.pickupWindow.until.toString(),
    ),
    allergens = product.allergens,
    discountPercentage = price?.discountPercentage,
    currentPrice = price?.currentPrice?.toEuros(),
)
