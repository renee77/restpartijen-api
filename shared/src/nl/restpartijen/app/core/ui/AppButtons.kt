package nl.restpartijen.app.core.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource

// Material 3 makes buttons fully round and 40 dp high, and the theme cannot change that. Lonneke's design has
// 8 dp corners and higher buttons, so every screen uses these two instead of Button and OutlinedButton.
// 48 dp is also the minimum touch target of NFR-A7; the design measures about 50 dp.
private val ButtonMinHeight = 48.dp

/**
 * The main action of a screen, such as "Inloggen": filled with the primary colour.
 *
 * @param enabled false turns the button grey and makes it ignore taps; the screen itself says why it is off
 */
@Composable
fun PrimaryButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    Button(
        onClick = onClick,
        modifier = modifier.heightIn(min = ButtonMinHeight),
        enabled = enabled,
        shape = MaterialTheme.shapes.small,
    ) {
        Text(text = text)
    }
}

/**
 * A second choice next to the main action, such as "Niet nu": border and text in the secondary colour, which is dark
 * green in the light theme and off-white in the dark one.
 *
 * @param enabled false turns the button grey and makes it ignore taps; the screen itself says why it is off
 * @param trailingIcon drawn after the text, such as an arrow for a button that opens a choice; decoration only, so a
 * screen reader skips it
 */
@Composable
fun SecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    trailingIcon: DrawableResource? = null,
) {
    OutlinedButton(
        onClick = onClick,
        modifier = modifier.heightIn(min = ButtonMinHeight),
        enabled = enabled,
        shape = MaterialTheme.shapes.small,
        // Material turns only its own default border grey, so a border of our own has to do that itself.
        border = if (enabled) {
            BorderStroke(1.dp, MaterialTheme.colorScheme.secondary)
        } else {
            ButtonDefaults.outlinedButtonBorder(enabled = false)
        },
        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.secondary),
    ) {
        Text(text = text)

        if (trailingIcon != null) {
            Icon(painter = painterResource(trailingIcon), contentDescription = null)
        }
    }
}
