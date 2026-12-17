package nl.restpartijen.app.product.ui

import nl.restpartijen.app.core.error.ErrorMessage
import nl.restpartijen.app.product.data.SupplierProduct

/**
 * What the list of My offer shows (US-03, FTD §5.2): always exactly one of these, so the screen cannot show a list
 * and an error at the same time. The ViewModel decides which one; the screen only draws it.
 */
sealed interface SupplierOfferUiState {
    /** The offer is being fetched; there is nothing to show yet. */
    data object Loading : SupplierOfferUiState

    /**
     * The offer of the logged-in supplier, in the order of the API: only LISTED and RESERVED products. An empty
     * [products] is no error: the supplier has nothing on offer, and the screen says so.
     */
    data class ShowOffer(val products: List<SupplierProduct>) : SupplierOfferUiState

    /**
     * The offer could not be fetched or cannot be shown. [message] comes from toErrorMessage(), the one place that
     * picks the text for an answer of the API (FTD §11.2); the server's own message is never shown. Two states without
     * an answer pick their text in the ViewModel: error_forbidden for a session without supplier, and
     * error_login_required after coming back from the login without logging in. [canRetry] is true when trying again
     * can help: after a network error, a 5xx, and to open the login again.
     */
    data class Error(val message: ErrorMessage, val canRetry: Boolean) : SupplierOfferUiState
}
