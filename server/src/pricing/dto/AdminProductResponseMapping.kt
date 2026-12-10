package com.restpartijen.api.pricing.dto

import com.restpartijen.api.shared.ProductView
import kotlinx.serialization.Serializable
import nl.restpartijen.core.ProductStatus
import nl.restpartijen.core.pricing.dto.AdminProductResponse

/** Maps a product view to the admin response. */
fun ProductView.toAdminResponse() = AdminProductResponse(
    id = id,
    name = name,
    status = status,
    supplierName = supplier.name,
    pickupWindowStart = pickupWindow.from.toString(),
    pickupWindowEnd = pickupWindow.until.toString(),
)
