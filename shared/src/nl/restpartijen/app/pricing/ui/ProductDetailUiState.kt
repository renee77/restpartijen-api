package nl.restpartijen.app.pricing.ui

import nl.restpartijen.app.core.error.ErrorMessage
import nl.restpartijen.app.core.model.Reservation

/** What the product detail screen shows: always exactly one of these, so the screen cannot show contradicting states. */
sealed interface ProductDetailUiState {
    data object Loading : ProductDetailUiState

    /** A product with all three prices, as the API gives them; the prices are whole cents. */
    data class Available(
        val name: String,
        val originalPriceCents: Long,
        val discountPercentage: Int,
        val currentPriceCents: Long,
        val pickupFrom: String,
        val pickupUntil: String,
        val canReserve: Boolean = true,
        val reservation: Reservation? = null,
        val reserveError: ErrorMessage? = null,
        val isReserving: Boolean = false,
    ) : ProductDetailUiState

    /** An expired product: the API sends no discount and no current price for it (FTD v3 B-18). */
    data class Expired(val name: String, val reserveError: ErrorMessage? = null) : ProductDetailUiState

    /** [canRetry] is true when trying again can help: after a network error and a 5xx (FTD §11.2). */
    data class Error(val message: ErrorMessage, val canRetry: Boolean) : ProductDetailUiState
}
