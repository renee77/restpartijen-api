package nl.restpartijen.app.core.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import org.jetbrains.compose.resources.stringResource
import shared.generated.resources.Res
import shared.generated.resources.common_retry

/**
 * Shared error state (FTD §5.8): [message], with a retry button when there is something to retry.
 * [message] is a text from strings.xml, never the server's message (FTD §11.2).
 *
 * @param onRetry called when the user taps "Opnieuw". Pass null when trying again cannot help, such as after a
 *   403: the button is then left out. FTD §11.2 only asks for the button after a 5xx and a network error. There
 *   is no default value, so every screen makes this choice itself.
 */
@Composable
fun ErrorNotice(message: String, onRetry: (() -> Unit)?, modifier: Modifier = Modifier) {
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text = message)
        if (onRetry != null) {
            Button(onClick = onRetry) { Text(text = stringResource(Res.string.common_retry)) }
        }
    }
}
