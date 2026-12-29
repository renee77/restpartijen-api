package nl.restpartijen.app.core.ui

import kotlinx.datetime.LocalTime

/**
 * Formats a time of day, for example `9.00` in Dutch and `9:00` in English. A 24-hour clock in both languages, without
 * a zero before the hour. [languageTag] picks the language as in [formatPickupWindow], which uses this function too.
 */
fun formatTime(time: LocalTime, languageTag: String): String {
    val separator = if (languageTag.startsWith("nl")) "." else ":"
    return "${time.hour}$separator${time.minute.toString().padStart(2, '0')}"
}
