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
 * The product detail screen (US-07, US-05): the prices as the API gives them and the button to reserve (FTD §5.4).
 * The route only has the id of the product, so the ViewModel loads it itself (K-A1).
 *
 * @param onLoginRequired opens the login screen (K-A3)
 */
@Composable
fun ProductDetailScreen(productId: Long, onBack: () -> Unit, onLoginRequired: () -> Unit) {
    val viewModel = koinViewModel<ProductDetailViewModel> { parametersOf(productId) }
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val reservation by viewModel.reservation.collectAsStateWithLifecycle()
    val reserveError by viewModel.reserveError.collectAsStateWithLifecycle()
    val isReserving by viewModel.isReserving.collectAsStateWithLifecycle()
    val loginRequired by viewModel.loginRequired.collectAsStateWithLifecycle()

    LoginRequiredEffect(
        loginRequired = loginRequired,
        onLoginRequired = onLoginRequired,
        loginHandled = viewModel::loginHandled,
        onShown = viewModel::onShown,
    )

    ProductDetailContent(
        uiState = uiState,
        onRetry = viewModel::load,
        onBack = onBack,
        onReserve = viewModel::reserve,
        reservation = reservation,
        reserveError = reserveError,
        isReserving = isReserving,
    )
}

/** Draws the state it gets; remembers nothing itself, so a test or preview can pass in any state. */
@Composable
fun ProductDetailContent(
    uiState: ProductDetailUiState,
    onRetry: () -> Unit,
    onBack: () -> Unit,
    onReserve: () -> Unit = {},
    reservation: Reservation? = null,
    reserveError: ErrorMessage? = null,
    isReserving: Boolean = false,
) {
    Scaffold { innerPadding ->
        Column(modifier = Modifier.padding(innerPadding)) {
            TextButton(onClick = onBack, modifier = Modifier.padding(horizontal = Spacing.small)) {
                Text(
                    text = "‹ ${stringResource(Res.string.common_back)}",
                    color = MaterialTheme.colorScheme.primary,
                    textDecoration = TextDecoration.Underline,
                )
            }

            when (uiState) {
                ProductDetailUiState.Loading -> LoadingIndicator()

                is ProductDetailUiState.Error ->
                    ErrorNotice(
                        message = stringResource(uiState.message.text),
                        onRetry = if (uiState.canRetry) onRetry else null,
                        modifier = Modifier.fillMaxWidth().padding(Spacing.medium),
                    )

                is ProductDetailUiState.Expired -> ExpiredProduct(uiState, reserveError)

                is ProductDetailUiState.Available ->
                    AvailableProduct(uiState, reservation, reserveError, isReserving, onReserve)
            }
        }
    }
}

@Composable
private fun ExpiredProduct(product: ProductDetailUiState.Expired, reserveError: ErrorMessage?) {
    Column(
        modifier = Modifier.padding(horizontal = Spacing.medium),
        verticalArrangement = Arrangement.spacedBy(Spacing.small),
    ) {
        Text(text = product.name, style = MaterialTheme.typography.headlineMedium)
        // No prices: the API sends none for an expired product (FTD v3 B-18).
        Text(text = stringResource(Res.string.product_detail_expired))
        // After a 409 the product can turn out to be expired; the message stays visible (US-05).
        if (reserveError != null) {
            ReserveErrorText(reserveError)
        }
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
private fun AvailableProduct(
    product: ProductDetailUiState.Available,
    reservation: Reservation?,
    reserveError: ErrorMessage?,
    isReserving: Boolean,
    onReserve: () -> Unit,
) {
    val languageTag = LocalLocale.current.toLanguageTag()

    Column(
        modifier = Modifier.verticalScroll(rememberScrollState()).padding(horizontal = Spacing.medium),
        verticalArrangement = Arrangement.spacedBy(Spacing.medium),
    ) {
        Text(text = product.name, style = MaterialTheme.typography.headlineMedium)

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

        if (reservation == null) {
            PrimaryButton(
                text = stringResource(Res.string.product_detail_reserve),
                onClick = onReserve,
                modifier = Modifier.fillMaxWidth(),
                enabled = !isReserving,
            )
        } else {
            ReservationResult(product, reservation, languageTag)
        }

        if (isReserving) {
            LoadingIndicator()
        }

        if (reserveError != null) {
            ReserveErrorText(reserveError)
        }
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
