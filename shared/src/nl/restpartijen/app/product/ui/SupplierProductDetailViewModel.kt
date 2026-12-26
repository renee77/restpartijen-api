package nl.restpartijen.app.product.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import nl.restpartijen.app.core.error.canRetry
import nl.restpartijen.app.core.error.toErrorMessage
import nl.restpartijen.app.core.network.ApiError
import nl.restpartijen.app.core.network.ApiResult
import nl.restpartijen.app.core.route.LoginRetry
import nl.restpartijen.app.core.session.SessionStore
import nl.restpartijen.app.product.data.ProductRepository
import nl.restpartijen.core.ProductStatus

/**
 * Holds the state of the detail screen of My offer (US-03, #161, FTD §5.2): fetches the product with [productId] once
 * the screen first watches [uiState], and decides whether Delete and Change are on. Which state the screen gets for
 * each answer is decided here, not in the screen (FTD §8.2). The route gives only the productId (K-A1), so the
 * ViewModel fetches the product itself.
 */
class SupplierProductDetailViewModel(
    private val repository: ProductRepository,
    private val sessionStore: SessionStore,
    private val productId: Long,
) : ViewModel() {
    // Every result lands here: the fetch, the delete and what LoginRetry decides. Private, so only this ViewModel
    // changes the state; the screen gets a read-only view of it.
    private val _uiState = MutableStateFlow<SupplierProductDetailUiState>(SupplierProductDetailUiState.Loading)

    // Handles a 401 on delete (K-A3, FTD §8.5). Above loginRequired, because
    // properties are created from top to bottom and loginRequired reads loginRetry while the ViewModel is created.
    private val loginRetry = LoginRetry(sessionStore, viewModelScope)

    /**
     * True while the screen has to open the login, after a 401 on delete (step 2 of K-A3, FTD §8.5). A StateFlow of its
     * own, not a field of the UiState: LoginRetry owns the value, and it must not get lost in Loading or Error
     * (decision Eva, 19 Dec).
     */
    val loginRequired: StateFlow<Boolean> = loginRetry.loginRequired

    /**
     * The state of the detail screen. Starts when the screen first collects it, not in init: Android Developers advises
     * against async work in init ("State production", Android Developers). Every result goes to _uiState.
     */
    val uiState: StateFlow<SupplierProductDetailUiState> = _uiState
        // Fetches the product as soon as the screen starts watching. load() launches the fetch, so onStart is done at
        // once and the screen gets each state as it comes.
        .onStart { load() }
        // Lazily, not WhileSubscribed: the state keeps running while the login screen covers this one, so coming back
        // does not fetch again and cannot turn a finished delete into a 404 (decision Eva, 19 Dec).
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Lazily,
            initialValue = SupplierProductDetailUiState.Loading,
        )

    /**
     * Fetches the product and moves [uiState] through Loading to ShowProduct or Error. Called once when the screen
     * starts watching, and by the screen for "Opnieuw". An error of the API or the network becomes an Error state,
     * never an exception (A-22). GET /products/{id} is public, so fetching gives no 401 and needs no LoginRetry.
     */
    fun load() {
        // viewModelScope stops the fetch when the ViewModel is cleared, so a closed screen gets no late answer.
        viewModelScope.launch {
            // First, so a retry after an error shows Loading straight away instead of the old error.
            _uiState.value = SupplierProductDetailUiState.Loading
            val result = repository.getProduct(productId)
            // when is an expression: each branch gives the next state, so no answer can be left without one.
            _uiState.value = when (result) {
                is ApiResult.Success -> SupplierProductDetailUiState.ShowProduct(
                    product = result.data,
                    // Only a LISTED product can be deleted or changed (#161, FTD v3 §5.3).
                    canChange = result.data.status == ProductStatus.LISTED,
                    deleting = false,
                )

                is ApiResult.Failure -> SupplierProductDetailUiState.Error(
                    result.error.toErrorMessage(),
                    result.error.canRetry(),
                )
            }

            // My offer may still show this product as available: it changed or went away after the list was loaded.
            val changed = when (result) {
                is ApiResult.Success -> result.data.status != ProductStatus.LISTED
                is ApiResult.Failure -> result.error.saysTheProductChanged()
            }
            if (changed) refreshOffer()
        }
    }

    /**
     * Deletes the product (US-03, FTD v3 §5.3) and moves [uiState] to Deleted, after which the screen goes back to My
     * offer. Called by the screen for Delete. Does nothing for a product that is not LISTED or while a delete runs,
     * so a second tap sends no second DELETE. A failed delete becomes an Error state, like a failed fetch (decision
     * Eva, 19 Dec); a 401 asks for the login instead and deletes after it (K-A3).
     */
    fun delete() {
        // Checked here and not in deleteNow(): after a login, LoginRetry runs that one while deleting is still true.
        val shown = _uiState.value as? SupplierProductDetailUiState.ShowProduct ?: return
        if (!shown.canChange || shown.deleting) return
        viewModelScope.launch { deleteNow() }
    }

    // A suspend function, so LoginRetry can run it as its action and see a second 401 inside it.
    private suspend fun deleteNow() {
        // Only a shown product can be deleted: in any other state the screen has no Delete button. After a login,
        // LoginRetry runs this again while the state is still ShowProduct with deleting = true.
        val shown = _uiState.value as? SupplierProductDetailUiState.ShowProduct ?: return
        // Turns the buttons off while the request runs.
        _uiState.value = shown.copy(deleting = true)

        val result = repository.deleteProduct(productId)

        // An expired token: LoginRetry asks for the login and runs deleteNow() again afterwards (K-A3, FTD §8.5).
        // False means this already was the retry, so the 401 shows as an error below instead of asking again.
        if (result is ApiResult.Failure && (result.error as? ApiError.Http)?.status == 401) {
            if (loginRetry.require { deleteNow() }) return
        }

        // when is an expression: each branch gives the next state, so no answer can be left without one.
        _uiState.value = when (result) {
            is ApiResult.Success -> SupplierProductDetailUiState.Deleted

            is ApiResult.Failure -> SupplierProductDetailUiState.Error(
                result.error.toErrorMessage(),
                result.error.canRetry(),
            )
        }

        if (result is ApiResult.Failure && result.error.saysTheProductChanged()) refreshOffer()
    }

    // My offer reads the same source, so its list changes along (FTD §11.2: after a 409, refresh the data). The result
    // is not used: when this fails too, the old list stays and the message on this screen is still right.
    private suspend fun refreshOffer() {
        val supplierId = sessionStore.session.first()?.supplierId ?: return
        repository.refreshSupplierProducts(supplierId)
    }

    // 404: deleted in the meantime. 409: no longer LISTED.
    private fun ApiError.saysTheProductChanged() = this is ApiError.Http && (status == 404 || status == 409)

    /** Called by the screen once it has opened the login, so [loginRequired] is false again (step 2 of K-A3, §8.5). */
    fun loginHandled() = loginRetry.loginHandled()

    /**
     * Called by the screen each time it is shown (step 4 of K-A3, FTD §8.5): back from the login without logging in,
     * the waiting delete must be dropped and Delete must be on again.
     */
    fun onShown() {
        viewModelScope.launch {
            if (loginRetry.onShown()) {
                val shown = _uiState.value as? SupplierProductDetailUiState.ShowProduct ?: return@launch
                _uiState.value = shown.copy(deleting = false)
            }
        }
    }
}
