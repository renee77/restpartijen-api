package nl.restpartijen.app.product.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import nl.restpartijen.app.core.route.LoginRequiredEffect
import nl.restpartijen.app.core.theme.Spacing
import nl.restpartijen.app.core.ui.ErrorNotice
import nl.restpartijen.app.core.ui.LoadingIndicator
import nl.restpartijen.app.core.ui.PrimaryButton
import nl.restpartijen.app.core.ui.SecondaryButton
import nl.restpartijen.app.core.ui.formatBestBefore
import nl.restpartijen.app.core.ui.formatPrice
import nl.restpartijen.app.product.data.SupplierProductDetail
import nl.restpartijen.core.ProductStatus
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf
import shared.generated.resources.Res
import shared.generated.resources.common_back
import shared.generated.resources.common_cancel
import shared.generated.resources.supplier_detail_allergens
import shared.generated.resources.supplier_detail_barcode
import shared.generated.resources.supplier_detail_best_before
import shared.generated.resources.supplier_detail_change
import shared.generated.resources.supplier_detail_collected
import shared.generated.resources.supplier_detail_current_price
import shared.generated.resources.supplier_detail_delete
import shared.generated.resources.supplier_detail_delete_text
import shared.generated.resources.supplier_detail_delete_title
import shared.generated.resources.supplier_detail_expired
import shared.generated.resources.supplier_detail_none_given
import shared.generated.resources.supplier_detail_original_price
import shared.generated.resources.supplier_detail_quantity
import shared.generated.resources.supplier_detail_reserved_explanation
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

    DeletedEffect(uiState = uiState, onBack = onBack)

    SupplierProductDetailContent(
        uiState = uiState,
        onRetry = viewModel::load,
        // TODO(#158): open the form of Add product, filled with this product.
        onChange = {},
        onDelete = viewModel::delete,
        onBack = onBack,
    )
}

/**
 * Goes back once the product is deleted, because then there is nothing left to show. An effect and not a plain if, so
 * a recomposition cannot go back twice. A composable of its own, so a test can check it without the ViewModel.
 */
@Composable
internal fun DeletedEffect(uiState: SupplierProductDetailUiState, onBack: () -> Unit) {
    // The effect keeps the lambda it started with; rememberUpdatedState gives it the newest onBack.
    val currentOnBack by rememberUpdatedState(onBack)
    LaunchedEffect(uiState) {
        if (uiState == SupplierProductDetailUiState.Deleted) currentOnBack()
    }
}

/**
 * Draws [uiState]; remembers nothing itself, so a test or preview can pass in any state (state hoisting).
 *
 * @param onRetry fetches the product again; only offered when the error allows it
 *   ([SupplierProductDetailUiState.Error.canRetry])
 * @param onChange opens the form to change the product; only on when
 *   [SupplierProductDetailUiState.ShowProduct.canChange] is true
 * @param onDelete deletes the product; only on when [SupplierProductDetailUiState.ShowProduct.canChange] is true
 * @param onBack leaves this screen
 */
@Composable
fun SupplierProductDetailContent(
    uiState: SupplierProductDetailUiState,
    onRetry: () -> Unit,
    onChange: () -> Unit,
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

                is SupplierProductDetailUiState.ShowProduct ->
                    ProductData(uiState = uiState, onChange = onChange, onDelete = onDelete)

                // Nothing to draw: DeletedEffect goes back to My offer.
                SupplierProductDetailUiState.Deleted -> {}
            }
        }
    }
}

/**
 * The product of [uiState] and its buttons, below the back button. It scrolls on its own, so the back button stays in
 * view. An expired or collected product shows only its name and what happened to it (decision Eva, 24 Dec).
 */
@Composable
private fun ProductData(
    uiState: SupplierProductDetailUiState.ShowProduct,
    onChange: () -> Unit,
    onDelete: () -> Unit,
) {
    val product = uiState.product

    Column(
        modifier = Modifier
            .verticalScroll(rememberScrollState())
            .padding(start = Spacing.medium, end = Spacing.medium, bottom = Spacing.medium),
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
                ProductActions(uiState = uiState, onChange = onChange, onDelete = onDelete)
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
        horizontalArrangement = Arrangement.spacedBy(Spacing.medium),
    ) {
        // Both get a fixed share, so a long value wraps on the right and a large font leaves room for the value. The
        // label gets a bit more: "Oorspronkelijke prijs" then still fits on one line on a small phone.
        Text(text = label, modifier = Modifier.weight(1.2f))
        Text(text = value, modifier = Modifier.weight(1f), textAlign = TextAlign.End)
    }
}

/**
 * Change and Delete, off when the product may not change or a delete is running. Only a reserved product gets an
 * explanation: a running delete is over in a moment (FTD §5.2, #161).
 */
@Composable
private fun ProductActions(
    uiState: SupplierProductDetailUiState.ShowProduct,
    onChange: () -> Unit,
    onDelete: () -> Unit,
) {
    val enabled = uiState.canChange && !uiState.deleting
    var askingToDelete by rememberSaveable { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(Spacing.small)) {
        PrimaryButton(
            text = stringResource(Res.string.supplier_detail_change),
            onClick = onChange,
            modifier = Modifier.fillMaxWidth(),
            enabled = enabled,
        )
        SecondaryButton(
            text = stringResource(Res.string.supplier_detail_delete),
            onClick = { askingToDelete = true },
            modifier = Modifier.fillMaxWidth(),
            enabled = enabled,
        )
        if (uiState.product.status == ProductStatus.RESERVED) {
            Text(
                text = stringResource(Res.string.supplier_detail_reserved_explanation),
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }

    // Also enabled: the open dialog is remembered when Android stops the app, and by then the product can be reserved.
    if (askingToDelete && enabled) {
        DeleteDialog(
            onConfirm = {
                askingToDelete = false
                onDelete()
            },
            onDismiss = { askingToDelete = false },
        )
    }
}

/**
 * Asks before the delete, because the API cannot undo it (decision Eva, 24 Dec). Closing it in another way than the
 * two buttons (back, a tap outside) counts as cancel.
 */
@Composable
private fun DeleteDialog(onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = stringResource(Res.string.supplier_detail_delete_title),
                modifier = Modifier
                    .fillMaxWidth()
                    .semantics { heading() },
                textAlign = TextAlign.Center,
            )
        },
        text = {
            Text(
                text = stringResource(Res.string.supplier_detail_delete_text),
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center,
            )
        },
        // AlertDialog puts its buttons at the end and has no setting for that. One row as wide as the dialog puts them
        // in the middle. A FlowRow, so with a large font the second button goes below the first.
        confirmButton = {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(Spacing.small, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(Spacing.small),
            ) {
                SecondaryButton(text = stringResource(Res.string.common_cancel), onClick = onDismiss)
                PrimaryButton(text = stringResource(Res.string.supplier_detail_delete), onClick = onConfirm)
            }
        },
    )
}
