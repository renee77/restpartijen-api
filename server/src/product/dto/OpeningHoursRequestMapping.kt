package com.restpartijen.api.product.dto

import com.restpartijen.api.product.service.OpeningHoursCommand
import com.restpartijen.api.shared.ValidationException
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalTime
import kotlinx.serialization.Serializable
import nl.restpartijen.core.product.dto.OpeningHoursRequest

/**
 * Turns the request into a command; it only translates. The service builds OpeningHours from it after the
 * 404 and 403 checks, and OpeningHours then checks closing after opening itself (422).
 */
fun OpeningHoursRequest.toCommand() = OpeningHoursCommand(day, opensAt, closesAt)
