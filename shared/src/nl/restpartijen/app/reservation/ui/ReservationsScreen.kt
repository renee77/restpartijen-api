package nl.restpartijen.app.reservation.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import nl.restpartijen.app.core.route.LoginRequiredEffect
import nl.restpartijen.app.core.theme.Spacing
import nl.restpartijen.app.core.ui.ErrorNotice
import nl.restpartijen.app.core.ui.LoadingIndicator
import nl.restpartijen.app.core.ui.PrimaryButton
import nl.restpartijen.app.core.ui.SecondaryButton
import nl.restpartijen.app.core.ui.formatPickupWindow
import nl.restpartijen.app.core.ui.formatPrice
import nl.restpartijen.app.reservation.data.OwnReservation
import nl.restpartijen.core.reservation.model.ReservationStatus
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import shared.generated.resources.Res
import shared.generated.resources.common_ok
import shared.generated.resources.reservations_cancel
import shared.generated.resources.reservations_cancel_description
import shared.generated.resources.reservations_cancel_keep
import shared.generated.resources.reservations_cancel_text
import shared.generated.resources.reservations_cancel_title
import shared.generated.resources.reservations_empty
import shared.generated.resources.reservations_pickup_window
import shared.generated.resources.reservations_price
import shared.generated.resources.reservations_product_gone
import shared.generated.resources.reservations_product_not_loaded
import shared.generated.resources.reservations_status_active
import shared.generated.resources.reservations_status_collected
import shared.generated.resources.reservations_status_lapsed

/**
 * My reservations (US-06, FTD §5.5): the own reservations, the newest first, where an active one can be cancelled.
 * Needs a login (K-A3).
 *
 * @param onLoginRequired opens the login screen; the navigation decides where that is
 * @param onRefreshFailed tells the user that the list may be out of date; the navigation has the snackbar for that
 */
@Composable
fun ReservationsScreen(onLoginRequired: () -> Unit, onRefreshFailed: () -> Unit = {}) {
    val viewModel = koinViewModel<ReservationsViewModel>()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val loginRequired by viewModel.loginRequired.collectAsStateWithLifecycle()

    // Its onShown also loads the list, each time the screen is shown.
    LoginRequiredEffect(
        loginRequired = loginRequired,
        onLoginRequired = onLoginRequired,
        loginHandled = viewModel::loginHandled,
        onShown = viewModel::onShown,
    )

    val currentOnRefreshFailed by rememberUpdatedState(onRefreshFailed)
    LaunchedEffect(uiState.refreshFailed) {
        if (uiState.refreshFailed) {
            currentOnRefreshFailed()
            viewModel.refreshFailureShown()
        }
    }

    ReservationsContent(
        uiState = uiState,
        onRetry = viewModel::load,
        onCancel = viewModel::cancel,
        onDismissCancelError = viewModel::dismissCancelError,
    )
}

/**
 * Draws [uiState]. Remembers only which reservation the user is asked about, so a test can pass in any state.
 *
 * @param onRetry loads the list again; only offered when the error allows it ([ReservationList.Error.canRetry])
 * @param onCancel called with the id of the reservation, after the user has confirmed
 * @param onDismissCancelError closes the message about a cancel that failed
 */
