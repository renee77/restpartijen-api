package nl.restpartijen.app.reservation.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import nl.restpartijen.app.core.error.canRetry
import nl.restpartijen.app.core.error.toErrorMessage
import nl.restpartijen.app.core.network.ApiResult
import nl.restpartijen.app.reservation.data.LocationProvider
import nl.restpartijen.app.reservation.data.SearchFilter
import nl.restpartijen.app.reservation.data.SearchRepository

/**
 * Holds the filters and the results of Discover (US-04, FTD §5.3). Every search goes to the server, which does the
 * filtering. Nothing is loaded until the screen calls [onShown] (#230: no loading in init).
 */
class DiscoverViewModel(private val repository: SearchRepository, private val locationProvider: LocationProvider) :
    ViewModel() {
    private val _uiState = MutableStateFlow(DiscoverUiState())
    val uiState: StateFlow<DiscoverUiState> = _uiState.asStateFlow()

    // The search that is running, so a new one can stop it.
    private var searchJob: Job? = null

    // Apart from the search, so a filter change does not stop it and the list never waits for it.
    private var locationJob: Job? = null

    /**
     * Called by the screen each time it is shown. Searches again, because the offer may have changed: a product that
     * the user just reserved on Product detail must disappear. A rotation comes here too.
     */
    fun onShown() = load()

    /**
     * Called by the screen when the user gives permission for the location, and with permission each time the screen is
     * shown or the app comes back to it. The user may have moved, so this asks for the position again. Without an answer
     * the last known position stays.
     */
    fun onLocationAllowed() {
        locationJob?.cancel()
        locationJob = viewModelScope.launch {
            val location = locationProvider.currentLocation() ?: return@launch
            _uiState.update { it.copy(userLocation = location) }
        }
    }

    /**
     * Searches with [filter] from now on. The old list goes away at once, because it does not fit the new filter.
     * Does nothing when [filter] is already on: a tap on the current choice must not lose the list.
     */
    fun changeFilter(filter: SearchFilter) {
        if (filter == _uiState.value.filter) return

        _uiState.update { it.copy(filter = filter, results = SearchResults.Loading) }
        load()
    }

    /** Switches between the list and the map. Both show the same result, so this does not search again. */
    fun changeView(showMap: Boolean) = _uiState.update { it.copy(showMap = showMap) }

    /** Opens the panel with the products of this supplier on the map; null closes it. */
    fun selectSupplier(supplierId: Long?) = _uiState.update { it.copy(selectedSupplierId = supplierId) }

    /** Called by the screen once the user has been told that the refresh failed. */
    fun refreshFailureShown() = _uiState.update { it.copy(refreshFailed = false) }

    /**
     * Searches with the current filters; also for "Opnieuw". A list that is on the screen fits those filters, so it
     * stays until the new one is there, and also when the search fails: a rotation without network must not lose the
     * loaded list (FTD §5.8). The state then says that the refresh failed, because the list may be out of date. Without a
     * list the screen shows Loading, and the error if it fails.
     */
    fun load() {
        // Stops the previous search, so a late answer to an old filter cannot replace the newer list.
        searchJob?.cancel()
        _uiState.update {
            val results = if (it.results is SearchResults.Found) it.results else SearchResults.Loading
            it.copy(results = results, refreshFailed = false)
        }
        searchJob = viewModelScope.launch {
            when (val result = repository.search(_uiState.value.filter)) {
                is ApiResult.Success -> _uiState.update {
                    val found = it.copy(results = SearchResults.Found(result.data))
                    // Forgets a supplier that is gone, so its panel does not open by itself when it comes back later.
                    found.copy(selectedSupplierId = found.selectedSupplier?.id)
                }

                is ApiResult.Failure -> _uiState.update {
                    if (it.results is SearchResults.Found) {
                        it.copy(refreshFailed = true)
                    } else {
                        it.copy(
                            results = SearchResults.Error(result.error.toErrorMessage(), result.error.canRetry()),
                        )
                    }
                }
            }
        }
    }
}
