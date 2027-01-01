package nl.restpartijen.app.product.ui

import kotlinx.datetime.LocalDate
import nl.restpartijen.app.product.data.NewProduct
import nl.restpartijen.core.ProductCategory
import nl.restpartijen.core.eurosToCents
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

// Whole euros, with at most two decimals after a comma or a dot. "1.250" is refused, because it can mean 1250 euros or
// 1.25 (decision Eva, 29 Dec).
private val PRICE = Regex("[0-9]+([.,][0-9]{1,2})?")

/** Turns the price as typed into whole cents, for NewProduct (FTD §11.1). Only for a price that [PRICE] allows. */
internal fun priceToCents(price: String): Long {
    return eurosToCents(price.replace(',', '.').toDouble())
}

/**
 * Turns the form into the product to place, once every field is right. An empty barcode becomes null, because the API
 * refuses "".
 *
 * @throws IllegalStateException when the product kind or the date is missing; [checkProductInput] finds both first, so
 *   that is a programming error
 */
internal fun ProductInput.toNewProduct(): NewProduct = NewProduct(
    category = checkNotNull(category),
    name = name,
    originalPriceCents = priceToCents(originalPrice),
    barcode = barcode.ifEmpty { null },
    allergens = allergens,
    bestBeforeAt = checkNotNull(bestBeforeAt),
    quantity = quantity.toInt(),
)

/**
 * Checks every field of the form Partij toevoegen (US-01, #158) and gives a message for each one that is wrong, so the
 * supplier sees them all at once. An empty map means that the form can be sent. The server checks everything again and
 * also has rules that only it can check, such as the opening hours.
 *
 * @param today the date in Amsterdam; a best-before date before it has passed
 */
internal fun checkProductInput(input: ProductInput, today: LocalDate): Map<ProductField, StringResource> = buildMap {
    checkName(input.name)?.let { put(ProductField.NAME, it) }
    checkQuantity(input.quantity)?.let { put(ProductField.QUANTITY, it) }
    checkPrice(input.originalPrice)?.let { put(ProductField.ORIGINAL_PRICE, it) }
    checkBestBeforeAt(input.bestBeforeAt, today)?.let { put(ProductField.BEST_BEFORE_AT, it) }
    checkBarcode(input.barcode)?.let { put(ProductField.BARCODE, it) }
    checkCategory(input.category)?.let { put(ProductField.CATEGORY, it) }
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

// The message for the date, or null when it is right. Today is right: a product is good for the whole day on its label.
private fun checkBestBeforeAt(bestBeforeAt: LocalDate?, today: LocalDate): StringResource? = when {
    bestBeforeAt == null -> Res.string.add_product_date_required
    bestBeforeAt < today -> Res.string.add_product_date_passed
    else -> null
}

// The message for the barcode, or null when it is right. Empty is right: not every product has a barcode.
private fun checkBarcode(barcode: String): StringResource? =
    if (barcode.isEmpty() || isValidBarcode(barcode)) null else Res.string.add_product_barcode_invalid

// The message for the product kind, or null when one is chosen.
private fun checkCategory(category: ProductCategory?): StringResource? =
    if (category == null) Res.string.add_product_category_required else null
