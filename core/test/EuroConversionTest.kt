package nl.restpartijen.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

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

    @Test
    fun `prices just below a whole cent round up instead of being cut off`() {
        // 1.15 * 100 is 114.99999999999999 and 4.35 * 100 is 434.99999999999994; cutting off would lose a cent
        assertEquals(115L, eurosToCents(1.15))
        assertEquals(435L, eurosToCents(4.35))
    }

    @Test
    fun `a number that is not finite is refused`() {
        for (euros in listOf(Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY)) {
            assertFailsWith<IllegalArgumentException>("$euros") { eurosToCents(euros) }
        }
    }
}
