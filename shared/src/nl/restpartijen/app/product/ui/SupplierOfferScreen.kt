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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.intl.Locale
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import nl.restpartijen.app.core.theme.Spacing
import nl.restpartijen.app.core.ui.ErrorNotice
import nl.restpartijen.app.core.ui.LoadingIndicator
import nl.restpartijen.app.core.ui.formatPickupWindow
import nl.restpartijen.app.core.ui.formatPrice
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
 * name, quantity, current price for the whole batch, pickup window and status. The tab is only shown to a supplier
 * (A-33), and the ViewModel loads the offer as soon as the screen opens.
 *
 * Adding a product (#158) and the opening hours (US-10) get their own buttons once those screens exist; editing and
 * deleting go to the detail screen.
 */
@Composable
fun SupplierOfferScreen() {
    val viewModel = koinViewModel<SupplierOfferViewModel>()
    // Collects only while the screen is visible, so a screen in the background does no work.
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    SupplierOfferContent(uiState = uiState, onRetry = viewModel::load)
}

/**
 * Draws [uiState]; remembers nothing itself, so a test or preview can pass in any state (state hoisting).
 *
 * @param onRetry loads the offer again; only offered when the error allows it ([SupplierOfferUiState.Error.canRetry])
 */
@Composable
fun SupplierOfferContent(uiState: SupplierOfferUiState, onRetry: () -> Unit) {
    // Price and pickup window follow the language of the device, like the texts from strings.xml.
    val languageTag = Locale.current.toLanguageTag()

    Scaffold { innerPadding ->
        Box(modifier = Modifier.padding(innerPadding)) {
            when (uiState) {
                SupplierOfferUiState.Loading -> LoadingIndicator()

                is SupplierOfferUiState.Error -> ErrorNotice(
                    message = stringResource(uiState.message.text),
                    onRetry = if (uiState.canRetry) onRetry else null,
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
                        items(uiState.products) { product ->
                            // My offer only gets LISTED and RESERVED (the server filters); the end states get no label.
                            val statusLabel: StringResource? = when (product.status) {
                                ProductStatus.LISTED -> Res.string.supplier_offer_status_listed
                                ProductStatus.RESERVED -> Res.string.supplier_offer_status_reserved
                                ProductStatus.COLLECTED, ProductStatus.EXPIRED, ProductStatus.REMOVED -> null
                            }

                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            ) {
                                Row(modifier = Modifier.padding(Spacing.medium)) {
                                    // Takes the width the label leaves, so a long name cannot push the label off the card.
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(text = product.name)
                                        Text(
                                            text = stringResource(
                                                Res.string.supplier_offer_quantity_price,
                                                product.quantity,
                                                formatPrice(product.currentPriceCents, languageTag),
                                            ),
                                        )
                                        Text(
                                            text = stringResource(
                                                Res.string.supplier_offer_pickup_window,
                                                formatPickupWindow(
                                                    product.pickupFrom,
                                                    product.pickupUntil,
                                                    languageTag,
                                                ),
                                            ),
                                        )
                                    }
                                    if (statusLabel != null) {
                                        Text(text = stringResource(statusLabel))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
