package nl.restpartijen.app.product.ui

import kotlinx.datetime.LocalDate
import nl.restpartijen.core.Allergen
import nl.restpartijen.core.ProductCategory
import kotlin.test.Test
import kotlin.test.assertEquals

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
}
