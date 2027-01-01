package nl.restpartijen.app.reservation.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import nl.restpartijen.app.core.theme.Spacing
import nl.restpartijen.app.core.ui.PrimaryButton
import nl.restpartijen.app.core.ui.SecondaryButton
import org.jetbrains.compose.resources.stringResource
import shared.generated.resources.Res
import shared.generated.resources.discover_location_where
import shared.generated.resources.discover_location_why
import shared.generated.resources.discover_show_distance
import shared.generated.resources.permission_ask_again
import shared.generated.resources.permission_not_now

/**
 * Explains why Discover wants the location, before the first question and after a refusal (FTD §15). A card in the list
 * and not a whole screen, because everything except the distance works without it.
 */
@Composable
internal fun LocationNotice(kind: LocationNoticeKind, onAsk: () -> Unit, onNotNow: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
        Column(
            modifier = Modifier.padding(Spacing.medium),
            verticalArrangement = Arrangement.spacedBy(Spacing.small),
        ) {
            Text(stringResource(Res.string.discover_location_why), style = MaterialTheme.typography.bodyMedium)
            if (kind == LocationNoticeKind.TURN_ON_IN_SETTINGS) {
                Text(stringResource(Res.string.discover_location_where), style = MaterialTheme.typography.bodyMedium)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.medium)) {
                // No question left to ask when Android no longer shows it.
                val askText = when (kind) {
                    LocationNoticeKind.NOT_ASKED_YET -> Res.string.discover_show_distance
                    LocationNoticeKind.CAN_ASK_AGAIN -> Res.string.permission_ask_again
                    LocationNoticeKind.TURN_ON_IN_SETTINGS -> null
                }
                if (askText != null) {
                    PrimaryButton(
                        text = stringResource(askText),
                        onClick = onAsk,
                        modifier = Modifier.weight(1f),
                    )
                }
                SecondaryButton(
                    text = stringResource(Res.string.permission_not_now),
                    onClick = onNotNow,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}
