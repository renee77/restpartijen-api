package com.restpartijen.api.product.dto

import com.restpartijen.api.shared.ValidationException
import kotlinx.datetime.LocalTime
import nl.restpartijen.core.product.dto.OpeningHoursRequest

/**
 * Checks the shape of one open day: opening hours are whole minutes (decision 23 Oct 2026). Seconds would
 * also be cut off by the time column, so a stored week would differ from the one that was sent.
 *
 * @throws ValidationException when opensAt or closesAt has seconds; StatusPages turns it into a 400.
 */
fun requireWholeMinutes(request: OpeningHoursRequest) {
    requireWholeMinute(request.opensAt, field = "opensAt")
    requireWholeMinute(request.closesAt, field = "closesAt")
}

/** Refuses [time] when it has seconds or nanoseconds, with a ValidationException (400) that names [field]. */
private fun requireWholeMinute(time: LocalTime, field: String) {
    if (time.second != 0 || time.nanosecond != 0) {
        throw ValidationException("$field must be whole minutes, for example \"08:00\"", field = field)
    }
}
