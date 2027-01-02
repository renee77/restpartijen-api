package nl.restpartijen.app.reservation.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import nl.restpartijen.app.core.error.ErrorMessage
import nl.restpartijen.app.core.route.LoginRequiredEffect
import nl.restpartijen.app.core.theme.Spacing
import nl.restpartijen.app.core.ui.ErrorNotice
import nl.restpartijen.app.core.ui.LoadingIndicator
import nl.restpartijen.app.core.ui.PrimaryButton
import nl.restpartijen.app.core.ui.formatDeadline
import nl.restpartijen.app.reservation.data.OwnReservation
import nl.restpartijen.core.reservation.model.ReservationStatus
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf
import shared.generated.resources.Res
import shared.generated.resources.check
import shared.generated.resources.reservation_collected_at
import shared.generated.resources.reservation_confirm
import shared.generated.resources.reservation_confirm_dismiss
import shared.generated.resources.reservation_confirm_text
import shared.generated.resources.reservation_confirm_title
import shared.generated.resources.reservations_status_collected

// Large enough to recognise from the other side of a counter.
private val CheckMarkSize = 96.dp

/**
 * Reservation detail (US-11, FTD §5.5): one own reservation, whose pick-up the collector confirms at the supplier.
 * Once collected, this same screen is the confirmation that the supplier can look at. Needs a login (K-A3).
 *
 * @param reservationId the reservation to show, from ReservationDetailRoute
 * @param onLoginRequired opens the login screen; the navigation decides where that is
 */
@Composable
fun ReservationDetailScreen(reservationId: Long, onLoginRequired: () -> Unit) {
    val viewModel = koinViewModel<ReservationDetailViewModel> { parametersOf(reservationId) }
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val loginRequired by viewModel.loginRequired.collectAsStateWithLifecycle()

    // Its onShown also refreshes the reservation, each time the screen is shown.
    LoginRequiredEffect(
        loginRequired = loginRequired,
        onLoginRequired = onLoginRequired,
        loginHandled = viewModel::loginHandled,
        onShown = viewModel::onShown,
    )

    ReservationDetailContent(uiState = uiState, onRetry = viewModel::load, onConfirm = viewModel::confirmPickup)
}

/**
 * Draws [uiState]. Remembers only whether the question is open, so a test can pass in any state.
 *
 * @param onRetry loads the reservation again; only offered when the error allows it ([ReservationDetail.Error.canRetry])
 * @param onConfirm confirms the pick-up, after the user has said yes to the question
 */
@Composable
fun ReservationDetailContent(uiState: ReservationDetailUiState, onRetry: () -> Unit, onConfirm: () -> Unit) {
    when (val detail = uiState.detail) {
        ReservationDetail.Loading -> LoadingIndicator(modifier = Modifier.padding(Spacing.large))

        // Without the message about a confirm: after a 404 that would say the same.
        is ReservationDetail.Error -> ErrorNotice(
            message = stringResource(detail.message.text),
            onRetry = if (detail.canRetry) onRetry else null,
            modifier = Modifier.fillMaxWidth().padding(Spacing.medium),
        )

        is ReservationDetail.Loaded -> if (detail.reservation.status == ReservationStatus.COLLECTED) {
            PickupConfirmation(detail.reservation)
        } else {
            OpenReservation(detail.reservation, uiState.isConfirming, uiState.confirmError, onConfirm)
        }
    }
}

/** A reservation that is not collected: what it is about, and for an active one the button. */
@Composable
private fun OpenReservation(
    reservation: OwnReservation,
    isConfirming: Boolean,
    confirmError: ErrorMessage?,
    onConfirm: () -> Unit,
) {
    // Saved, so the question survives a rotation.
    var asking by rememberSaveable { mutableStateOf(false) }
    val isActive = reservation.status == ReservationStatus.ACTIVE

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(Spacing.medium),
        verticalArrangement = Arrangement.spacedBy(Spacing.medium),
    ) {
        ReservationStatusLabel(reservation.status)
        ReservationText(reservation, LocalLocale.current.toLanguageTag())

        if (confirmError != null) ConfirmErrorNotice(stringResource(confirmError.text))

        // On outside the pickup window too: the clock of the server decides, and that of the phone can be wrong.
        if (isActive) {
            PrimaryButton(
                text = stringResource(Res.string.reservation_confirm),
                onClick = { asking = true },
                modifier = Modifier.fillMaxWidth(),
                enabled = !isConfirming,
            )
        }
    }

    // While the question is open, a refresh can show that the reservation has lapsed.
    if (asking && isActive) {
        ReservationQuestion(
            reservation = reservation,
            title = stringResource(Res.string.reservation_confirm_title),
            text = stringResource(Res.string.reservation_confirm_text),
            confirmText = stringResource(Res.string.reservation_confirm),
            dismissText = stringResource(Res.string.reservation_confirm_dismiss),
            onConfirm = {
                asking = false
                onConfirm()
            },
            onDismiss = { asking = false },
        )
    }
}

/** What the collector shows to the supplier. With the time, so an old confirmation does not pass for a new one. */
@Composable
private fun PickupConfirmation(reservation: OwnReservation) {
    val languageTag = LocalLocale.current.toLanguageTag()
    val colors = MaterialTheme.colorScheme

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(Spacing.large),
        verticalArrangement = Arrangement.spacedBy(Spacing.medium),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Surface(color = colors.primary, contentColor = colors.onPrimary, shape = CircleShape) {
            // No description: the heading below says the same.
            Icon(
                painter = painterResource(Res.drawable.check),
                contentDescription = null,
                modifier = Modifier.padding(Spacing.medium).size(CheckMarkSize),
            )
        }
        Text(
            text = stringResource(Res.string.reservations_status_collected),
            // A screen reader reads it out when it takes the place of the button.
            modifier = Modifier.semantics {
                heading()
                liveRegion = LiveRegionMode.Polite
            },
            style = MaterialTheme.typography.headlineLarge,
        )
        Text(
            text = reservation.productName(),
            style = MaterialTheme.typography.titleLarge,
            textAlign = TextAlign.Center,
        )
        Text(text = reservation.priceText(languageTag), style = MaterialTheme.typography.bodyLarge)
        reservation.collectedAt?.let { collectedAt ->
            Text(
                text = stringResource(Res.string.reservation_collected_at, formatDeadline(collectedAt, languageTag)),
                style = MaterialTheme.typography.bodyLarge,
                textAlign = TextAlign.Center,
            )
        }
    }
}

/** Why the confirm failed. Goes away with the next attempt. */
@Composable
private fun ConfirmErrorNotice(message: String) {
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = colors.errorContainer,
        contentColor = colors.onErrorContainer,
        shape = MaterialTheme.shapes.small,
    ) {
        Text(
            text = message,
            // A screen reader reads it out when it appears.
            modifier = Modifier.padding(Spacing.medium).semantics { liveRegion = LiveRegionMode.Polite },
        )
    }
}
