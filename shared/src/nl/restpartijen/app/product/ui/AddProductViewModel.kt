package nl.restpartijen.app.product.ui

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.datetime.LocalDate
import nl.restpartijen.core.Allergen
import nl.restpartijen.core.ProductCategory
import nl.restpartijen.core.product.MAX_TEXT_LENGTH
import org.jetbrains.compose.resources.StringResource
import shared.generated.resources.Res
import shared.generated.resources.add_product_name_required
import shared.generated.resources.add_product_name_too_long

/**
 * Holds the state of the form Partij toevoegen (US-01, #158, FTD §5.1). The input is kept here and not in the screen,
 * because the barcode lookup fills in fields too (US-02). The set functions only keep what is filled in, also when it
 * is wrong: the supplier may still be typing.
 */
class AddProductViewModel : ViewModel() {
    // Every change of the form lands here. Private, so only this ViewModel changes the state; the screen gets a
    // read-only view of it.
    private val _uiState = MutableStateFlow(AddProductUiState())

    /** The state of the form. Starts as the empty form, because there is nothing to fetch. */
    val uiState: StateFlow<AddProductUiState> = _uiState.asStateFlow()

    /** Keeps the chosen product kind. */
    fun setCategory(category: ProductCategory) {
        val newInput = _uiState.value.input.copy(category = category)
        _uiState.value = _uiState.value.copy(input = newInput)
    }

    /** Keeps the product name as typed, and takes away its message: that was about the old name. */
    fun setName(name: String) {
        val newInput = _uiState.value.input.copy(name = name)
        val newErrors = _uiState.value.fieldErrors - ProductField.NAME
        _uiState.value = _uiState.value.copy(input = newInput, fieldErrors = newErrors)
    }

    /** Keeps the price in euros as typed, such as "12,50". */
    fun setOriginalPrice(originalPrice: String) {
        val newInput = _uiState.value.input.copy(originalPrice = originalPrice)
        _uiState.value = _uiState.value.copy(input = newInput)
    }

    /** Keeps the chosen best-before date. */
    fun setBestBeforeAt(bestBeforeAt: LocalDate) {
        val newInput = _uiState.value.input.copy(bestBeforeAt = bestBeforeAt)
        _uiState.value = _uiState.value.copy(input = newInput)
    }

    /** Keeps the number of units as typed. */
    fun setQuantity(quantity: String) {
        val newInput = _uiState.value.input.copy(quantity = quantity)
        _uiState.value = _uiState.value.copy(input = newInput)
    }

    /** Keeps the barcode as typed; empty for a product without one. */
    fun setBarcode(barcode: String) {
        val newInput = _uiState.value.input.copy(barcode = barcode)
        _uiState.value = _uiState.value.copy(input = newInput)
    }

    /** Adds [allergen] to the chosen allergens when [chosen] is true, and takes it out when it is false. */
    fun setAllergen(allergen: Allergen, chosen: Boolean) {
        val current = _uiState.value.input.allergens
        val newAllergens = if (chosen) current + allergen else current - allergen
        val newInput = _uiState.value.input.copy(allergens = newAllergens)
        _uiState.value = _uiState.value.copy(input = newInput)
    }

    /**
     * Called by the button "Plaatsen". Checks the form and puts a message at each field that is wrong. The check waits
     * for the button, so no message comes up while the supplier is still typing (decision Eva, 29 Dec).
     */
    fun place() {
        // A new map each time, so a message of the previous check goes away once its field is right.
        val errors = mutableMapOf<ProductField, StringResource>()

        val nameError = checkName(_uiState.value.input.name)
        if (nameError != null) errors[ProductField.NAME] = nameError

        _uiState.value = _uiState.value.copy(fieldErrors = errors)
    }

    // The message for the name, or null when it is right. The limits are the ones of the server (ProductRules in core).
    private fun checkName(name: String): StringResource? = when {
        name.isBlank() -> Res.string.add_product_name_required
        name.length > MAX_TEXT_LENGTH -> Res.string.add_product_name_too_long
        else -> null
    }
}
