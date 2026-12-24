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
     * still influence, plus the status and the current price; not the id (decision Eva, 19 Dec).
     *
     * A failed delete has no message here: it goes to [Error], like a failed fetch, so every error of this screen is
     * shown and retried in one way (decision Eva, 19 Dec). A 401 is the exception: it asks for the login instead.
     *
     * @property product the product as the repository gave it
     * @property canChange whether Delete and Change are on. Only a LISTED product can be deleted or changed (#161,
     *   FTD v3 §5.3); the ViewModel decides, so a test can check it without Compose
     * @property deleting true while a delete is running, so the button is off and no second request goes out
     */
    data class ShowProduct(val product: SupplierProductDetail, val canChange: Boolean, val deleting: Boolean) :
        SupplierProductDetailUiState

    /**
     * Fetching or deleting the product failed: it was deleted in the meantime (404), it is no longer LISTED (409), or
     * the API or the network failed. The content is gone. Same shape as on My offer: [message] comes from
     * toErrorMessage() (FTD §11.2), and [canRetry] is true when trying again can help. Retry then fetches the product
     * again, after which a delete can be tried once more (decision Eva, 19 Dec). After a 404 or 409 there is no Retry;
     * the ViewModel refreshes My offer instead, so the supplier sees there what changed.
     */
    data class Error(val message: ErrorMessage, val canRetry: Boolean) : SupplierProductDetailUiState

    /**
     * The product was deleted. An event of the ViewModel becomes a state (Android Developers, UI events, "Handle
     * ViewModel events"); the screen reacts by going back to My offer.
     */
    data object Deleted : SupplierProductDetailUiState
}
