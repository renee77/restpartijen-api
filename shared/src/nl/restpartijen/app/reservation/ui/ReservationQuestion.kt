package nl.restpartijen.app.reservation.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import nl.restpartijen.app.core.theme.Spacing
import nl.restpartijen.app.core.ui.PrimaryButton
import nl.restpartijen.app.core.ui.SecondaryButton
import nl.restpartijen.app.reservation.data.OwnReservation

/**
 * Asks before something that the API cannot undo: cancelling a reservation, or confirming its pick-up. Names the
 * product, so the user notices a tap on the wrong one. When the product did not load, the
 * price tells which one it is. Back or a tap outside is a no.
 */
@Composable
internal fun ReservationQuestion(
    reservation: OwnReservation,
    title: String,
    text: String,
    confirmText: String,
    dismissText: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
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
                    text = title,
                    modifier = Modifier.semantics { heading() },
                    color = MaterialTheme.colorScheme.onSurface,
                    style = MaterialTheme.typography.headlineSmall,
                )
                Text(text = reservation.productName(), style = MaterialTheme.typography.titleMedium)
                if (reservation.productLoadFailed) Text(reservation.priceText(LocalLocale.current.toLanguageTag()))
                Text(text)
            }
        },
        // One row for both buttons, as in the dialog of My offer. With a large font the second one goes below the first.
        confirmButton = {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(Spacing.small, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(Spacing.small),
            ) {
                SecondaryButton(text = dismissText, onClick = onDismiss)
                PrimaryButton(text = confirmText, onClick = onConfirm)
            }
        },
    )
}
