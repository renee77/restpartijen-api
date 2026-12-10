package nl.restpartijen.app.core.ui

/**
 * Formats an amount in whole euro cents as euros, using the notation of the given language.
 * The currency is always the euro, in every language (A-28).
 *
 * A price is never negative: [cents] must be 0 or more, otherwise this throws an [IllegalArgumentException].
 */
fun formatPrice(cents: Long, languageTag: String): String {
    require(cents >= 0) { "A price cannot be negative, but was $cents cents" }

    val euros = cents / 100
    val restCents = (cents % 100).toString().padStart(2, '0')
    val isDutch = languageTag.startsWith("nl")
    val groupSeparator = if (isDutch) "." else ","
    val eurosWithGrouping = euros.toString().reversed().chunked(3).joinToString(groupSeparator).reversed()

    return if (isDutch) {
        "€ $eurosWithGrouping,$restCents"
    } else {
        "€$eurosWithGrouping.$restCents"
    }
}
