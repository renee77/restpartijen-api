package nl.restpartijen.app.pricing.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextDecoration
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import nl.restpartijen.app.core.error.ErrorMessage
import nl.restpartijen.app.core.model.Reservation
import nl.restpartijen.app.core.route.LoginRequiredEffect
import nl.restpartijen.app.core.theme.Spacing
import nl.restpartijen.app.core.ui.ErrorNotice
import nl.restpartijen.app.core.ui.LoadingIndicator
import nl.restpartijen.app.core.ui.PrimaryButton
import nl.restpartijen.app.core.ui.formatDeadline
import nl.restpartijen.app.core.ui.formatPickupWindow
import nl.restpartijen.app.core.ui.formatPrice
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf
import shared.generated.resources.Res
import shared.generated.resources.common_back
import shared.generated.resources.product_detail_current_price
import shared.generated.resources.product_detail_discount
import shared.generated.resources.product_detail_expired
import shared.generated.resources.product_detail_original_price
import shared.generated.resources.product_detail_pickup_before
import shared.generated.resources.product_detail_pickup_window
import shared.generated.resources.product_detail_reserve
import shared.generated.resources.product_detail_reserved
import shared.generated.resources.product_detail_reserved_price

/**
 * The product detail screen (US-07, US-05): the original price, the discount and the current price, as the API gives
 * them, and the button to reserve (FTD §5.4). The route only has the id of the product, so the ViewModel loads it
 * itself and the price is the current one (K-A1). The ViewModel gets the id as a Koin parameter.
 *
 * @param onLoginRequired opens the login screen (K-A3)
 */
@Composable
fun ProductDetailScreen(productId: Long, onBack: () -> Unit, onLoginRequired: () -> Unit) {
    val viewModel = koinViewModel<ProductDetailViewModel> { parametersOf(productId) }
    // Collects only while the screen is visible, so a screen in the background does no work.
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val loginRequired by viewModel.loginRequired.collectAsStateWithLifecycle()

    LoginRequiredEffect(
        loginRequired = loginRequired,
        onLoginRequired = onLoginRequired,
        loginHandled = viewModel::loginHandled,
        onShown = viewModel::onShown,
    )

    ProductDetailContent(uiState = uiState, onRetry = viewModel::load, onBack = onBack, onReserve = viewModel::reserve)
}

/**
 * Draws [uiState]; remembers nothing itself, so a test or preview can pass in any state (state hoisting).
 *
 * @param onReserve called when the user taps the reserve button
 */
@Composable
fun ProductDetailContent(
    uiState: ProductDetailUiState,
    onRetry: () -> Unit,
    onBack: () -> Unit,
    onReserve: () -> Unit = {},
) {
    Scaffold { innerPadding ->
        Column(modifier = Modifier.padding(innerPadding)) {
            // As in the design: a green, underlined "‹ Terug". A TextButton keeps the touch target at 48 dp (NFR-A7).
            TextButton(onClick = onBack, modifier = Modifier.padding(horizontal = Spacing.small)) {
                Text(
                    text = "‹ ${stringResource(Res.string.common_back)}",
                    color = MaterialTheme.colorScheme.primary,
                    textDecoration = TextDecoration.Underline,
                )
            }

            when (uiState) {
                ProductDetailUiState.Loading -> LoadingIndicator()

                // The button "Opnieuw" only when trying again can help (FTD §11.2); a 404 has only the way back.
                is ProductDetailUiState.Error ->
                    ErrorNotice(
                        message = stringResource(uiState.message.text),
                        onRetry = if (uiState.canRetry) onRetry else null,
                        modifier = Modifier.fillMaxWidth().padding(Spacing.medium),
                    )

                is ProductDetailUiState.Expired -> ExpiredProduct(uiState)

                is ProductDetailUiState.Available -> AvailableProduct(uiState, onReserve)
            }
        }
    }
}

@Composable
private fun ExpiredProduct(product: ProductDetailUiState.Expired) {
    Column(
        modifier = Modifier.padding(horizontal = Spacing.medium),
        verticalArrangement = Arrangement.spacedBy(Spacing.small),
    ) {
        Text(text = product.name, style = MaterialTheme.typography.headlineMedium)
        // No prices: the API sends none for an expired product (FTD v3 B-18).
        Text(text = stringResource(Res.string.product_detail_expired))
        // After a 409 the product can turn out to be expired; the message stays visible (US-05).
        product.reserveError?.let { ReserveErrorText(it) }
    }
}

