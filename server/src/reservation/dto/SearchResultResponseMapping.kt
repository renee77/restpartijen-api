package com.restpartijen.api.reservation.dto

import com.restpartijen.api.reservation.model.SearchResult
import kotlinx.serialization.Serializable
import nl.restpartijen.core.PickupWindowResponse
import nl.restpartijen.core.reservation.dto.SearchResultResponse
import nl.restpartijen.core.reservation.dto.SupplierResponse

/** Maps a search hit to its JSON answer: prices in euros and the moments as ISO-8601 text. */
fun SearchResult.toResponse() = SearchResultResponse(
    id = product.id,
    name = product.name,
    category = product.category.name,
    supplier = SupplierResponse(
        id = product.supplier.id,
        name = product.supplier.name,
        latitude = product.supplier.latitude,
        longitude = product.supplier.longitude,
    ),
    originalPrice = price.originalPrice.toEuros(),
    discountPercentage = price.discountPercentage,
    currentPrice = price.currentPrice.toEuros(),
    shelfLifeRemainingHours = shelfLifeRemaining.inWholeHours,
    pickupWindow = PickupWindowResponse(
        from = product.pickupWindow.from.toString(),
        until = product.pickupWindow.until.toString(),
    ),
)
