package nl.restpartijen.app.product.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextDecoration
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import nl.restpartijen.app.core.route.LoginRequiredEffect
import nl.restpartijen.app.core.theme.Spacing
import nl.restpartijen.app.core.ui.ErrorNotice
import nl.restpartijen.app.core.ui.LoadingIndicator
import nl.restpartijen.app.core.ui.formatBestBefore
import nl.restpartijen.app.core.ui.formatPrice
import nl.restpartijen.app.product.data.SupplierProductDetail
import nl.restpartijen.core.ProductStatus
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf
import shared.generated.resources.Res
import shared.generated.resources.common_back
import shared.generated.resources.supplier_detail_allergens
import shared.generated.resources.supplier_detail_barcode
import shared.generated.resources.supplier_detail_best_before
import shared.generated.resources.supplier_detail_collected
import shared.generated.resources.supplier_detail_current_price
import shared.generated.resources.supplier_detail_expired
import shared.generated.resources.supplier_detail_none_given
import shared.generated.resources.supplier_detail_original_price
import shared.generated.resources.supplier_detail_quantity
import shared.generated.resources.supplier_detail_whole_batch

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
    Scaffold { innerPadding ->
        Column(modifier = Modifier.padding(innerPadding)) {
            // Above the when, so every state has a way back. Same look as on Product detail (pricing).
            TextButton(onClick = onBack, modifier = Modifier.padding(horizontal = Spacing.small)) {
                Text(
                    text = "‹ ${stringResource(Res.string.common_back)}",
                    color = MaterialTheme.colorScheme.primary,
                    textDecoration = TextDecoration.Underline,
                )
            }

            when (uiState) {
                SupplierProductDetailUiState.Loading -> LoadingIndicator()

                // Retry only when trying again can help (FTD §11.2); a product that is gone has only the way back.
                is SupplierProductDetailUiState.Error ->
                    ErrorNotice(
                        message = stringResource(uiState.message.text),
                        onRetry = if (uiState.canRetry) onRetry else null,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(Spacing.medium),
                    )

                is SupplierProductDetailUiState.ShowProduct -> ProductData(uiState.product)

                // Nothing to draw: SupplierProductDetailScreen goes back to My offer.
                SupplierProductDetailUiState.Deleted -> {}
            }
        }
    }
}

/**
 * The data of [product] below the back button. It scrolls on its own, so the back button stays in view. An expired or
 * collected product shows only its name and what happened to it (decision Eva, 24 Dec).
 */
@Composable
private fun ProductData(product: SupplierProductDetail) {
    Column(
        modifier = Modifier
            .verticalScroll(rememberScrollState())
            .padding(horizontal = Spacing.medium),
        verticalArrangement = Arrangement.spacedBy(Spacing.medium),
    ) {
        Text(text = product.name, style = MaterialTheme.typography.headlineMedium)

        when (product.status) {
            ProductStatus.EXPIRED -> Text(text = stringResource(Res.string.supplier_detail_expired))

            ProductStatus.COLLECTED -> Text(text = stringResource(Res.string.supplier_detail_collected))

            ProductStatus.LISTED, ProductStatus.RESERVED -> {
                StatusLabel(product.status)
                Prices(product)
                BatchData(product)
            }

            // Never drawn: the API gives a 404 for a removed product, so the screen shows Error.
            ProductStatus.REMOVED -> {}
        }
    }
}

/** The two prices, with the explanation that the card in My offer leaves out: they are for the whole batch. */
@Composable
private fun Prices(product: SupplierProductDetail) {
    // LocalLocale is state, so a change of language while the screen is open redraws the prices.
    val languageTag = LocalLocale.current.toLanguageTag()

    Column(verticalArrangement = Arrangement.spacedBy(Spacing.small)) {
        DataRow(
            label = stringResource(Res.string.supplier_detail_original_price),
            value = formatPrice(product.originalPriceCents, languageTag),
        )

        // A LISTED or RESERVED product always has a current price; the type is nullable for the end states.
        product.currentPriceCents?.let { cents ->
            DataRow(
                label = stringResource(Res.string.supplier_detail_current_price),
                value = formatPrice(cents, languageTag),
            )
        }

        Text(
            text = stringResource(Res.string.supplier_detail_whole_batch),
            style = MaterialTheme.typography.bodySmall,
        )
    }
}

/** What the supplier entered about the batch itself, apart from the prices. */
@Composable
private fun BatchData(product: SupplierProductDetail) {
    val languageTag = LocalLocale.current.toLanguageTag()
    val noneGiven = stringResource(Res.string.supplier_detail_none_given)
    // In the order of the enum: a set has no fixed order, and the same product should always read the same.
    val allergens = product.allergens.sorted().map { stringResource(it.label()) }.joinToString()

    Column(verticalArrangement = Arrangement.spacedBy(Spacing.small)) {
        DataRow(
            label = stringResource(Res.string.supplier_detail_quantity),
            value = product.quantity.toString(),
        )
        DataRow(
            label = stringResource(Res.string.supplier_detail_best_before),
            value = formatBestBefore(product.bestBeforeAt, languageTag),
        )
        DataRow(
            label = stringResource(Res.string.supplier_detail_allergens),
            value = allergens.ifEmpty { noneGiven },
        )
        DataRow(
            label = stringResource(Res.string.supplier_detail_barcode),
            value = product.barcode ?: noneGiven,
        )
    }
}

/** One line of data: what it is on the left, the value on the right. A screen reader reads it as one thing (NFR-A7). */
@Composable
private fun DataRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {},
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(text = label)
        Text(text = value)
    }
}
