package nl.restpartijen.app

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import nl.restpartijen.app.core.network.ApiError
import nl.restpartijen.app.core.network.ApiResult
import nl.restpartijen.app.core.route.LoginRetry
import nl.restpartijen.app.core.session.SessionStore
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import shared.generated.resources.Res
import shared.generated.resources.tab_my_offers
import shared.generated.resources.tab_reservations

// Temporary (GB-2, S1): screens to check the navigation and the two decorators by hand.
// They are replaced by the real screens of each feature.

/** Counts in a ViewModel, so you can see which screen the ViewModel belongs to. */
class CounterViewModel : ViewModel() {
    private val _count = MutableStateFlow(0)
    val count: StateFlow<Int> = _count.asStateFlow()

    fun increment() {
        _count.update { it + 1 }
    }
}

/** What the temporary reservation button shows: the outcome, and whether a login is needed first (A-27). */
data class TemporaryReserveUiState(val message: String? = null, val loginRequired: Boolean = false)

/**
 * TEMPORARY (S5): reserves through a fake repository that answers like the API, 401 without a session, so K-A3 can be
 * checked on the emulator. Shows how a real ViewModel uses [LoginRetry].
 */
class TemporaryReserveViewModel(private val sessionStore: SessionStore) : ViewModel() {
    private val loginRetry = LoginRetry(sessionStore, viewModelScope)
    private val message = MutableStateFlow<String?>(null)

    val uiState: StateFlow<TemporaryReserveUiState> =
        combine(message, loginRetry.loginRequired) { text, loginRequired ->
            TemporaryReserveUiState(text, loginRequired)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), TemporaryReserveUiState())

    fun reserve(productId: Long) {
        viewModelScope.launch { reserveNow(productId) }
    }

    // A suspend function, and require() gets it as the action: a second 401 inside the retry then reaches require()
    // in the retry's own coroutine, so require() can give up instead of trying forever.
    private suspend fun reserveNow(productId: Long) {
        val result = fakeReserve()
        when {
            result is ApiResult.Success -> message.value = "Gereserveerd: product $productId"

            // Step 1 of K-A3: hand the action to LoginRetry; false means it already retried, so show an error.
            result is ApiResult.Failure && (result.error as? ApiError.Http)?.status == 401 ->
                if (!loginRetry.require { reserveNow(productId) }) message.value = "Reserveren mislukt"

            else -> message.value = "Reserveren mislukt"
        }
    }

    fun loginHandled() = loginRetry.loginHandled()

    fun onShown() = loginRetry.onShown()

    // The fake repository: what the API answers, without a server.
    private suspend fun fakeReserve(): ApiResult<Unit> = if (sessionStore.session.first() == null) {
        ApiResult.Failure(ApiError.Http(401, "Unauthorized", null))
    } else {
        ApiResult.Success(Unit)
    }
}

@Composable
fun TemporaryDiscoverScreen(onProductClick: (Long) -> Unit) {
    Column(
        modifier = Modifier
            .safeDrawingPadding()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(text = "Ontdekken")
        Button(onClick = { onProductClick(42) }) {
            Text("Product 42")
        }
    }
}

@Composable
fun TemporaryReservationsScreen(onProductClick: (Long) -> Unit) {
    Column(
        modifier = Modifier
            .safeDrawingPadding()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(text = stringResource(Res.string.tab_reservations))
        Button(onClick = { onProductClick(7) }) {
            Text("Product 7")
        }
    }
}

@Composable
fun TemporaryMyOffersScreen(
    onOpenLogin: () -> Unit,
    onLoginAsCollector: () -> Unit,
    onLoginAsSupplier: () -> Unit,
    onLogout: () -> Unit,
) {
    Column(
        modifier = Modifier
            .safeDrawingPadding()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Button(onClick = onOpenLogin) {
            Text("Inloggen (echt scherm)")
        }

        Text(text = stringResource(Res.string.tab_my_offers))
        Button(onClick = onLoginAsCollector) {
            Text("Inloggen als afhaler")
        }
        Button(onClick = onLoginAsSupplier) {
            Text("Inloggen als aanbieder")
        }
        Button(onClick = onLogout) {
            Text("Uitloggen")
        }
    }
}

/**
 * Shows [productId] and two counters: one in a [CounterViewModel] and one in `rememberSaveable`. Fetches its own
 * ViewModel, against the usual split into a stateless screen and a connecting composable: this screen is only a check.
 */
@Composable
fun TemporaryProductDetailScreen(
    productId: Long,
    onNextProduct: () -> Unit,
    onLoginRequired: () -> Unit,
    onBack: () -> Unit,
) {
    val viewModel = viewModel { CounterViewModel() }
    val viewModelCount by viewModel.count.collectAsStateWithLifecycle()
    var savedCount by rememberSaveable { mutableIntStateOf(0) }

    val sessionStore = koinInject<SessionStore>()
    val reserveViewModel = viewModel { TemporaryReserveViewModel(sessionStore) }
    val reserveState by reserveViewModel.uiState.collectAsStateWithLifecycle()

    // Step 4 of K-A3: each time the screen is shown again, so a way back from the login without a session drops the
    // waiting reservation (#106). The screen leaves the composition while LoginRoute is on top.
    LaunchedEffect(Unit) { reserveViewModel.onShown() }

    // Step 2 of K-A3: open the login, then tell the ViewModel, or LoginRoute would be added again (§8.5).
    LaunchedEffect(reserveState.loginRequired) {
        if (reserveState.loginRequired) {
            onLoginRequired()
            reserveViewModel.loginHandled()
        }
    }

    Column(
        modifier = Modifier
            .safeDrawingPadding()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text("Product $productId")
        Text("ViewModel: $viewModelCount")
        Text("rememberSaveable: $savedCount")
        Button(onClick = {
            viewModel.increment()
            savedCount++
        }) { Text("+1") }
        Button(onClick = onNextProduct) { Text("Volgend product") }
        Button(onClick = { reserveViewModel.reserve(productId) }) { Text("Reserveer") }
        reserveState.message?.let { Text(it) }
        Button(onClick = onBack) { Text("Terug") }
    }
}
