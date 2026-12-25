package nl.restpartijen.app.product.data

import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalTime
import nl.restpartijen.core.product.dto.OpeningHoursRequest
import nl.restpartijen.core.product.dto.OpeningHoursResponse

/**
 * Turns one open day of the API into the model of the app (US-10). The answer carries plain text, such as "MONDAY" and
 * "08:00"; the form works with a day and a time.
 *
 * @throws IllegalArgumentException when the day or a time cannot be read. The answer then does not fit the contract of
 *   the API: a programming error, not something the user can fix (A-22).
 */
fun OpeningHoursResponse.toOpeningHours(): OpeningHours = OpeningHours(
    day = DayOfWeek.valueOf(day),
    opensAt = LocalTime.parse(opensAt),
    closesAt = LocalTime.parse(closesAt),
)

/**
 * Turns one open day into the shape PUT /suppliers/{id}/opening-hours reads (US-10). The fields are the same today; the
 * two stay apart so a change in the API is a change in this file only.
 */
fun OpeningHours.toOpeningHoursRequest(): OpeningHoursRequest = OpeningHoursRequest(
    day = day,
    opensAt = opensAt,
    closesAt = closesAt,
)
