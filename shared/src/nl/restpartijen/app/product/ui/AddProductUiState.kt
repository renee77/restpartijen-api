package nl.restpartijen.app.product.ui

import kotlinx.datetime.LocalDate
import nl.restpartijen.app.core.error.ErrorMessage
import nl.restpartijen.core.Allergen
import nl.restpartijen.core.ProductCategory
import org.jetbrains.compose.resources.StringResource

/**
 * What the screen Partij toevoegen shows (US-01, #158, FTD §5.1). One data class and not a sealed interface as on the
 * other screens: the form, with everything filled in, stays visible while it is sent and after an error.
 *
 * @property input what is filled in so far
 * @property fieldErrors the message per field that is not right; a field without a message has no entry
 * @property lookingUp true while the barcode is being looked up (US-02)
 * @property sending true while the product is being sent, so the button is off and no second request goes out
 * @property error a message that is not about one field, such as no network; null when there is none
 * @property placed true once the API has stored the product; the screen reacts by going back to My offer
 */
data class AddProductUiState(
    val input: ProductInput = ProductInput(),
    val fieldErrors: Map<ProductField, StringResource> = emptyMap(),
    val lookingUp: Boolean = false,
    val sending: Boolean = false,
    val error: ErrorMessage? = null,
    val placed: Boolean = false,
)

/**
 * What the supplier has filled in so far on the screen Partij toevoegen (US-01, #158, FTD §5.1). The default values are
 * the empty form. Kept apart from NewProduct, which only exists once every field is valid: here a field may still be
 * empty or half typed.
 *
 * @property category the chosen product kind, or null as long as none is chosen
 * @property originalPrice the price in euros as typed; text, because "12," is no number yet
 * @property bestBeforeAt the chosen best-before date, or null as long as none is chosen
 * @property quantity the number of units as typed; text for the same reason as [originalPrice]
 * @property barcode the barcode as typed; empty for a product without one
 * @property allergens the chosen allergens; empty when none are given
 */
data class ProductInput(
    val category: ProductCategory? = null,
    val name: String = "",
    val originalPrice: String = "",
    val bestBeforeAt: LocalDate? = null,
    val quantity: String = "",
    val barcode: String = "",
    val allergens: Set<Allergen> = emptySet(),
)

/**
 * The fields of the form that can be wrong, so each can get its own message. No allergens: choosing none is allowed, so
 * nothing can be wrong there.
 */
enum class ProductField { CATEGORY, NAME, ORIGINAL_PRICE, BEST_BEFORE_AT, QUANTITY, BARCODE }
