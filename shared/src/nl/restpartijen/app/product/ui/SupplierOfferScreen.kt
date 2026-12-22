package nl.restpartijen.app.product.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLocale
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import nl.restpartijen.app.core.theme.Spacing
import nl.restpartijen.app.core.ui.ErrorNotice
import nl.restpartijen.app.core.ui.LoadingIndicator
import nl.restpartijen.app.core.ui.formatPickupWindow
import nl.restpartijen.app.core.ui.formatPrice
import nl.restpartijen.app.product.data.SupplierProduct
import nl.restpartijen.core.ProductStatus
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import shared.generated.resources.Res
import shared.generated.resources.supplier_offer_empty
import shared.generated.resources.supplier_offer_pickup_window
import shared.generated.resources.supplier_offer_quantity_price
import shared.generated.resources.supplier_offer_status_listed
import shared.generated.resources.supplier_offer_status_reserved

/**
 * The My offer screen (US-03, FTD §5.2): the LISTED and RESERVED products of the logged-in supplier, each with its
 * name, quantity, current price for the whole batch, pickup window and status. A collector does not see the tab
 * (A-33); without a session the screen asks for a login and loads the offer after it (O-19, K-A3). The ViewModel
 * loads the offer as soon as the screen opens.
 *
 * Adding a product (#158) and the opening hours (US-10) get their own buttons once those screens exist; editing and
 * deleting go to the detail screen.
 *
 * @param onLoginRequired opens the login screen; the navigation decides where that is
 * @param onProductClick opens the detail screen of the product with this id
 */
@Composable
fun SupplierOfferScreen(
    onLoginRequired: () -> Unit,
    onProductClick: (Long) -> Unit,
) {
    val viewModel = koinViewModel<SupplierOfferViewModel>()
    // Collects only while the screen is visible, so a hidden screen does not redraw. The ViewModel's state keeps
    // following the session meanwhile (SharingStarted.Lazily), so the offer belongs to the current account when the
    // tab returns.
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val loginRequired by viewModel.loginRequired.collectAsStateWithLifecycle()

    // Step 4 of K-A3: each time the screen is shown again, so going back from the login without logging in drops
    // the waiting load (#106). By hand until #214 gives a shared composable for steps 2 and 4.
    LaunchedEffect(Unit) { viewModel.onShown() }

    // Step 2 of K-A3: open the login, then tell the ViewModel, or LoginRoute would be added again (§8.5).
    LaunchedEffect(loginRequired) {
        if (loginRequired) {
            onLoginRequired()
            viewModel.loginHandled()
        }
    }

    SupplierOfferContent(
        uiState = uiState,
        onRetry = viewModel::load,
        onProductClick = onProductClick,
    )
}

/**
 * Draws [uiState]; remembers nothing itself, so a test or preview can pass in any state (state hoisting).
 *
 * @param onRetry loads the offer again; only offered when the error allows it ([SupplierOfferUiState.Error.canRetry])
 * @param onProductClick called with the id of the product whose card is tapped
 */
@Composable
fun SupplierOfferContent(
    uiState: SupplierOfferUiState,
    onRetry: () -> Unit,
    onProductClick: (Long) -> Unit,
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

                // An empty offer is a normal answer of the API, not an error, so it gets its own text.
                is SupplierOfferUiState.ShowOffer -> if (uiState.products.isEmpty()) {
                    Text(
                        text = stringResource(Res.string.supplier_offer_empty),
                        modifier = Modifier.padding(Spacing.medium),
                    )
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(Spacing.medium),
                        verticalArrangement = Arrangement.spacedBy(Spacing.small),
                    ) {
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
    val statusLabel = product.status.statusLabel()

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
            if (statusLabel != null) {
                // A reserved product stands out in the strong colour, as in the design; an available one stays light.
                // Each colour comes with the text colour that belongs to it, so the contrast stays right (NFR-A7).
                // secondaryContainer is the theme colour closest to the soft green of the design (#E3EEDD), which the
                // theme does not have yet; whether it should is up to Lonneke (decision Eva, 15 Dec).
                val colors = MaterialTheme.colorScheme
                val (container, content) = if (product.status == ProductStatus.RESERVED) {
                    colors.primary to colors.onPrimary
                } else {
                    colors.secondaryContainer to colors.onSecondaryContainer
                }
                Surface(color = container, contentColor = content, shape = MaterialTheme.shapes.small) {
                    Text(
                        text = stringResource(statusLabel),
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.padding(horizontal = Spacing.small, vertical = Spacing.small / 2),
                    )
                }
            }
        }
    }
}

/**
 * The text of the status label on a card in My offer, or null for no label.
 *
 * My offer only gets LISTED and RESERVED (the server filters, FTD §5.2); the end states get no label. Internal, so a
 * test can check it without drawing the screen.
 */
internal fun ProductStatus.statusLabel(): StringResource? = when (this) {
    ProductStatus.LISTED -> Res.string.supplier_offer_status_listed
    ProductStatus.RESERVED -> Res.string.supplier_offer_status_reserved
    ProductStatus.COLLECTED, ProductStatus.EXPIRED, ProductStatus.REMOVED -> null
}
