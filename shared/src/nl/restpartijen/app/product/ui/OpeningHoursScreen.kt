package nl.restpartijen.app.product.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.semantics.Role
import kotlinx.datetime.DayOfWeek
import nl.restpartijen.app.core.theme.Spacing
import nl.restpartijen.app.core.ui.ErrorNotice
import nl.restpartijen.app.core.ui.LoadingIndicator
import nl.restpartijen.app.core.ui.formatTime
import org.jetbrains.compose.resources.stringResource
import shared.generated.resources.Res
import shared.generated.resources.opening_hours_closed

/**
 * Draws [uiState]; remembers nothing itself, so a test or preview can pass in any state (state hoisting).
 *
 * @param onRetry fetches the week again; only offered when the error allows it ([OpeningHoursUiState.canRetry])
 * @param onOpenChanges called with the day and the new position of its switch: true for open
 */
@Composable
fun OpeningHoursContent(
    uiState: OpeningHoursUiState,
    onRetry: () -> Unit,
    onOpenChanges: (DayOfWeek, Boolean) -> Unit,
) {
    // LocalLocale is state, so a change of language while the screen is open redraws the times.
    val languageTag = LocalLocale.current.toLanguageTag()

    Scaffold { innerPadding ->
        Box(modifier = Modifier.padding(innerPadding)) {
            when {
                uiState.loading -> LoadingIndicator()

                uiState.days.isEmpty() && uiState.error != null -> ErrorNotice(
                    message = stringResource(uiState.error.text),
                    onRetry = if (uiState.canRetry) onRetry else null,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(Spacing.medium),
                )

                else -> Column(
                    modifier = Modifier
                        .verticalScroll(rememberScrollState())
                        .padding(Spacing.medium),
                    verticalArrangement = Arrangement.spacedBy(Spacing.medium),
                ) {
                    // About the week as a whole; a message about one day stands at that day. No retry button: saving
                    // again is the way to try again.
                    if (uiState.error != null) {
                        ErrorNotice(
                            message = stringResource(uiState.error.text),
                            onRetry = null,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }

                    for (input in uiState.days) {
                        // The row only knows on or off; here the day is added to it.
                        DayRow(input, languageTag, onOpenChanges = { open -> onOpenChanges(input.day, open) })
                    }
                }
            }
        }
    }
}

/**
 * One day of the week: its name with the switch, and below that its times or "Gesloten". A message about this day
 * stands at the bottom.
 *
 * @param languageTag the language of the device, for the notation of the times
 * @param onOpenChanges called with the new position of the switch: true for open
 */
@Composable
private fun DayRow(input: DayInput, languageTag: String, onOpenChanges: (Boolean) -> Unit) {
    Column {
        // The tap is on the row and not on the switch: the name can be tapped too, and TalkBack reads it with the
        // switch. The padding comes after toggleable, so it belongs to the area to tap (48 dp high).
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .toggleable(
                    value = input.open,
                    role = Role.Switch,
                    onValueChange = onOpenChanges,
                )
                .padding(vertical = Spacing.small),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Takes the width that the switch leaves over, so the switch stands at the end of the row.
            Text(text = stringResource(input.day.label()), modifier = Modifier.weight(1f))

            Switch(checked = input.open, onCheckedChange = null)
        }

        // Below the name and not next to it, so the times still fit with a large font.
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.small)) {
            if (input.open) {
                Text(text = formatTime(input.opensAt, languageTag))
                Text(text = "–")
                Text(text = formatTime(input.closesAt, languageTag))
            } else {
                Text(text = stringResource(Res.string.opening_hours_closed))
            }
        }

        if (input.error != null) {
            Text(
                text = stringResource(input.error),
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}
