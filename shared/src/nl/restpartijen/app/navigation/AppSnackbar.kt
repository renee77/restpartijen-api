package nl.restpartijen.app.navigation

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Snackbar
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import nl.restpartijen.app.core.theme.Spacing
import nl.restpartijen.app.core.theme.onSnackbar
import nl.restpartijen.app.core.theme.snackbar

/**
 * A short message at the bottom of the screen, such as after saving: green instead of the almost black default of
 * Material 3, with the text in the middle (decision Eva, 26 Dec). The green is dark in the light theme and light in the
 * dark theme. Only [AppNavigation] calls it, in the one `Scaffold` that all screens share. It has no button, because no
 * message needs one yet.
 */
@Composable
fun AppSnackbar(message: String) {
    Snackbar(
        modifier = Modifier.padding(Spacing.medium),
        containerColor = MaterialTheme.colorScheme.snackbar,
        contentColor = MaterialTheme.colorScheme.onSnackbar,
    ) {
        // As wide as the bar, because TextAlign centres the text inside its own width.
        Text(text = message, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
    }
}
