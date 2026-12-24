package nl.restpartijen.app.product.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import nl.restpartijen.app.core.route.LoginRequiredEffect
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

/**
 * The detail screen of one product in My offer: the supplier sees its data and can delete a listed product (#161).
 * It knows no navigation; the caller decides where back and the login lead.
 *
 * @param productId the product to show, from SupplierProductDetailRoute
 * @param onBack leaves this screen
 * @param onLoginRequired opens the login screen
 */
@Composable
fun SupplierProductDetailScreen(productId: Long, onBack: () -> Unit, onLoginRequired: () -> Unit) {
    val viewModel = koinViewModel<SupplierProductDetailViewModel> { parametersOf(productId) }

    // Collects only while the screen is visible. The first collector of uiState also starts the fetch (Lazily).
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val loginRequired by viewModel.loginRequired.collectAsStateWithLifecycle()

    // Steps 2 and 4 of K-A3 (#214): a delete with an expired token opens the login, and coming back without a login
    // turns Delete on again.
    LoginRequiredEffect(
        loginRequired = loginRequired,
        onLoginRequired = onLoginRequired,
        loginHandled = viewModel::loginHandled,
        onShown = viewModel::onShown,
    )

    // After a delete there is nothing left to show. An effect and not a plain if, so a recomposition cannot go back
    // twice. It keeps the lambda it started with; rememberUpdatedState gives it the newest onBack.
    val currentOnBack by rememberUpdatedState(onBack)
    LaunchedEffect(uiState) {
        if (uiState == SupplierProductDetailUiState.Deleted) currentOnBack()
    }

    SupplierProductDetailContent(
        uiState = uiState,
        onRetry = viewModel::load,
        onDelete = viewModel::delete,
        onBack = onBack,
    )
}

/**
 * Draws [uiState]; remembers nothing itself, so a test or preview can pass in any state (state hoisting).
 *
 * @param onRetry fetches the product again; only offered when the error allows it
 *   ([SupplierProductDetailUiState.Error.canRetry])
 * @param onDelete deletes the product; only on when [SupplierProductDetailUiState.ShowProduct.canChange] is true
 * @param onBack leaves this screen
 */
@Composable
fun SupplierProductDetailContent(
    uiState: SupplierProductDetailUiState,
    onRetry: () -> Unit,
    onDelete: () -> Unit,
    onBack: () -> Unit,
) {
}
