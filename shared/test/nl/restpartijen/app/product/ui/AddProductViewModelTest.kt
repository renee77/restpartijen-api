package nl.restpartijen.app.product.ui

import kotlinx.datetime.LocalDate
import nl.restpartijen.core.Allergen
import nl.restpartijen.core.ProductCategory
import nl.restpartijen.core.product.MAX_TEXT_LENGTH
import shared.generated.resources.Res
import shared.generated.resources.add_product_barcode_invalid
import shared.generated.resources.add_product_category_required
import shared.generated.resources.add_product_date_passed
import shared.generated.resources.add_product_date_required
import shared.generated.resources.add_product_name_required
import shared.generated.resources.add_product_name_too_long
import shared.generated.resources.add_product_price_invalid
import shared.generated.resources.add_product_quantity_invalid
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.time.Clock
import kotlin.time.Instant

// The ViewModel test of the form Partij toevoegen (US-01, #158).
class AddProductViewModelTest {
    // Half past midnight in Amsterdam on 29 December, while it is still the 28th in UTC: so a test also sees which time
    // zone decides what today is.
    private val clock = object : Clock {
        override fun now() = Instant.parse("2026-12-28T23:30:00Z")
    }
    private val today = LocalDate(2026, 12, 29)

    private val viewModel = AddProductViewModel(clock)

    @Test
    fun startsWithAnEmptyForm() {
        assertEquals(AddProductUiState(), viewModel.uiState.value)
    }

    // Every field in one test: a function that forgets the earlier input would show here.
    @Test
    fun keepsEverythingTheSupplierFillsIn() {
        viewModel.setCategory(ProductCategory.FRESH)
        viewModel.setName("Volkorenbrood")
        viewModel.setOriginalPrice("12,50")
        viewModel.setBestBeforeAt(LocalDate(2027, 1, 5))
        viewModel.setQuantity("10")
        viewModel.setBarcode("8712345678906")
        viewModel.setAllergen(Allergen.CEREALS_CONTAINING_GLUTEN, chosen = true)

        assertEquals(
            ProductInput(
                category = ProductCategory.FRESH,
                name = "Volkorenbrood",
                originalPrice = "12,50",
                bestBeforeAt = LocalDate(2027, 1, 5),
                quantity = "10",
                barcode = "8712345678906",
                allergens = setOf(Allergen.CEREALS_CONTAINING_GLUTEN),
            ),
            viewModel.uiState.value.input,
        )
    }

    @Test
    fun removesOnlyTheAllergenThatIsSwitchedOff() {
        viewModel.setAllergen(Allergen.MILK, chosen = true)
        viewModel.setAllergen(Allergen.EGGS, chosen = true)

        viewModel.setAllergen(Allergen.MILK, chosen = false)

        assertEquals(setOf(Allergen.EGGS), viewModel.uiState.value.input.allergens)
    }

    private fun nameError() = viewModel.uiState.value.fieldErrors[ProductField.NAME]

    @Test
    fun asksForANameWhenItIsEmpty() {
        viewModel.place()

        assertEquals(Res.string.add_product_name_required, nameError())
    }

    @Test
    fun asksForANameWhenItHasOnlySpaces() {
        viewModel.setName("   ")
        viewModel.place()

        assertEquals(Res.string.add_product_name_required, nameError())
    }

    @Test
    fun refusesANameThatIsOneCharacterTooLong() {
        viewModel.setName("a".repeat(MAX_TEXT_LENGTH + 1))
        viewModel.place()

        assertEquals(Res.string.add_product_name_too_long, nameError())
    }

    @Test
    fun acceptsTheLongestName() {
        viewModel.setName("a".repeat(MAX_TEXT_LENGTH))
        viewModel.place()

        assertNull(nameError())
    }

    // The check waits for the button (decision Eva, 29 Dec): a message while typing comes too early.
    @Test
    fun showsNoMessageBeforePlacing() {
        viewModel.setName("   ")

        assertNull(nameError())
    }

    @Test
    fun removesTheMessageOnceTheNameChanges() {
        viewModel.place()
        assertNotNull(nameError())

        viewModel.setName("V")

        assertNull(nameError())
    }

    @Test
    fun keepsTheMessageOfTheNameWhenAnotherFieldChanges() {
        viewModel.place()

        viewModel.setQuantity("10")

        assertEquals(Res.string.add_product_name_required, nameError())
    }

    private fun quantityError() = viewModel.uiState.value.fieldErrors[ProductField.QUANTITY]

    @Test
    fun refusesAQuantityThatIsNotAWholeNumberOfAtLeastOne() {
        for (quantity in listOf("", "abc", "1,5", "0", "-1")) {
            viewModel.setQuantity(quantity)
            viewModel.place()

            assertEquals(Res.string.add_product_quantity_invalid, quantityError(), "quantity \"$quantity\"")
        }
    }

