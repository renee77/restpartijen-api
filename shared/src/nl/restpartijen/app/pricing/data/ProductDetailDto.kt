package nl.restpartijen.app.pricing.data

import kotlinx.serialization.Serializable
import kotlin.math.roundToLong

/**
 * The JSON of GET /products/{id}, exactly as the API sends it (server/src/product/dto/ProductResponse.kt).
 *
 * Kept apart from [ProductDetail], the model the rest of the app uses, so a change in the API stays inside the
 * repository. The field names are the contract with the server: kotlinx.serialization reads each JSON key into the
 * field with the same name. The other keys of the answer, such as the supplier and the pickup window, are left out
 * on purpose: the client ignores unknown keys, and this screen does not show them.
 *
 * @property originalPrice in euros, as the API sends it (FTD v3 B-25)
 * @property discountPercentage null for an expired product, which has no discount (FTD v3 B-18)
 * @property currentPrice in euros; null for an expired product, like [discountPercentage]
 */
@Serializable
data class ProductDetailDto(
    val name: String,
    val originalPrice: Double,
    val discountPercentage: Int? = null,
    val currentPrice: Double? = null,
    val status: ProductStatus,
)

/** Turns the answer of the API into the model the rest of the app uses; the prices go from euros to whole cents. */
fun ProductDetailDto.toProductDetail() = ProductDetail(
    name = name,
    originalPriceCents = originalPrice.toCents(),
    discountPercentage = discountPercentage,
    // A missing price stays missing: the model has the same null as the API, and the ViewModel decides what it means.
    currentPriceCents = currentPrice?.toCents(),
    status = status,
)

/**
 * Euros as the API sends them (a Double) to whole cents, the unit the app calculates and formats in
 * ([nl.restpartijen.app.core.ui.formatPrice] takes cents).
 *
 * It rounds instead of cutting off the decimals. A Double cannot hold every price exactly: 1.15 * 100 is
 * 114.99999999999999, so `toLong()` would give 114 cents and show a price that is one cent too low. The API gets
 * these prices from whole cents, so rounding gives back exactly those cents.
 */
private fun Double.toCents(): Long = (this * 100).roundToLong()
