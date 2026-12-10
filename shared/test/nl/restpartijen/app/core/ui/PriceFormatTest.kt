package nl.restpartijen.app.core.ui

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class PriceFormatTest {
    @Test
    fun formatsCentsInEnglishWithEuroSignBeforeNumber() {
        assertEquals("€2.39", formatPrice(239, "en"))
    }

    @Test
    fun formatsCentsInDutchWithEuroSignAndSpaceBeforeNumber() {
        assertEquals("€ 2,39", formatPrice(239, "nl"))
    }

    @Test
    fun formatsZeroCentsInEnglishAsZeroEurosWithTwoDecimals() {
        assertEquals("€0.00", formatPrice(0, "en"))
    }

    @Test
    fun formatsZeroCentsInDutchAsZeroEurosWithTwoDecimals() {
        assertEquals("€ 0,00", formatPrice(0, "nl"))
    }

    @Test
    fun padsSingleDigitCentsToTwoDigitsInEnglish() {
        assertEquals("€0.05", formatPrice(5, "en"))
    }

    @Test
    fun padsSingleDigitCentsToTwoDigitsInDutch() {
        assertEquals("€ 0,05", formatPrice(5, "nl"))
    }

    @Test
    fun showsTwoDecimalsForWholeEurosInEnglish() {
        assertEquals("€1.00", formatPrice(100, "en"))
    }

    @Test
    fun showsTwoDecimalsForWholeEurosInDutch() {
        assertEquals("€ 1,00", formatPrice(100, "nl"))
    }

    @Test
    fun groupsThousandsInEnglish() {
        assertEquals("€1,234.56", formatPrice(123456, "en"))
    }

    @Test
    fun groupsThousandsInDutch() {
        assertEquals("€ 1.234,56", formatPrice(123456, "nl"))
    }

    @Test
    fun usesEnglishNotationForEnglishWithRegionUs() {
        assertEquals("€2.39", formatPrice(239, "en-US"))
    }

    @Test
    fun usesEnglishNotationForEnglishWithRegionGb() {
        assertEquals("€2.39", formatPrice(239, "en-GB"))
    }

    @Test
    fun usesDutchNotationForDutchWithRegionNl() {
        assertEquals("€ 2,39", formatPrice(239, "nl-NL"))
    }

    @Test
    fun aNegativePriceIsRejected() {
        assertFailsWith<IllegalArgumentException> { formatPrice(-5, "nl") }
    }

    @Test
    fun zeroCentsIsStillAllowed() {
        assertEquals("€ 0,00", formatPrice(0, "nl"))
    }

    @Test
    fun aGermanDeviceGetsTheEnglishNotation() {
        assertEquals("€2.39", formatPrice(239, "de"))
    }

    @Test
    fun dutchStaysDutch() {
        assertEquals("€ 2,39", formatPrice(239, "nl"))
    }
}