    @Test
    fun acceptsAQuantityOfOne() {
        viewModel.setQuantity("1")
        viewModel.place()

        assertNull(quantityError())
    }

    @Test
    fun removesTheMessageOnceTheQuantityChanges() {
        viewModel.place()
        assertNotNull(quantityError())

        viewModel.setQuantity("1")

        assertNull(quantityError())
    }

    // Every wrong field gets its message in one go, so the supplier does not find them one by one.
    @Test
    fun showsTheMessagesOfAllWrongFieldsAtOnce() {
        viewModel.place()

        // Not the barcode: a product without one is fine.
        assertEquals(
            setOf(
                ProductField.CATEGORY,
                ProductField.NAME,
                ProductField.ORIGINAL_PRICE,
                ProductField.BEST_BEFORE_AT,
                ProductField.QUANTITY,
            ),
            viewModel.uiState.value.fieldErrors.keys,
        )
    }

    private fun priceError() = viewModel.uiState.value.fieldErrors[ProductField.ORIGINAL_PRICE]

    // "1.250" can mean 1250 euros or 1.25, so the app does not guess (decision Eva, 29 Dec).
    @Test
    fun refusesAPriceThatIsNotAnAmount() {
        for (price in listOf("", "abc", "-5", "12,505", "1.250")) {
            viewModel.setOriginalPrice(price)
            viewModel.place()

            assertEquals(Res.string.add_product_price_invalid, priceError(), "price \"$price\"")
        }
    }

    @Test
    fun acceptsAPriceWithACommaOrADot() {
        for (price in listOf("0", "12", "12,5", "12,50", "12.50")) {
            viewModel.setOriginalPrice(price)
            viewModel.place()

            assertNull(priceError(), "price \"$price\"")
        }
    }

    @Test
    fun removesTheMessageOnceThePriceChanges() {
        viewModel.place()
        assertNotNull(priceError())

        viewModel.setOriginalPrice("12,50")

        assertNull(priceError())
    }

    private fun dateError() = viewModel.uiState.value.fieldErrors[ProductField.BEST_BEFORE_AT]

    @Test
    fun asksForADateWhenNoneIsChosen() {
        viewModel.place()

        assertEquals(Res.string.add_product_date_required, dateError())
    }

    @Test
    fun refusesADateThatHasPassed() {
        viewModel.setBestBeforeAt(LocalDate(2026, 12, 28))
        viewModel.place()

        assertEquals(Res.string.add_product_date_passed, dateError())
    }

    // A product is good for the whole day on its label, on the server too (toBestBeforeAt).
    @Test
    fun acceptsToday() {
        viewModel.setBestBeforeAt(today)
        viewModel.place()

        assertNull(dateError())
    }

    @Test
    fun removesTheMessageOnceTheDateChanges() {
        viewModel.place()
        assertNotNull(dateError())

        viewModel.setBestBeforeAt(today)

        assertNull(dateError())
    }

    private fun barcodeError() = viewModel.uiState.value.fieldErrors[ProductField.BARCODE]

    @Test
    fun refusesABarcodeThatIsNotSevenToFourteenDigits() {
        for (barcode in listOf("123456", "123456789012345", "12345ab")) {
            viewModel.setBarcode(barcode)
            viewModel.place()

            assertEquals(Res.string.add_product_barcode_invalid, barcodeError(), "barcode \"$barcode\"")
        }
    }

    // Empty is right too: bread from a bakery has no barcode.
    @Test
    fun acceptsNoBarcodeAndTheShortestAndLongestOne() {
        for (barcode in listOf("", "1234567", "12345678901234")) {
            viewModel.setBarcode(barcode)
            viewModel.place()

            assertNull(barcodeError(), "barcode \"$barcode\"")
        }
    }

    @Test
    fun removesTheMessageOnceTheBarcodeChanges() {
        viewModel.setBarcode("123")
        viewModel.place()
        assertNotNull(barcodeError())

        viewModel.setBarcode("1234")

        assertNull(barcodeError())
    }

    private fun categoryError() = viewModel.uiState.value.fieldErrors[ProductField.CATEGORY]

    @Test
    fun asksForAProductKindWhenNoneIsChosen() {
        viewModel.place()

        assertEquals(Res.string.add_product_category_required, categoryError())
    }

    @Test
    fun removesTheMessageOnceAProductKindIsChosen() {
        viewModel.place()
        assertNotNull(categoryError())

        viewModel.setCategory(ProductCategory.FRESH)

        assertNull(categoryError())
    }

    @Test
    fun showsNoMessagesWhenEveryFieldIsRight() {
        viewModel.setCategory(ProductCategory.FRESH)
        viewModel.setName("Volkorenbrood")
        viewModel.setOriginalPrice("12,50")
        viewModel.setBestBeforeAt(today)
        viewModel.setQuantity("10")
        viewModel.place()

        assertEquals(emptyMap(), viewModel.uiState.value.fieldErrors)
    }
}
