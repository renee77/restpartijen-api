package nl.restpartijen.app.core.theme

import androidx.compose.foundation.layout.Box
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import shared.generated.resources.Res
import shared.generated.resources.check
import shared.generated.resources.contrast
import shared.generated.resources.theme_choose
import shared.generated.resources.theme_dark
import shared.generated.resources.theme_light
import shared.generated.resources.theme_system

/**
 * The theme icon for the top app bar, with a menu of the three choices (US-15).
 *
 * @param themeMode the current choice; it has a check mark in the menu
 * @param onThemeModeChange called with the choice that the user taps
 */
@Composable
fun ThemeMenu(themeMode: ThemeMode, onThemeModeChange: (ThemeMode) -> Unit) {
    var expanded by remember { mutableStateOf(false) }

    // The menu opens next to its parent, so the Box keeps it at the icon.
    Box {
        IconButton(onClick = { expanded = true }) {
            Icon(painterResource(Res.drawable.contrast), contentDescription = stringResource(Res.string.theme_choose))
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            ThemeMode.entries.forEach { mode ->
                val isCurrent = mode == themeMode
                DropdownMenuItem(
                    text = { Text(stringResource(mode.label)) },
                    onClick = {
                        expanded = false
                        onThemeModeChange(mode)
                    },
                    // The screen reader hears "selected", so the check mark needs no description of its own.
                    modifier = Modifier.semantics { selected = isCurrent },
                    trailingIcon = {
                        if (isCurrent) Icon(painterResource(Res.drawable.check), contentDescription = null)
                    },
                )
            }
        }
    }
}

private val ThemeMode.label: StringResource
    get() = when (this) {
        ThemeMode.SYSTEM -> Res.string.theme_system
        ThemeMode.LIGHT -> Res.string.theme_light
        ThemeMode.DARK -> Res.string.theme_dark
    }
