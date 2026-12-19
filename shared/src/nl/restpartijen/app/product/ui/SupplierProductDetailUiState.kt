package nl.restpartijen.app.product.ui

import nl.restpartijen.app.core.error.ErrorMessage
import nl.restpartijen.app.product.data.SupplierProductDetail

/**
 * What the detail screen of My offer shows (US-03, #161, FTD §5.2): always exactly one of these. The ViewModel decides
 * which one; the screen only draws it.
 */
sealed interface SupplierProductDetailUiState {
    /** The screen has only the productId of its route and is fetching the product; there is nothing to show yet. */
    data object Loading : SupplierProductDetailUiState

    /**
     * The product is there. The screen picks which fields of [product] it shows: what the supplier entered and can
     * still influence, plus the status and the current price; not the id, the category or the pickup window
     * (decision Eva, 19 Dec).
     *
     * A failed delete has no message here: it goes to [Error], like a failed fetch, so every error of this screen is
     * shown and retried in one way (decision Eva, 19 Dec). A 401 is the exception: it asks for the login instead.
     *
     * @property product the product as the repository gave it
     * @property canChange whether Delete and Change are on. Only a LISTED product can be deleted or changed (#161,
     *   FTD v3 §5.3); the ViewModel decides, so a test can check it without Compose
     * @property deleting true while a delete is running, so the button is off and no second request goes out
     * @property loginRequired true after a 401 on delete: the screen opens the login, and the delete goes on after
     *   logging in (A-27, K-A3)
     */
    data class ShowProduct(
        val product: SupplierProductDetail,
        val canChange: Boolean,
        val deleting: Boolean,
        val loginRequired: Boolean,
    ) : SupplierProductDetailUiState

    /**
     * Fetching or deleting the product failed: it was deleted in the meantime (404), it is no longer LISTED (409), or
     * the API or the network failed. The content is gone; Retry fetches the product again, after which a delete can
     * be tried once more (decision Eva, 19 Dec). Same shape as on My offer: [message] comes from toErrorMessage()
     * (FTD §11.2), and [canRetry] is true when trying again can help.
     */
    data class Error(val message: ErrorMessage, val canRetry: Boolean) : SupplierProductDetailUiState

    /**
     * The product was deleted. An event of the ViewModel becomes a state (Android Developers, UI events, "Handle
     * ViewModel events"); the screen reacts by going back to My offer.
     */
    data object Deleted : SupplierProductDetailUiState
}
