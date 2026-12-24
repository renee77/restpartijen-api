package nl.restpartijen.app.pricing.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import nl.restpartijen.app.core.error.ErrorMessage
import nl.restpartijen.app.core.error.canRetry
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
import shared.generated.resources.error_login_required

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

    private val _isReserving = MutableStateFlow(false)
    val isReserving: StateFlow<Boolean> = _isReserving.asStateFlow()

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
        // A second tap while the first request is still running does nothing.
        if (_isReserving.value) return
        _isReserving.value = true
        viewModelScope.launch { reserveOnce() }
    }

    /** The screen has opened the login. */
    fun loginHandled() = loginRetry.loginHandled()

    /** The screen is shown (again). */
    fun onShown() {
        viewModelScope.launch {
            // true: the user came back from the login without a session, so the reservation is dropped
            if (loginRetry.onShown()) {
                _reserveError.value = ErrorMessage(Res.string.error_login_required)
            }
        }
    }

    private suspend fun reserveOnce() {
        _isReserving.value = true
        _reserveError.value = null
        val result = reservationRepository.reserve(productId)
        _isReserving.value = false
        when (result) {
            is ApiResult.Success -> _reservation.value = result.data
            is ApiResult.Failure -> handleReserveError(result.error)
        }
    }

    private suspend fun handleReserveError(error: ApiError) {
        val status = (error as? ApiError.Http)?.status
        // require returns false when this was already the retry; then the error is shown.
        if (status == 401 && loginRetry.require { reserveOnce() }) return

        _reserveError.value = error.toErrorMessage()
        // A 409 means the product has changed, so load it again (US-05).
        if (status == 409) load()
    }

    // EXPIRED has a state of its own (US-07). So does a product without prices, which can only be a COLLECTED one past
    // its best-before: for the collector it is gone too (#213). A reserved product shows its prices; reserving it
    // gives a 409, which US-05 handles. A LISTED or RESERVED product without prices never gets here: the repository
    // throws for it.
    private fun ProductDetail.toState(): ProductDetailUiState {
        val discount = discountPercentage
        val currentPrice = currentPriceCents
        if (status == ProductStatus.EXPIRED || discount == null || currentPrice == null) {
            return ProductDetailUiState.Expired(name)
        }

        return ProductDetailUiState.Available(name, originalPriceCents, discount, currentPrice, pickupFrom, pickupUntil)
    }

    // Text and Retry come from core/error, the one place for each (FTD §11.2); the server's message is never shown.
    private fun ApiError.toState(): ProductDetailUiState = ProductDetailUiState.Error(toErrorMessage(), canRetry())
}
