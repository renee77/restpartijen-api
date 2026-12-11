package com.restpartijen.api.testsupport

import com.restpartijen.api.shared.Money
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

/**
 * The shared Money type: from cents, to euros, never negative. The cases of the euro-to-cents rounding are in core
 * (EuroConversionTest); here one shows that fromEuros uses it.
 */
class MoneyTest {
    @Test
    fun `fromEuros rounds to the nearest cent with the shared conversion`() {
        // 0.29 * 100 is 28.999999999999996: cutting off would give 28
        assertEquals(29L, Money.fromEuros(0.29).cents)
    }

    @Test
    fun `349 cents is 3_49 euros`() {
        assertEquals(3.49, Money.fromCents(349).toEuros())
    }

    @Test
    fun `negative amount is rejected`() {
        assertFailsWith<IllegalArgumentException> { Money.fromCents(-1) }
    }
}
