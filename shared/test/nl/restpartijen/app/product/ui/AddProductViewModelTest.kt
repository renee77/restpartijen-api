package nl.restpartijen.app.product.ui

import kotlinx.datetime.LocalDate
import nl.restpartijen.core.Allergen
import nl.restpartijen.core.ProductCategory
import nl.restpartijen.core.product.MAX_TEXT_LENGTH
import shared.generated.resources.Res
import shared.generated.resources.add_product_name_required
import shared.generated.resources.add_product_name_too_long
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

// The ViewModel test of the form Partij toevoegen (US-01, #158).
class AddProductViewModelTest {
    private val viewModel = AddProductViewModel()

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
}
