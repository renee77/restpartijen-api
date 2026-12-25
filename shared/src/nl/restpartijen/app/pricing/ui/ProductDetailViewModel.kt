package nl.restpartijen.app.pricing.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import nl.restpartijen.app.core.error.ErrorMessage
import nl.restpartijen.app.core.error.canRetry
import nl.restpartijen.app.core.error.toErrorMessage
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

    private val loginRetry = LoginRetry(sessionStore, viewModelScope)
    val loginRequired: StateFlow<Boolean> = loginRetry.loginRequired

    init {
        load()
    }

    fun load() {
        loadProduct(reserveError = null)
    }

    fun reserve() {
        val state = _uiState.value as? ProductDetailUiState.Available ?: return
        // A second tap while the first request is still running does nothing.
        if (state.isReserving) return
        updateAvailable { copy(isReserving = true) }
        viewModelScope.launch { reserveOnce() }
    }

    /** The screen has opened the login. */
    fun loginHandled() = loginRetry.loginHandled()

    /** The screen is shown (again). */
    fun onShown() {
        viewModelScope.launch {
            // true: the user came back from the login without a session, so the reservation is dropped
            if (loginRetry.onShown()) {
                showReserveError(ErrorMessage(Res.string.error_login_required))
            }
        }
    }

    // After a 409 the message has to survive the reload, so it goes into the new state.
    private fun loadProduct(reserveError: ErrorMessage?) {
        viewModelScope.launch {
            _uiState.value = ProductDetailUiState.Loading
            val loaded =
                when (val result = repository.get(productId)) {
                    is ApiResult.Success -> result.data.toState()
                    is ApiResult.Failure -> result.error.toState()
                }
            _uiState.value = loaded.withReserveError(reserveError)
        }
    }

    private suspend fun reserveOnce() {
        updateAvailable { copy(isReserving = true, reserveError = null) }
        val result = reservationRepository.reserve(productId)
        updateAvailable { copy(isReserving = false) }
        when (result) {
            is ApiResult.Success -> updateAvailable { copy(reservation = result.data) }
            is ApiResult.Failure -> handleReserveError(result.error)
        }
    }

    private suspend fun handleReserveError(error: ApiError) {
        val status = (error as? ApiError.Http)?.status
        // require returns false when this was already the retry; then the error is shown.
        if (status == 401 && loginRetry.require { reserveOnce() }) return

        // A 409 means the product has changed, so load it again (US-05).
        if (status == 409) {
            loadProduct(reserveError = error.toErrorMessage())
        } else {
            showReserveError(error.toErrorMessage())
        }
    }

    private fun showReserveError(error: ErrorMessage) {
        _uiState.update { it.withReserveError(error) }
    }

    private fun updateAvailable(change: ProductDetailUiState.Available.() -> ProductDetailUiState.Available) {
        _uiState.update { if (it is ProductDetailUiState.Available) it.change() else it }
    }

    private fun ProductDetailUiState.withReserveError(error: ErrorMessage?): ProductDetailUiState = when (this) {
        is ProductDetailUiState.Available -> copy(reserveError = error)
        is ProductDetailUiState.Expired -> copy(reserveError = error)
        ProductDetailUiState.Loading, is ProductDetailUiState.Error -> this
    }

    // EXPIRED has a state of its own (US-07). So does a product without prices, which can only be a COLLECTED one past
    // its best-before: for the collector it is gone too (#213). A reserved product shows its prices, but without the
    // button: only a LISTED product can be reserved (US-05). A LISTED or RESERVED product without prices never gets
    // here: the repository throws for it.
    private fun ProductDetail.toState(): ProductDetailUiState {
        val discount = discountPercentage
        val currentPrice = currentPriceCents
        if (status == ProductStatus.EXPIRED || discount == null || currentPrice == null) {
            return ProductDetailUiState.Expired(name)
        }

        return ProductDetailUiState.Available(
            name,
            originalPriceCents,
            discount,
            currentPrice,
            pickupFrom,
            pickupUntil,
            canReserve = status == ProductStatus.LISTED,
        )
    }

    // Text and Retry come from core/error, the one place for each (FTD §11.2); the server's message is never shown.
    private fun ApiError.toState(): ProductDetailUiState = ProductDetailUiState.Error(toErrorMessage(), canRetry())
}
