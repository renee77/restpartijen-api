package nl.restpartijen.app.core.ui

import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.number
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Instant

// The platform is Dutch: the server derives every window from opening hours in Europe/Amsterdam (PickupWindowCalculator)
// and the pickup happens at the shop. Amsterdam time, not the zone of the device, so the window shows what the shop
// sign says, also on a phone set to another zone.
internal val AMSTERDAM_TIME_ZONE = TimeZone.of("Europe/Amsterdam")

// Short names, Monday first, as isoDayNumber counts them (1 to 7). kotlinx-datetime has no names per language.
private val DUTCH_DAYS = listOf("ma", "di", "wo", "do", "vr", "za", "zo")
private val ENGLISH_DAYS = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
private val DUTCH_MONTHS = listOf("jan", "feb", "mrt", "apr", "mei", "jun", "jul", "aug", "sep", "okt", "nov", "dec")
private val ENGLISH_MONTHS = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")

/**
 * Formats a pickup window as the API gives it, for example `za 12 dec 9.00 – ma 14 dec 18.00` in Dutch and
 * `Sat 12 Dec 9:00 – Mon 14 Dec 18:00` in English. On one day the day is shown once: `za 12 dec 9.00 – 18.00`.
 *
 * The server lets a window run from the first opening moment to the last closing moment before the best-before date,
 * so it often spans days, nights and closed days in between (PickupWindowCalculator). Both ends therefore carry a day.
 * The times are in Amsterdam time, the time zone of the platform; seconds and fractions are dropped. [languageTag]
 * picks Dutch for every tag that starts with `nl`, as in [formatPrice], and English otherwise. The style is a choice
 * for a compact line: short names without a dot (`dec`, not `dec.`) and a 24-hour clock in both languages, with the
 * day before the month as in British English. Used by My offer (app FTD §5.2) and the reservation screens (§5.5).
 *
 * The order of [from] and [until] is not checked: the server guarantees that a window ends after it starts.
 *
 * @param from the start of the window, an ISO 8601 instant in UTC such as `2026-12-12T08:00:00Z`
 * @param until the end of the window, in the same form
 * @throws IllegalArgumentException when [from] or [until] is not an instant: the answer of the API does not fit its
 *   contract, which is a programming error and not something the user can fix (A-22)
 */
fun formatPickupWindow(from: String, until: String, languageTag: String): String {
    val start = Instant.parse(from).toLocalDateTime(AMSTERDAM_TIME_ZONE)
    val end = Instant.parse(until).toLocalDateTime(AMSTERDAM_TIME_ZONE)
    val dutch = languageTag.startsWith("nl")

    // The same day in Amsterdam, not in UTC: around midnight the two can differ.
    val endText = if (end.date == start.date) end.timeText(dutch) else end.dayAndTimeText(dutch)
    return "${start.dayAndTimeText(dutch)} – $endText"
}

private fun LocalDateTime.dayAndTimeText(dutch: Boolean) = "${date.dayText(dutch)} ${timeText(dutch)}"

/** The day without a year, such as `ma 14 dec` or `Mon 14 Dec`. Internal, because [formatBestBefore] uses it too. */
internal fun LocalDate.dayText(dutch: Boolean): String {
    val dayName = (if (dutch) DUTCH_DAYS else ENGLISH_DAYS)[dayOfWeek.isoDayNumber - 1]
    val monthName = (if (dutch) DUTCH_MONTHS else ENGLISH_MONTHS)[month.number - 1]
    return "$dayName $day $monthName"
}

// Dutch writes a time with a dot (9.00), English with a colon (9:00); neither puts a zero before the hour.
private fun LocalDateTime.timeText(dutch: Boolean): String {
    val separator = if (dutch) "." else ":"
    return "$hour$separator${minute.toString().padStart(2, '0')}"
}

/** Formats one moment, such as the deadline of a reservation, in Amsterdam time. */
fun formatDeadline(at: String, languageTag: String): String =
    Instant.parse(at).toLocalDateTime(AMSTERDAM_TIME_ZONE).dayAndTimeText(languageTag.startsWith("nl"))