@Composable
private fun ReserveErrorText(error: ErrorMessage) {
    Text(
        text = stringResource(error.text),
        color = MaterialTheme.colorScheme.error,
        // TalkBack reads the message when it appears (NFR-A7).
        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
    )
}

@Composable
private fun AvailableProduct(product: ProductDetailUiState.Available, onReserve: () -> Unit) {
    // LocalLocale is the recommended way to access the locale since Compose 1.13.
    val languageTag = LocalLocale.current.toLanguageTag()

    Column(
        modifier = Modifier.verticalScroll(rememberScrollState()).padding(horizontal = Spacing.medium),
        verticalArrangement = Arrangement.spacedBy(Spacing.medium),
    ) {
        Text(text = product.name, style = MaterialTheme.typography.headlineMedium)

        // A white card with the three prices, as in the design. Every price is shown as the API gives it: the screen
        // calculates nothing (US-07).
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        ) {
            Column(
                modifier = Modifier.padding(Spacing.medium),
                verticalArrangement = Arrangement.spacedBy(Spacing.small),
            ) {
                PriceRow(label = stringResource(Res.string.product_detail_original_price)) {
                    Text(
                        text = formatPrice(product.originalPriceCents, languageTag),
                        textDecoration = TextDecoration.LineThrough,
                    )
                }

                PriceRow(label = stringResource(Res.string.product_detail_discount)) {
                    // The tertiary colour only as a surface with dark text on it (RestpartijenTheme).
                    Surface(
                        color = MaterialTheme.colorScheme.tertiary,
                        contentColor = MaterialTheme.colorScheme.onTertiary,
                        shape = MaterialTheme.shapes.small,
                    ) {
                        Text(
                            text = formatDiscount(product.discountPercentage),
                            modifier = Modifier.padding(horizontal = Spacing.small, vertical = Spacing.small / 2),
                        )
                    }
                }

                HorizontalDivider()

                PriceRow(label = stringResource(Res.string.product_detail_current_price)) {
                    Text(
                        text = formatPrice(product.currentPriceCents, languageTag),
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }

        val reservation = product.reservation
        if (reservation != null) {
            ReservationResult(product, reservation, languageTag)
        } else if (product.canReserve) {
            // Only a LISTED product can be reserved; for any other the button could only give a 409 (US-05).
            PrimaryButton(
                text = stringResource(Res.string.product_detail_reserve),
                onClick = onReserve,
                modifier = Modifier.fillMaxWidth(),
                enabled = !product.isReserving,
            )
        }

        if (product.isReserving) {
            LoadingIndicator()
        }

        product.reserveError?.let { ReserveErrorText(it) }
    }
}

@Composable
private fun ReservationResult(product: ProductDetailUiState.Available, reservation: Reservation, languageTag: String) {
    Column(
        modifier = Modifier.semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
        verticalArrangement = Arrangement.spacedBy(Spacing.small),
    ) {
        Text(
            text = stringResource(Res.string.product_detail_reserved),
            style = MaterialTheme.typography.titleMedium,
        )
        Text(
            text = stringResource(
                Res.string.product_detail_reserved_price,
                formatPrice(reservation.reservedPriceInCents, languageTag),
            ),
        )
        Text(
            text = stringResource(
                Res.string.product_detail_pickup_window,
                formatPickupWindow(product.pickupFrom, product.pickupUntil, languageTag),
            ),
        )
        Text(
            text = stringResource(
                Res.string.product_detail_pickup_before,
                formatDeadline(reservation.expiresAt, languageTag),
            ),
        )
    }
}

// One row of the price card: the label left, the value right. The row is merged for a screen reader, so it reads
// "Oorspronkelijke prijs, €4,80" as one thing instead of two loose texts (NFR-A7).
@Composable
private fun PriceRow(label: String, value: @Composable () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().semantics(mergeDescendants = true) {},
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text = label)
        value()
    }
}

// A number format and not a sentence, so it lives in code like formatPrice and not in strings.xml.
private fun formatDiscount(percentage: Int) = "-$percentage%"
