package nl.restpartijen.app.core.error

import kotlin.test.assertEquals

/**
 * Checks that [actual] is [expected], like assertEquals, with a failure message people can read.
 *
 * The check compares the whole ErrorMessage: text and field, and any part added later, because a data class compares
 * all its fields. [describe] is only for the message: StringResource has no toString() of its own, so without it a
 * failure shows `StringResource@94c9c2b2` instead of the name of the text.
 */
fun assertErrorMessage(expected: ErrorMessage, actual: ErrorMessage) =
    assertEquals(expected, actual, "expected ${expected.describe()} but was ${actual.describe()}")

/** The name of the text in strings.xml, plus the field if there is one: `error_invalid_field (barcode)`. */
fun ErrorMessage.describe(): String = text.key + (field?.let { " ($it)" } ?: "")
