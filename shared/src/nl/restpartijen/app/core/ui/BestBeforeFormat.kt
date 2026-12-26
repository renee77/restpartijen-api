package nl.restpartijen.app.core.ui

import kotlinx.datetime.toLocalDateTime
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

/**
 * Formats a best-before date as it is on the label, for example `ma 14 dec 2026` in Dutch and `Mon 14 Dec 2026` in
 * English. With the year, unlike [formatPickupWindow]: a product can keep until next year (decision Eva, 24 Dec).
 *
 * The API does not send that date but the moment it is over: the start of the next day in Amsterdam (Web API FTD
 * B-62). Shown as it is, every product would seem to keep one day longer. [languageTag] picks the language as in
 * [formatPickupWindow].
 *
 * @param bestBeforeAt the moment the best-before date ends, an ISO 8601 instant in UTC such as `2026-12-14T23:00:00Z`
 * @throws IllegalArgumentException when [bestBeforeAt] is not an instant: a programming error, not something the user
 *   can fix (A-22)
 */
fun formatBestBefore(bestBeforeAt: String, languageTag: String): String {
    // The day is over at 0:00 of the next day; one second earlier it is still the day on the label.
    val lastMoment = Instant.parse(bestBeforeAt) - 1.seconds
    val date = lastMoment.toLocalDateTime(AMSTERDAM_TIME_ZONE).date

    return "${date.dayText(dutch = languageTag.startsWith("nl"))} ${date.year}"
}
