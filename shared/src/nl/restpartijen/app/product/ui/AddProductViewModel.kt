package nl.restpartijen.app.product.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import kotlinx.datetime.toLocalDateTime
import nl.restpartijen.app.core.error.ErrorMessage
import nl.restpartijen.app.core.error.toErrorMessage
import nl.restpartijen.app.core.network.ApiError
import nl.restpartijen.app.core.network.ApiResult
import nl.restpartijen.app.core.route.LoginRetry
import nl.restpartijen.app.core.session.SessionStore
import nl.restpartijen.app.core.ui.AMSTERDAM_TIME_ZONE
import nl.restpartijen.app.product.data.NewProduct
import nl.restpartijen.app.product.data.ProductLookup
import nl.restpartijen.app.product.data.ProductRepository
import nl.restpartijen.core.Allergen
import nl.restpartijen.core.ProductCategory
import nl.restpartijen.core.product.isValidBarcode
import org.jetbrains.compose.resources.StringResource
import shared.generated.resources.Res
import shared.generated.resources.add_product_date_too_far
import shared.generated.resources.add_product_lookup_barcode_invalid
import shared.generated.resources.add_product_lookup_failed
import shared.generated.resources.add_product_lookup_not_found
import shared.generated.resources.add_product_not_open
import shared.generated.resources.error_login_required
import kotlin.time.Clock

/**
 * Holds the state of the form Partij toevoegen (US-01, #158, FTD §5.1). The input is kept here and not in the screen,
 * because the barcode lookup fills in fields too (US-02). The set functions only keep what is filled in, also when it
 * is wrong: the supplier may still be typing.
 *
 * @param productRepository looks up a barcode at the API and places the product
 * @param sessionStore tells whether the supplier is logged in
 * @param clock tells which day it is today, for the best-before date; a test gives a clock that stands still
 */
