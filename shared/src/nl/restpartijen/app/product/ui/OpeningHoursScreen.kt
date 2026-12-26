package nl.restpartijen.app.product.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import nl.restpartijen.app.core.theme.Spacing
import nl.restpartijen.app.core.ui.ErrorNotice
import nl.restpartijen.app.core.ui.LoadingIndicator
import org.jetbrains.compose.resources.stringResource

/**
 * Draws [uiState]; remembers nothing itself, so a test or preview can pass in any state (state hoisting).
 *
 * @param onRetry fetches the week again; only offered when the error allows it ([OpeningHoursUiState.canRetry])
 */
@Composable
fun OpeningHoursContent(uiState: OpeningHoursUiState, onRetry: () -> Unit) {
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
                        DayRow(input)
                    }
                }
            }
        }
    }
}

/** One day of the week. For now only its name; the switch, the times and the message at the day follow in #162. */
@Composable
private fun DayRow(input: DayInput) {
    Row(modifier = Modifier.fillMaxWidth()) {
        Text(text = stringResource(input.day.label()))
    }
}
