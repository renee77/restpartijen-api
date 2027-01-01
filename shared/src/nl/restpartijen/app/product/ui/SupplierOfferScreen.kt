package nl.restpartijen.app.product.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLocale
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import nl.restpartijen.app.core.route.LoginRequiredEffect
import nl.restpartijen.app.core.theme.Spacing
import nl.restpartijen.app.core.ui.ErrorNotice
import nl.restpartijen.app.core.ui.LoadingIndicator
import nl.restpartijen.app.core.ui.PrimaryButton
import nl.restpartijen.app.core.ui.SecondaryButton
import nl.restpartijen.app.core.ui.formatPickupWindow
import nl.restpartijen.app.core.ui.formatPrice
import nl.restpartijen.app.product.data.SupplierProduct
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import shared.generated.resources.Res
import shared.generated.resources.add_product_title
import shared.generated.resources.opening_hours_title
import shared.generated.resources.supplier_offer_empty
import shared.generated.resources.supplier_offer_pickup_window
import shared.generated.resources.supplier_offer_quantity_price

/**
 * The My offer screen (US-03, FTD §5.2): the LISTED and RESERVED products of the logged-in supplier, each with its
 * name, quantity, current price for the whole batch, pickup window and status. A collector does not see the tab
 * (A-33); without a session the screen asks for a login and loads the offer after it (O-19, K-A3). The ViewModel
 * loads the offer as soon as the screen opens.
 *
 * Adding a product (US-01, #158) and the opening hours (US-10) have their own buttons here; editing and deleting go to
 * the detail screen.
 *
 * @param onLoginRequired opens the login screen; the navigation decides where that is
 * @param onProductClick opens the detail screen of the product with this id
 * @param onOpeningHoursClick opens the form with the opening hours
 * @param onAddProductClick opens the form for a new product
 */
@Composable
fun SupplierOfferScreen(
    onLoginRequired: () -> Unit,
    onProductClick: (Long) -> Unit,
    onOpeningHoursClick: () -> Unit,
    onAddProductClick: () -> Unit,
) {
    val viewModel = koinViewModel<SupplierOfferViewModel>()
    // Collects only while the screen is visible, so a hidden screen does not redraw. The ViewModel's state keeps
    // following the session meanwhile (SharingStarted.Lazily), so the offer belongs to the current account when the
    // tab returns.
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val loginRequired by viewModel.loginRequired.collectAsStateWithLifecycle()

    // Steps 2 and 4 of K-A3 (#214): opens the login when the offer needs one, and going back from it without logging
    // in drops the waiting load (#106).
    LoginRequiredEffect(
        loginRequired = loginRequired,
        onLoginRequired = onLoginRequired,
        loginHandled = viewModel::loginHandled,
        onShown = viewModel::onShown,
    )

    SupplierOfferContent(
        uiState = uiState,
        onRetry = viewModel::load,
        onProductClick = onProductClick,
        onOpeningHoursClick = onOpeningHoursClick,
        onAddProductClick = onAddProductClick,
    )
}

/**
 * Draws [uiState]; remembers nothing itself, so a test or preview can pass in any state (state hoisting).
 *
 * @param onRetry loads the offer again; only offered when the error allows it ([SupplierOfferUiState.Error.canRetry])
 * @param onProductClick called with the id of the product whose card is tapped
 * @param onOpeningHoursClick called when the button for the opening hours is tapped
 * @param onAddProductClick called when the button for a new product is tapped
 */
@Composable
fun SupplierOfferContent(
    uiState: SupplierOfferUiState,
    onRetry: () -> Unit,
    onProductClick: (Long) -> Unit,
    onOpeningHoursClick: () -> Unit,
    onAddProductClick: () -> Unit,
) {
    // Price and pickup window follow the language of the device, like the texts from strings.xml. LocalLocale is
    // state, so a change of language while the screen is open redraws them (Locale.current is deprecated for not
    // noticing that since Compose 1.13).
    val languageTag = LocalLocale.current.toLanguageTag()

    Scaffold { innerPadding ->
        Box(modifier = Modifier.padding(innerPadding)) {
            when (uiState) {
                SupplierOfferUiState.Loading -> LoadingIndicator()

                is SupplierOfferUiState.Error -> ErrorNotice(
                    message = stringResource(uiState.message.text),
                    onRetry = if (uiState.canRetry) onRetry else null,
                    // Full width and padding, so text and button are centred with space around, as on Productdetail.
                    modifier = Modifier.fillMaxWidth().padding(Spacing.medium),
                )

                is SupplierOfferUiState.ShowOffer -> LazyColumn(
                    contentPadding = PaddingValues(Spacing.medium),
                    verticalArrangement = Arrangement.spacedBy(Spacing.small),
                ) {
                    // Also above an empty offer, because the opening hours come before the first batch. In the list, so
                    // the buttons scroll along and leave the whole screen to the offer. A FlowRow, so with a large font
                    // the second button goes below the first.
                    item {
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(Spacing.small, Alignment.CenterHorizontally),
                            verticalArrangement = Arrangement.spacedBy(Spacing.small),
                        ) {
                            PrimaryButton(
                                text = stringResource(Res.string.add_product_title),
                                onClick = onAddProductClick,
                            )
                            SecondaryButton(
                                text = stringResource(Res.string.opening_hours_title),
                                onClick = onOpeningHoursClick,
                            )
                        }
                    }

                    // An empty offer is a normal answer of the API, not an error, so it gets its own text.
                    if (uiState.products.isEmpty()) {
                        item { Text(text = stringResource(Res.string.supplier_offer_empty)) }
                    } else {
                        // The id as key, so each card keeps its own state when a batch is added or deleted later.
                        items(uiState.products, key = { it.id }) { product ->
                            SupplierProductCard(
                                product = product,
                                languageTag = languageTag,
                                onClick = { onProductClick(product.id) },
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * One product of the offer on a card: name, quantity and the current price for the whole batch (W-17), pickup window,
 * and the status label at the top right.
 *
 * @param languageTag the language of the device, for the notation of the price and the pickup window
 * @param onClick called when the card is tapped
 */
@Composable
private fun SupplierProductCard(product: SupplierProduct, languageTag: String, onClick: () -> Unit) {
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
        Row(modifier = Modifier.padding(Spacing.medium)) {
            // Takes the width the label leaves, so a long name cannot push the label off the card.
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = product.name,
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    text = stringResource(
                        Res.string.supplier_offer_quantity_price,
                        product.quantity,
                        formatPrice(product.currentPriceCents, languageTag),
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                )
                Text(
                    text = stringResource(
                        Res.string.supplier_offer_pickup_window,
                        formatPickupWindow(product.pickupFrom, product.pickupUntil, languageTag),
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            StatusLabel(product.status)
        }
    }
}
