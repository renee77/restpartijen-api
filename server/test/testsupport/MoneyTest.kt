package com.restpartijen.api.testsupport

import com.restpartijen.api.shared.Money
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

/** The shared Money type: from cents, to euros, never negative. The euro-to-cents rounding is tested in core (EuroConversionTest). */
class MoneyTest {
    @Test
    fun `349 cents is 3_49 euros`() {
        assertEquals(3.49, Money.fromCents(349).toEuros())
    }

    @Test
    fun `negative amount is rejected`() {
        assertFailsWith<IllegalArgumentException> { Money.fromCents(-1) }
    }
}
