package nl.restpartijen.app.navigation

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarVisuals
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
 * dark theme. [ErrorSnackbarVisuals] make it red, so a failure does not look like a success. Only [AppNavigation] calls
 * it, in the one `Scaffold` that all screens share. It has no button, because no message needs one yet.
 */
@Composable
fun AppSnackbar(visuals: SnackbarVisuals) {
    val isError = visuals is ErrorSnackbarVisuals
    val colors = MaterialTheme.colorScheme
    Snackbar(
        modifier = Modifier.padding(Spacing.medium),
        containerColor = if (isError) colors.error else colors.snackbar,
        contentColor = if (isError) colors.onError else colors.onSnackbar,
    ) {
        // As wide as the bar, because TextAlign centres the text inside its own width.
        Text(text = visuals.message, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
    }
}

/**
 * Pass this to `showSnackbar` instead of a text when something failed, such as logging out (#208). Apart from the
 * colour it equals a snackbar with only a text. An error that belongs to a field or a form stays on the screen itself,
 * because a snackbar disappears.
 */
class ErrorSnackbarVisuals(override val message: String) : SnackbarVisuals {
    override val actionLabel: String? = null
    override val withDismissAction: Boolean = false
    override val duration: SnackbarDuration = SnackbarDuration.Short
}
