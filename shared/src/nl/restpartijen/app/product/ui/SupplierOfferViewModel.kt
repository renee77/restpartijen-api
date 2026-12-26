package nl.restpartijen.app.product.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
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
import shared.generated.resources.error_login_required

/**
 * Holds the state of the list of My offer (US-03, FTD §5.2) and loads the offer of the logged-in supplier once the
 * screen first watches [uiState], and again for every other account, as it follows the session; [load] tries again,
 * for example after a network error. Which state the screen gets for each answer is decided here, not in the screen
 * (FTD §8.2). The supplier comes from the session (K-A4), never from the screen.
 */
class SupplierOfferViewModel(private val repository: ProductRepository, private val sessionStore: SessionStore) :
    ViewModel() {
    private val loadState = MutableStateFlow<LoadState>(LoadState.Loading)

    // Above uiState, because loadNow() uses it: properties are set from top to bottom, so it already exists even if
    // the pipeline below were ever started during construction (SharingStarted.Eagerly).
    private val loginRetry = LoginRetry(sessionStore, viewModelScope)

    /** True while the screen has to open the login (step 2 of K-A3, FTD §8.5); the screen then calls [loginHandled]. */
    val loginRequired: StateFlow<Boolean> = loginRetry.loginRequired

    /**
     * The state of the list. Starts when the screen first collects it, not in init: Android Developers advises against
     * async work in init ("State production", Android Developers; #230). Every result, also of [load], LoginRetry and
     * [onShown], goes to loadState; the session only starts a load. The products come from the source in the
     * repository, so a change there, such as a delete on the detail screen, shows without a new load (#161).
     */
    @OptIn(ExperimentalCoroutinesApi::class)
    val uiState: StateFlow<SupplierOfferUiState> = combine(
        sessionStore.session
            .map { session -> session?.let { it.role to it.supplierId } }
            .distinctUntilChanged()
            // Loads for each other account, as the ViewModel of a tab lives as long as the app.
            .onEach { loadNow() },
        loadState,
    ) { _, state -> state }
        // Each new LoadState drops the flow of the previous one, so after a switch of account the old offer is let go.
        .flatMapLatest { state ->
            when (state) {
                LoadState.Loading -> flowOf(SupplierOfferUiState.Loading)

                is LoadState.Loaded ->
                    repository.getSupplierProductsStream(state.supplierId)
                        .map { SupplierOfferUiState.ShowOffer(it) }

                is LoadState.Failed -> flowOf(SupplierOfferUiState.Error(state.message, state.canRetry))
            }
        }
        // Lazily, not WhileSubscribed: My offer is a tab the user returns to, so the state keeps following the session
        // while the tab is hidden ("State production", Android Developers). A restart would ask for the login again
        // when coming back without logging in, and keep the old offer until the new one loaded (review, 18 Dec).
        .stateIn(viewModelScope, SharingStarted.Lazily, SupplierOfferUiState.Loading)

    /**
     * Fetches the offer again and moves [uiState] through Loading to ShowOffer or Error. Called by the screen for
     * "Opnieuw". An error of the API or the network becomes an Error state, never an exception (A-22).
     */
    fun load() {
        // viewModelScope stops the loading when the ViewModel is cleared, so a closed screen gets no late answer.
        viewModelScope.launch { loadNow() }
    }

    // A suspend function, so LoginRetry can run it as its action and see a second 401 inside it.
    private suspend fun loadNow() {
        // First, so a retry after an error shows Loading straight away instead of the old error.
        loadState.value = LoadState.Loading
        val session = sessionStore.session.first()
        if (session == null) {
            // Step 1 of K-A3 (O-19): without a session there is no supplierId (K-A4). Only asks for the login: the
            // session flow in uiState loads the offer once there is one, so the offer is not fetched twice.
            loginRetry.require {}
            return
        }
        // An admin also sees the tab, but has no offer; logging in again does not help (decision Eva, 13 Dec).
        val supplierId = session.supplierId
        if (supplierId == null) {
            loadState.value = LoadState.Failed(ErrorMessage(Res.string.error_forbidden), canRetry = false)
            return
        }
        val result = repository.refreshSupplierProducts(supplierId)
        // Step 1 of K-A3: an expired token; after the login, load again. False means this already was the retry, so
        // the 401 shows as an error below instead of asking again. GET /suppliers/{id}/products is public today, so the
        // server does not send a 401 here (ProductRoutes); the branch stays so the screen keeps working with K-A3 as
        // soon as the endpoint asks for a token, as the other screens do (security review, 15 Dec).
        if (result is ApiResult.Failure && (result.error as? ApiError.Http)?.status == 401) {
            if (loginRetry.require { loadNow() }) return
        }
        // when is an expression: each branch gives the next state, so no answer can be left without one.
        loadState.value = when (result) {
            is ApiResult.Success -> LoadState.Loaded(supplierId)

            is ApiResult.Failure -> LoadState.Failed(
                result.error.toErrorMessage(),
                result.error.canRetry(),
            )
        }
    }

    /** Called by the screen once it has opened the login, so [loginRequired] is false again (§8.5). */
    fun loginHandled() = loginRetry.loginHandled()

    /**
     * Called by the screen each time it is shown (step 4 of K-A3). Back from the login without a session, the waiting
     * load is dropped and the screen gets error_login_required with "Opnieuw", which opens the login again.
     */
    fun onShown() {
        viewModelScope.launch {
            // Only LoginRetry knows whether the login was opened, so only it can tell a way back from the login apart
            // from a first load that still reads the session (#214).
            if (loginRetry.onShown()) {
                loadState.value =
                    LoadState.Failed(ErrorMessage(Res.string.error_login_required), canRetry = true)
            }
        }
    }
}

/**
 * How the last load of the offer went. It holds no products: those come from the source in [ProductRepository], so the
 * list changes along with it (#161). Not part of [SupplierOfferUiState], because the screen cannot draw a [Loaded].
 */
private sealed interface LoadState {
    data object Loading : LoadState

    data class Loaded(val supplierId: Long) : LoadState

    data class Failed(val message: ErrorMessage, val canRetry: Boolean) : LoadState
}
