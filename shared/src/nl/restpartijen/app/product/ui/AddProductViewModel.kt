package nl.restpartijen.app.product.ui

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.datetime.LocalDate
import kotlinx.datetime.toLocalDateTime
import nl.restpartijen.app.core.ui.AMSTERDAM_TIME_ZONE
import nl.restpartijen.core.Allergen
import nl.restpartijen.core.ProductCategory
import nl.restpartijen.core.product.MAX_TEXT_LENGTH
import nl.restpartijen.core.product.isValidBarcode
import org.jetbrains.compose.resources.StringResource
import shared.generated.resources.Res
import shared.generated.resources.add_product_barcode_invalid
import shared.generated.resources.add_product_category_required
import shared.generated.resources.add_product_date_passed
import shared.generated.resources.add_product_date_required
import shared.generated.resources.add_product_name_required
import shared.generated.resources.add_product_name_too_long
import shared.generated.resources.add_product_price_invalid
import shared.generated.resources.add_product_quantity_invalid
import kotlin.time.Clock

// Whole euros, with at most two decimals after a comma or a dot. "1.250" is refused, because it can mean 1250 euros or
// 1.25 (decision Eva, 29 Dec).
private val PRICE = Regex("[0-9]+([.,][0-9]{1,2})?")

/**
 * Holds the state of the form Partij toevoegen (US-01, #158, FTD §5.1). The input is kept here and not in the screen,
 * because the barcode lookup fills in fields too (US-02). The set functions only keep what is filled in, also when it
 * is wrong: the supplier may still be typing.
 *
 * @param clock tells which day it is today, for the best-before date; a test gives a clock that stands still
 */
class AddProductViewModel(private val clock: Clock = Clock.System) : ViewModel() {
    // Every change of the form lands here. Private, so only this ViewModel changes the state; the screen gets a
    // read-only view of it.
    private val _uiState = MutableStateFlow(AddProductUiState())

    /** The state of the form. Starts as the empty form, because there is nothing to fetch. */
    val uiState: StateFlow<AddProductUiState> = _uiState.asStateFlow()

    /** Keeps the chosen product kind. */
    fun setCategory(category: ProductCategory) =
        changeField(ProductField.CATEGORY, _uiState.value.input.copy(category = category))

    /** Keeps the product name as typed. */
    fun setName(name: String) = changeField(ProductField.NAME, _uiState.value.input.copy(name = name))

    /** Keeps the price in euros as typed, such as "12,50". */
    fun setOriginalPrice(originalPrice: String) =
        changeField(ProductField.ORIGINAL_PRICE, _uiState.value.input.copy(originalPrice = originalPrice))

    /** Keeps the chosen best-before date. */
    fun setBestBeforeAt(bestBeforeAt: LocalDate) =
        changeField(ProductField.BEST_BEFORE_AT, _uiState.value.input.copy(bestBeforeAt = bestBeforeAt))

    /** Keeps the number of units as typed. */
    fun setQuantity(quantity: String) =
        changeField(ProductField.QUANTITY, _uiState.value.input.copy(quantity = quantity))

    /** Keeps the barcode as typed; empty for a product without one. */
    fun setBarcode(barcode: String) = changeField(ProductField.BARCODE, _uiState.value.input.copy(barcode = barcode))

    /** Adds [allergen] to the chosen allergens when [chosen] is true, and takes it out when it is false. */
    fun setAllergen(allergen: Allergen, chosen: Boolean) {
        val current = _uiState.value.input.allergens
        val newAllergens = if (chosen) current + allergen else current - allergen
        changeField(field = null, newInput = _uiState.value.input.copy(allergens = newAllergens))
    }

    // Keeps [newInput] and takes away the message of [field], because that was about the old input. The messages of the
    // other fields stay. [field] is null for the allergens, which cannot be wrong and so have no message.
    private fun changeField(field: ProductField?, newInput: ProductInput) {
        val oldErrors = _uiState.value.fieldErrors
        val newErrors = if (field == null) oldErrors else oldErrors - field
        _uiState.value = _uiState.value.copy(input = newInput, fieldErrors = newErrors)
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

        val quantityError = checkQuantity(_uiState.value.input.quantity)
        if (quantityError != null) errors[ProductField.QUANTITY] = quantityError

        val priceError = checkPrice(_uiState.value.input.originalPrice)
        if (priceError != null) errors[ProductField.ORIGINAL_PRICE] = priceError

        val dateError = checkBestBeforeAt(_uiState.value.input.bestBeforeAt)
        if (dateError != null) errors[ProductField.BEST_BEFORE_AT] = dateError

        val barcodeError = checkBarcode(_uiState.value.input.barcode)
        if (barcodeError != null) errors[ProductField.BARCODE] = barcodeError

        val categoryError = checkCategory(_uiState.value.input.category)
        if (categoryError != null) errors[ProductField.CATEGORY] = categoryError

        _uiState.value = _uiState.value.copy(fieldErrors = errors)
    }

    // The message for the name, or null when it is right. The limits are the ones of the server (ProductRules in core).
    private fun checkName(name: String): StringResource? = when {
        name.isBlank() -> Res.string.add_product_name_required
        name.length > MAX_TEXT_LENGTH -> Res.string.add_product_name_too_long
        else -> null
    }

    // The message for the number of units, or null when it is right. The server refuses less than 1 too (422).
    private fun checkQuantity(quantity: String): StringResource? {
        val number = quantity.toIntOrNull()
        return if (number == null || number < 1) Res.string.add_product_quantity_invalid else null
    }

    // The message for the price, or null when it is right.
    private fun checkPrice(price: String): StringResource? =
        if (PRICE.matches(price)) null else Res.string.add_product_price_invalid

    // The message for the date, or null when it is right. Today is right: a product is good for the whole day on its
    // label. Today is the date in Amsterdam, as on the server, also on a phone set to another time zone.
    private fun checkBestBeforeAt(bestBeforeAt: LocalDate?): StringResource? {
        val today = clock.now().toLocalDateTime(AMSTERDAM_TIME_ZONE).date
        return when {
            bestBeforeAt == null -> Res.string.add_product_date_required
            bestBeforeAt < today -> Res.string.add_product_date_passed
            else -> null
        }
    }

    // The message for the barcode, or null when it is right. Empty is right: not every product has a barcode.
    private fun checkBarcode(barcode: String): StringResource? =
        if (barcode.isEmpty() || isValidBarcode(barcode)) null else Res.string.add_product_barcode_invalid

    // The message for the product kind, or null when one is chosen.
    private fun checkCategory(category: ProductCategory?): StringResource? =
        if (category == null) Res.string.add_product_category_required else null
}
