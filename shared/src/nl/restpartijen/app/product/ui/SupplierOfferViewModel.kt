package nl.restpartijen.app.product.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import nl.restpartijen.app.core.error.ErrorMessage
import nl.restpartijen.app.core.error.canRetry
import nl.restpartijen.app.core.error.toErrorMessage
import nl.restpartijen.app.core.network.ApiError
import nl.restpartijen.app.core.network.ApiResult
import nl.restpartijen.app.core.route.LoginRetry
import nl.restpartijen.app.core.session.SessionStore
import nl.restpartijen.app.product.data.ProductRepository
import shared.generated.resources.Res
import shared.generated.resources.error_forbidden

/**
 * Holds the state of the list of My offer (US-03, FTD §5.2) and loads the offer of the logged-in supplier once on
 * creation; [load] tries again, for example after a network error. Which state the screen gets for each answer is
 * decided here, not in the screen (FTD §8.2). The supplier comes from the session (K-A4), never from the screen.
 */
class SupplierOfferViewModel(
    private val repository: ProductRepository,
    private val sessionStore: SessionStore,
) : ViewModel() {
    private val _uiState = MutableStateFlow<SupplierOfferUiState>(SupplierOfferUiState.Loading)
    val uiState: StateFlow<SupplierOfferUiState> = _uiState.asStateFlow()

    private val loginRetry = LoginRetry(sessionStore, viewModelScope)
    val loginRequired: StateFlow<Boolean> = loginRetry.loginRequired

    // The screen shows the offer as soon as it opens, without having to start the loading itself.
    init {
        load()
    }

    /**
     * Fetches the offer again and moves [uiState] through Loading to ShowOffer or Error. Called once by init and by
     * the screen for "Opnieuw". An error of the API or the network becomes an Error state, never an exception (A-22).
     */
    fun load() {
        // viewModelScope stops the loading when the ViewModel is cleared, so a closed screen gets no late answer.
        viewModelScope.launch { loadNow() }
    }

    // A suspend function, so LoginRetry can run it as its action and see a second 401 inside it.
    private suspend fun loadNow() {
        // First, so a retry after an error shows Loading straight away instead of the old error.
        _uiState.value = SupplierOfferUiState.Loading
        val session = sessionStore.session.first()
        if (session == null) {
            // Step 1 of K-A3 (O-19): without a session there is no supplierId (K-A4); after the login, load again.
            loginRetry.require { loadNow() }
            return
        }
        // An admin also sees the tab, but has no offer; logging in again does not help (decision Eva, 13 Dec).
        val supplierId = session.supplierId
        if (supplierId == null) {
            _uiState.value = SupplierOfferUiState.Error(ErrorMessage(Res.string.error_forbidden), canRetry = false)
            return
        }
        val result = repository.getSupplierProducts(supplierId)
        // Step 1 of K-A3: an expired token; after the login, load again. False means this already was the retry, so
        // the 401 shows as an error below instead of asking again.
        if (result is ApiResult.Failure && (result.error as? ApiError.Http)?.status == 401) {
            if (loginRetry.require { loadNow() }) return
        }
        // when is an expression: each branch gives the next state, so no answer can be left without one.
        _uiState.value = when (result) {
            is ApiResult.Success -> SupplierOfferUiState.ShowOffer(result.data)

            is ApiResult.Failure -> SupplierOfferUiState.Error(
                result.error.toErrorMessage(),
                result.error.canRetry(),
            )
        }
    }

    fun loginHandled() = loginRetry.loginHandled()

    fun onShown() = loginRetry.onShown()
}
