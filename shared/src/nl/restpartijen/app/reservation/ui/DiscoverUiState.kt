package nl.restpartijen.app.reservation.ui

import nl.restpartijen.app.core.error.ErrorMessage
import nl.restpartijen.app.reservation.data.Coordinates
import nl.restpartijen.app.reservation.data.FoundProduct
import nl.restpartijen.app.reservation.data.SearchFilter

/**
 * What Discover shows (US-04, FTD §5.3): the filters and, below them, the results. The filters are always there, also
 * while loading or after an error, so the user can always change them.
 *
 * @property userLocation where the user is, or null when that is not known: then no distances show. Next to the results
 * and not in them, because the list and the position arrive independently.
 * @property showMap whether the map shows instead of the list
 * @property selectedSupplierId the supplier whose products show in the panel on the map, or null for no panel
 * @property refreshFailed whether the last refresh failed while [results] stayed, so they may be out of date. The screen reports
 * it once and then calls refreshFailureShown() on the ViewModel
 */
data class DiscoverUiState(
    val filter: SearchFilter = SearchFilter(),
    val results: SearchResults = SearchResults.Loading,
    val userLocation: Coordinates? = null,
    val showMap: Boolean = false,
    val selectedSupplierId: Long? = null,
    val refreshFailed: Boolean = false,
) {
    /** The suppliers in the result, for the map; empty while there is no result. */
    val markers: List<SupplierMarker>
        get() = (results as? SearchResults.Found)?.products.orEmpty().toSupplierMarkers()

    /** The chosen supplier, or null when none is chosen or the result does not have it. */
    val selectedSupplier: SupplierMarker?
        get() = markers.find { it.id == selectedSupplierId }
}

/** The part below the filters: always exactly one of these, so a list and an error never show together. */
sealed interface SearchResults {
    /** The products are being fetched, and there is no list yet that fits the filters. */
    data object Loading : SearchResults

    /** The products that match the filters, in the order of the API. An empty list is no error: nothing matches. */
    data class Found(val products: List<FoundProduct>) : SearchResults

    /**
     * The products could not be fetched. [message] comes from toErrorMessage(), never from the server (FTD §11.2).
     * [canRetry] is true when trying again can help: after a network error or a 5xx.
     */
    data class Error(val message: ErrorMessage, val canRetry: Boolean) : SearchResults
}
