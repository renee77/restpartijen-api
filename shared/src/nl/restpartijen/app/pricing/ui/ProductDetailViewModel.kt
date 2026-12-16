package nl.restpartijen.app.pricing.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import nl.restpartijen.app.core.error.ErrorMessage
import nl.restpartijen.app.core.error.toErrorMessage
import nl.restpartijen.app.core.model.Reservation
import nl.restpartijen.app.core.network.ApiError
import nl.restpartijen.app.core.network.ApiResult
import nl.restpartijen.app.core.reservation.ReservationRepository
import nl.restpartijen.app.core.route.LoginRetry
import nl.restpartijen.app.core.session.SessionStore
import nl.restpartijen.app.pricing.data.ProductDetail
import nl.restpartijen.app.pricing.data.ProductDetailRepository
import nl.restpartijen.core.ProductStatus
import shared.generated.resources.Res
import shared.generated.resources.common_error

/**
 * Loads the product of the route once on creation (K-A1: the screen loads it itself, so the price is the current
 * one); [load] tries again, for example after a network error. Which state the screen gets for each answer is
 * decided here, not in the screen (US-07, FTD §11.2). [reserve] reserves the product (US-05); a 401 goes through
 * [LoginRetry] (K-A3).
 */
class ProductDetailViewModel(
    private val productId: Long,
    private val repository: ProductDetailRepository,
    private val reservationRepository: ReservationRepository,
    sessionStore: SessionStore,
) : ViewModel() {
    private val _uiState = MutableStateFlow<ProductDetailUiState>(ProductDetailUiState.Loading)
    val uiState: StateFlow<ProductDetailUiState> = _uiState.asStateFlow()

    private val _reservation = MutableStateFlow<Reservation?>(null)
    val reservation: StateFlow<Reservation?> = _reservation.asStateFlow()

    private val _reserveError = MutableStateFlow<ErrorMessage?>(null)
    val reserveError: StateFlow<ErrorMessage?> = _reserveError.asStateFlow()

    private val loginRetry = LoginRetry(sessionStore, viewModelScope)
    val loginRequired: StateFlow<Boolean> = loginRetry.loginRequired

    init {
        load()
    }

    fun load() {
        viewModelScope.launch {
            _uiState.value = ProductDetailUiState.Loading
            _uiState.value =
                when (val result = repository.get(productId)) {
                    is ApiResult.Success -> result.data.toState()
                    is ApiResult.Failure -> result.error.toState()
                }
        }
    }

    fun reserve() {
        viewModelScope.launch { reserveOnce() }
    }

    /** The screen has opened the login. */
    fun loginHandled() = loginRetry.loginHandled()

    /** The screen is shown (again). */
    fun onShown() = loginRetry.onShown()

    private suspend fun reserveOnce() {
        _reserveError.value = null
        when (val result = reservationRepository.reserve(productId)) {
            is ApiResult.Success -> _reservation.value = result.data
            is ApiResult.Failure -> handleReserveError(result.error)
        }
    }

    private fun handleReserveError(error: ApiError) {
        val status = (error as? ApiError.Http)?.status
        // require returns false when this was already the retry; then the error is shown.
        if (status == 401 && loginRetry.require { reserveOnce() }) return

        _reserveError.value = error.toErrorMessage()
        // A 409 means the product has changed, so load it again (US-05).
        if (status == 409) load()
    }

    // Only EXPIRED has a state of its own (US-07). A reserved or collected product shows its prices; reserving it
    // gives a 409, which US-05 handles.
    private fun ProductDetail.toState(): ProductDetailUiState {
        // An expired product has no discount and no current price (FTD v3 B-18), so it is checked first.
        if (status == ProductStatus.EXPIRED) return ProductDetailUiState.Expired(name)

        val discount = discountPercentage
        val currentPrice = currentPriceCents
        // The API promises both for every product that is not expired. When one is missing, the app and the server do
        // not fit together: show the general error, never a half-filled price. Trying again cannot help.
        if (discount == null || currentPrice == null) {
            return ProductDetailUiState.Error(ErrorMessage(Res.string.common_error), canRetry = false)
        }

        return ProductDetailUiState.Available(name, originalPriceCents, discount, currentPrice)
    }

    // The text comes from toErrorMessage(), the one place that picks it (FTD §11.2); the server's message is never shown.
    private fun ApiError.toState(): ProductDetailUiState = ProductDetailUiState.Error(toErrorMessage(), canRetry())

    // Only a network error and a 5xx can pass by themselves; a 404 or 403 will give the same answer again (FTD §11.2).
    private fun ApiError.canRetry(): Boolean = when (this) {
        ApiError.Network -> true
        is ApiError.Http -> status in 500..599
    }
}
