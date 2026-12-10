package com.restpartijen.api.product.dto

import com.restpartijen.api.product.model.OpeningHours
import kotlinx.serialization.Serializable
import nl.restpartijen.core.product.dto.OpeningHoursResponse

/** Maps one open day to the API response; it only translates. */
fun OpeningHours.toResponse() = OpeningHoursResponse(day.name, opensAt.toString(), closesAt.toString())