@Composable
fun ReservationsContent(
    uiState: ReservationsUiState,
    onRetry: () -> Unit,
    onCancel: (Long) -> Unit,
    onDismissCancelError: () -> Unit,
) {
    // Saved, so the question survives a rotation.
    var askingId by rememberSaveable { mutableStateOf<Long?>(null) }

    Column(modifier = Modifier.fillMaxSize()) {
        // Above the list and not in it: there it could be scrolled out of sight.
        uiState.cancelError?.let { CancelErrorNotice(stringResource(it.text), onDismissCancelError) }

        when (val list = uiState.list) {
            ReservationList.Loading -> LoadingIndicator(modifier = Modifier.padding(Spacing.large))

            is ReservationList.Error -> ErrorNotice(
                message = stringResource(list.message.text),
                onRetry = if (list.canRetry) onRetry else null,
                modifier = Modifier.fillMaxWidth().padding(Spacing.medium),
            )

            is ReservationList.Loaded -> ReservationCards(
                reservations = list.reservations,
                canCancel = uiState.cancellingId == null,
                onAskCancel = { askingId = it },
            )
        }
    }

    // Looked up in the list: while the question is open, a refresh can show that the reservation has ended.
    val asking = (uiState.list as? ReservationList.Loaded)?.reservations
        ?.find { it.id == askingId && it.status == ReservationStatus.ACTIVE }
    if (asking != null) {
        CancelDialog(
            productName = asking.productName(),
            price = if (asking.productLoadFailed) asking.priceText(LocalLocale.current.toLanguageTag()) else null,
            onConfirm = {
                askingId = null
                onCancel(asking.id)
            },
            onDismiss = { askingId = null },
        )
    }
}

@Composable
private fun ReservationCards(reservations: List<OwnReservation>, canCancel: Boolean, onAskCancel: (Long) -> Unit) {
    // Price and pickup window follow the language of the device, like the texts from strings.xml.
    val languageTag = LocalLocale.current.toLanguageTag()
    val listState = rememberLazyListState()
    ShowNewReservation(newestId = reservations.firstOrNull()?.id, listState = listState)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        state = listState,
        contentPadding = PaddingValues(Spacing.medium),
        verticalArrangement = Arrangement.spacedBy(Spacing.small),
    ) {
        if (reservations.isEmpty()) item { Text(stringResource(Res.string.reservations_empty)) }
        items(reservations, key = { it.id }) { reservation ->
            ReservationCard(reservation, languageTag, canCancel, onAskCancel = { onAskCancel(reservation.id) })
        }
    }
}

/**
 * Scrolls to the top when the list has a newer reservation than before. The LazyColumn holds on to the card that was
 * the first one, so a reservation that was just made would end up above it, out of sight.
 */
@Composable
private fun ShowNewReservation(newestId: Long?, listState: LazyListState) {
    // Saved, because the user makes a reservation on another screen, while this one is not shown.
    var shownNewestId by rememberSaveable { mutableStateOf(newestId) }

    LaunchedEffect(newestId) {
        val shown = shownNewestId
        shownNewestId = newestId
        // Only for a higher id: after cancelling the first one, the list stays where it is. This assumes that a higher
        // id is a newer reservation. The server sorts on reservedAt, which in practice gives the same order.
        if (newestId != null && shown != null && newestId > shown) listState.scrollToItem(0)
    }
}

@Composable
private fun ReservationCard(
    reservation: OwnReservation,
    languageTag: String,
    canCancel: Boolean,
    onAskCancel: () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
        Column(
            modifier = Modifier.padding(Spacing.medium),
            verticalArrangement = Arrangement.spacedBy(Spacing.small),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.medium)) {
                // Takes the width the label leaves, so a long name cannot push the label off the card.
                ReservationText(reservation, languageTag, modifier = Modifier.weight(1f))
                ReservationStatusLabel(reservation.status)
            }
            // Only an active reservation can be cancelled; the server refuses the others with a 409.
            if (reservation.status == ReservationStatus.ACTIVE) {
                val name = reservation.productName()
                // Without a name, the price tells the buttons on the cards apart.
                val label = if (reservation.productLoadFailed) "$name, ${reservation.priceText(languageTag)}" else name
                val description = stringResource(Res.string.reservations_cancel_description, label)
                SecondaryButton(
                    text = stringResource(Res.string.reservations_cancel),
                    onClick = onAskCancel,
                    modifier = Modifier.fillMaxWidth().semantics { contentDescription = description },
                    enabled = canCancel,
                )
            }
        }
    }
}

/** The name of the product, or why there is none: it could not be loaded, or was removed from the platform. */
@Composable
private fun OwnReservation.productName(): String = when {
    product != null -> product.name
    productLoadFailed -> stringResource(Res.string.reservations_product_not_loaded)
    else -> stringResource(Res.string.reservations_product_gone)
}

