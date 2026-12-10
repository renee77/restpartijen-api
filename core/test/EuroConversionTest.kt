package nl.restpartijen.core

import kotlin.test.Test
import kotlin.test.assertEquals

/** The one conversion from euros to whole cents (B-25), used by the server (Money.fromEuros) and the app. */
class EuroConversionTest {
    @Test
    fun `euros are rounded to the nearest cent`() {
        assertEquals(29L, eurosToCents(0.29))
    }

    @Test
    fun `3_49 euros is 349 cents`() {
        assertEquals(349L, eurosToCents(3.49))
    }

    @Test
    fun `whole euros convert without a remainder`() {
        assertEquals(500L, eurosToCents(5.00))
    }
}
