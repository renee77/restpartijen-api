package nl.restpartijen.app.core.ui

import kotlin.math.roundToLong

/**
 * Formats a distance in kilometres, using the notation of the given language: one decimal below 10 km ("2,3 km" in
 * Dutch, "2.3 km" otherwise) and whole kilometres from there.
 */
fun formatDistance(meters: Double, languageTag: String): String {
    val tenths = (meters / 100).roundToLong()
    // Decided after rounding, so 9.96 km becomes "10 km" and not "10.0 km".
    if (tenths >= 100) return "${(meters / 1000).roundToLong()} km"

    val separator = if (languageTag.startsWith("nl")) "," else "."
    return "${tenths / 10}$separator${tenths % 10} km"
}