@Composable
private fun OwnReservation.priceText(languageTag: String): String =
    stringResource(Res.string.reservations_price, formatPrice(reservedPriceCents, languageTag))

@Composable
private fun ReservationText(reservation: OwnReservation, languageTag: String, modifier: Modifier) {
    val product = reservation.product
    Column(modifier = modifier) {
        Text(
            text = reservation.productName(),
            style = MaterialTheme.typography.titleMedium,
        )
        Text(
            text = reservation.priceText(languageTag),
            style = MaterialTheme.typography.bodyMedium,
        )
        if (product != null) {
            Text(
                text = stringResource(
                    Res.string.reservations_pickup_window,
                    formatPickupWindow(product.pickupFrom, product.pickupUntil, languageTag),
                ),
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}

/** The status in a coloured label. Only the active one has the strong colour: that one still has to be picked up. */
@Composable
private fun ReservationStatusLabel(status: ReservationStatus) {
    val text = when (status) {
        ReservationStatus.ACTIVE -> Res.string.reservations_status_active

        ReservationStatus.COLLECTED -> Res.string.reservations_status_collected

        ReservationStatus.LAPSED -> Res.string.reservations_status_lapsed

        // Never in the list: the repository leaves it out.
        ReservationStatus.CANCELLED -> return
    }
    val colors = MaterialTheme.colorScheme
    val isActive = status == ReservationStatus.ACTIVE
    Surface(
        color = if (isActive) colors.primary else colors.secondaryContainer,
        contentColor = if (isActive) colors.onPrimary else colors.onSecondaryContainer,
        shape = MaterialTheme.shapes.small,
    ) {
        Text(
            text = stringResource(text),
            style = MaterialTheme.typography.labelMedium,
            modifier = Modifier.padding(horizontal = Spacing.small, vertical = Spacing.small / 2),
        )
    }
}

/** Why the cancel failed. Stays until the user closes it, because the list below it changes at the same moment. */
@Composable
private fun CancelErrorNotice(message: String, onDismiss: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier = Modifier.fillMaxWidth().padding(start = Spacing.medium, top = Spacing.medium, end = Spacing.medium),
        color = colors.errorContainer,
        contentColor = colors.onErrorContainer,
        shape = MaterialTheme.shapes.small,
    ) {
        Row(
            modifier = Modifier.padding(Spacing.medium),
            horizontalArrangement = Arrangement.spacedBy(Spacing.medium),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = message,
                // A screen reader reads it out when it appears.
                modifier = Modifier.weight(1f).semantics { liveRegion = LiveRegionMode.Polite },
            )
            PrimaryButton(text = stringResource(Res.string.common_ok), onClick = onDismiss)
        }
    }
}

/**
 * Asks before the cancel, because the API cannot undo it. Names the product, so the user notices a tap on the wrong card.
 * Back or a tap outside keeps the reservation.
 *
 * @param price the text with the reserved price, when the product did not load and its name says nothing; else null
 */
@Composable
private fun CancelDialog(productName: String, price: String?, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        // The title is in here too, so that it scrolls along: in landscape with a large font, a title of its own and the
        // buttons leave no height for the text.
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(Spacing.small),
            ) {
                Text(
                    text = stringResource(Res.string.reservations_cancel_title),
                    modifier = Modifier.semantics { heading() },
                    color = MaterialTheme.colorScheme.onSurface,
                    style = MaterialTheme.typography.headlineSmall,
                )
                Text(text = productName, style = MaterialTheme.typography.titleMedium)
                if (price != null) Text(price)
                Text(stringResource(Res.string.reservations_cancel_text))
            }
        },
        // One row for both buttons, as in the dialog of My offer. With a large font the second one goes below the first.
        confirmButton = {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(Spacing.small, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(Spacing.small),
            ) {
                SecondaryButton(text = stringResource(Res.string.reservations_cancel_keep), onClick = onDismiss)
                PrimaryButton(text = stringResource(Res.string.reservations_cancel), onClick = onConfirm)
            }
        },
    )
}
