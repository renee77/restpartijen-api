package nl.restpartijen.core.product

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** The barcode rule (B-58): 7 to 14 digits, the same for the lookup, POST and PUT on the server and the scan in the app. */
class ProductRulesTest {
    @Test
    fun `an empty barcode is refused`() {
        assertFalse(isValidBarcode(""))
    }

    @Test
    fun `a barcode of only spaces is refused`() {
        assertFalse(isValidBarcode("   "))
    }

    @Test
    fun `a barcode with letters is refused`() {
        assertFalse(isValidBarcode("871040000000A"))
    }

    @Test
    fun `a barcode of 6 digits is refused`() {
        assertFalse(isValidBarcode("123456"))
    }

    @Test
    fun `a barcode of 15 digits is refused`() {
        assertFalse(isValidBarcode("1".repeat(15)))
    }

    @Test
    fun `barcodes of 7, 13 and 14 digits pass`() {
        // UPC-E, EAN-13 and GTIN-14: the same rule as the lookup, so a stored barcode can always be looked up
        for (barcode in listOf("1234567", "8710400000001", "1".repeat(14))) {
            assertTrue(isValidBarcode(barcode), barcode)
        }
    }
}