class AddProductViewModel(
    private val productRepository: ProductRepository,
    private val sessionStore: SessionStore,
    private val clock: Clock = Clock.System,
) : ViewModel() {
    // Every change of the form lands here. Private, so only this ViewModel changes the state; the screen gets a
    // read-only view of it.
    private val _uiState = MutableStateFlow(AddProductUiState())

    /** The state of the form. Starts as the empty form, because there is nothing to fetch. */
    val uiState: StateFlow<AddProductUiState> = _uiState.asStateFlow()

    // Remembers the lookup or the product to place after a 401, until the supplier has logged in (K-A3, FTD §8.5).
    // Above loginRequired, because properties are created from top to bottom and loginRequired reads it.
    private val loginRetry = LoginRetry(sessionStore, viewModelScope)

    /**
     * True while the screen has to open the login (step 2 of K-A3, FTD §8.5). Not a field of the UiState, because
     * LoginRetry owns the value.
     */
    val loginRequired: StateFlow<Boolean> = loginRetry.loginRequired

    /** Called by the screen once it has opened the login, so [loginRequired] is false again (step 2 of K-A3, §8.5). */
    fun loginHandled() {
        loginRetry.loginHandled()
    }

    /**
     * Called by the screen each time it is shown (step 4 of K-A3, FTD §8.5). Back from the login without logging in,
     * the waiting lookup or product is dropped and a message says that a login is needed: at the barcode for a lookup,
     * and for the whole form after "Plaatsen". The form keeps what is filled in, so the supplier can try again.
     */
    fun onShown() {
        viewModelScope.launch {
            if (loginRetry.onShown()) {
                // The form does one thing at a time, so lookingUp tells which of the two was waiting.
                if (_uiState.value.lookingUp) {
                    _uiState.value = _uiState.value.copy(lookingUp = false)
                    showBarcodeError(Res.string.error_login_required)
                } else {
                    _uiState.value =
                        _uiState.value.copy(sending = false, error = ErrorMessage(Res.string.error_login_required))
                }
            }
        }
    }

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
        // A text field sends its text again when the screen is rebuilt, such as after a rotation. Nothing has changed
        // then, so the message has to stay.
        if (newInput == _uiState.value.input) return

        val oldErrors = _uiState.value.fieldErrors
        val newErrors = if (field == null) oldErrors else oldErrors - field
        _uiState.value = _uiState.value.copy(input = newInput, fieldErrors = newErrors)
    }

    /**
     * Called by the button "Opzoeken" (US-02). Asks the API for the product with the typed barcode and fills in the
     * name and the allergens it gives; the supplier can still change both. Without a name there is a message at the
     * barcode, and the supplier fills in the rest. That message never stops "Plaatsen". A 401 asks for the login and
     * looks up the same barcode after it (K-A3).
     */
    fun lookUp() {
        // One thing at a time: LoginRetry remembers one action, so a second 401 would push the first action out.
        if (_uiState.value.sending || _uiState.value.lookingUp) return

        val barcode = _uiState.value.input.barcode
        // Checked first, because the barcode becomes part of the URL (FTD §10). Not checkProductInput: that allows an
        // empty one, and then there is nothing to look up.
        if (!isValidBarcode(barcode)) {
            showBarcodeError(Res.string.add_product_lookup_barcode_invalid)
            return
        }

        // Takes away the message of the last time too.
        _uiState.value = _uiState.value.copy(
            lookingUp = true,
            fieldErrors = _uiState.value.fieldErrors - ProductField.BARCODE,
        )
        viewModelScope.launch { lookUpNow(barcode) }
    }

    // Only the request and its answer, so LoginRetry can run it again after a login: lookUp() would stop there, because
    // lookingUp is still true.
    private suspend fun lookUpNow(barcode: String) {
        val result = productRepository.lookup(barcode)

        if (result is ApiResult.Failure && (result.error as? ApiError.Http)?.status == 401) {
            if (loginRetry.require { lookUpNow(barcode) }) return
        }

        when (result) {
            is ApiResult.Success -> {
                fillIn(result.data)
                checkLookup(result.data)?.let { showBarcodeError(it) }
            }

            is ApiResult.Failure -> showBarcodeError(toLookupError(result.error))
        }

        _uiState.value = _uiState.value.copy(lookingUp = false)
    }

    // Reads the input only now, after the answer, so what the supplier typed during the lookup is not lost.
    private fun fillIn(lookup: ProductLookup) {
        val input = _uiState.value.input
        val newInput = input.copy(
            // Null when the API knows no usable name; then the typed one stays.
            name = lookup.name ?: input.name,
            // Added, not replaced: an allergen never disappears without the supplier seeing it (decision Eva, 31 Dec).
            allergens = input.allergens + lookup.allergens,
        )
        // Without a new name the message at the name is still right, so it stays.
        val changedField = if (lookup.name == null) null else ProductField.NAME
        changeField(changedField, newInput)
    }

    // The message for an answer without a name, or null when there is one. manualEntryRequired comes first: then the
    // name is missing because Open Food Facts gave no answer, not because it does not know the product.
    private fun checkLookup(lookup: ProductLookup): StringResource? = when {
        lookup.manualEntryRequired -> Res.string.add_product_lookup_failed
        lookup.name == null -> Res.string.add_product_lookup_not_found
        else -> null
    }

    // 404 is a barcode that Open Food Facts does not know. For everything else, trying again later can help.
    private fun toLookupError(error: ApiError): StringResource =
        if ((error as? ApiError.Http)?.status == 404) {
            Res.string.add_product_lookup_not_found
        } else {
            Res.string.add_product_lookup_failed
        }

    private fun showBarcodeError(message: StringResource) {
        val newErrors = _uiState.value.fieldErrors + (ProductField.BARCODE to message)
        _uiState.value = _uiState.value.copy(fieldErrors = newErrors)
    }

    /**
     * Called by the button "Plaatsen". Checks the form and puts a message at each field that is wrong. The check waits
     * for the button, so no message comes up while the supplier is still typing (decision Eva, 29 Dec).
     *
     * With every field right it sends the product to the API. When that fails, the form keeps what is filled in, so the
     * supplier can try again. A 401 asks for the login and places the same product after it (K-A3).
     */
    fun place() {
        // A second tap can come before the screen has switched the button off. Also waits for a lookup, see lookUp().
        if (_uiState.value.sending || _uiState.value.lookingUp) return

        // The date in Amsterdam, as on the server, also on a phone set to another time zone.
        val today = clock.now().toLocalDateTime(AMSTERDAM_TIME_ZONE).date
        // Replaces all messages, so one of the previous check goes away once its field is right.
        val errors = checkProductInput(_uiState.value.input, today)
        _uiState.value = _uiState.value.copy(fieldErrors = errors)

        if (errors.isNotEmpty()) return

        _uiState.value = _uiState.value.copy(error = null, sending = true)

        val product = _uiState.value.input.toNewProduct()

        viewModelScope.launch {
            placeNow(product)
        }
    }

    // Only the sending, so LoginRetry can run it again after a login: place() would stop there, because sending is
    // still true.
    private suspend fun placeNow(product: NewProduct) {
        val result = productRepository.addProduct(product)

        // False means this already was the retry, so the 401 shows as an error below instead of asking again.
        if (result is ApiResult.Failure && (result.error as? ApiError.Http)?.status == 401) {
            if (loginRetry.require { placeNow(product) }) return
        }

        when (result) {
            is ApiResult.Success -> {
                _uiState.value = _uiState.value.copy(sending = false, placed = true)
            }

            is ApiResult.Failure -> {
                showPlaceError(result.error)
            }
        }
    }

    // The names are the ones of the API. Null for a name that is not a field of the form, such as openingHours.
    private fun toProductField(name: String?): ProductField? = when (name) {
        "category" -> ProductField.CATEGORY
        "bestBeforeAt" -> ProductField.BEST_BEFORE_AT
        "name" -> ProductField.NAME
        "quantity" -> ProductField.QUANTITY
        "originalPrice" -> ProductField.ORIGINAL_PRICE
        "barcode" -> ProductField.BARCODE
        else -> null
    }

    // At the field the server names (FTD §5.1), or for the whole form when it is not a field of the form.
    private fun showPlaceError(error: ApiError) {
        val message = toPlaceError(error)
        val field = toProductField(message.field)

        _uiState.value = if (field != null) {
            _uiState.value.copy(sending = false, fieldErrors = _uiState.value.fieldErrors + (field to message.text))
        } else {
            _uiState.value.copy(sending = false, error = message)
        }
    }

    // Only picks the text; showPlaceError decides where it goes. These two rules only the server can check, so the
    // general text of toErrorMessage() would not tell the supplier what to change.
    private fun toPlaceError(error: ApiError): ErrorMessage {
        val message = error.toErrorMessage()
        return when (message.field) {
            "bestBeforeAt" -> message.copy(text = Res.string.add_product_date_too_far)
            "openingHours" -> message.copy(text = Res.string.add_product_not_open)
            else -> message
        }
    }
}
