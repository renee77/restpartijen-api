package nl.restpartijen.app

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import nl.restpartijen.app.core.theme.RestpartijenTheme
import nl.restpartijen.app.core.theme.ThemeViewModel
import nl.restpartijen.app.core.theme.isDark
import nl.restpartijen.app.navigation.AppNavigation
import nl.restpartijen.app.reservation.ui.LocationPermission
import org.koin.compose.viewmodel.koinViewModel

/**
 * @param permissionGate wraps the app content, so a platform can hold it back
 * until a permission is granted. By default the content shows directly.
 * @param onDarkThemeChange called at the start and after every change with whether the app is dark, so a platform can
 * adapt what Compose does not draw, such as the icons in the status bar (US-15).
 * Always call it once the theme is known: Android shows its start screen until then (see MainActivity).
 * @param locationPermission whether Discover may use the location, and how to ask for it (US-04). By
 * default there is no permission, so Discover shows no distances.
 */
@Composable
fun App(
    permissionGate: @Composable (content: @Composable () -> Unit) -> Unit = { content -> content() },
    onDarkThemeChange: (Boolean) -> Unit = {},
    locationPermission: @Composable () -> LocationPermission = { LocationPermission(isGranted = false) },
) {
    val themeViewModel = koinViewModel<ThemeViewModel>()
    val savedThemeMode by themeViewModel.themeMode.collectAsStateWithLifecycle()
    // Draws nothing for the short time it takes to read the choice, so the app never starts in the wrong theme.
    val themeMode = savedThemeMode ?: return

    val darkTheme = themeMode.isDark(deviceIsDark = isSystemInDarkTheme())
    val currentOnDarkThemeChange by rememberUpdatedState(onDarkThemeChange)
    LaunchedEffect(darkTheme) { currentOnDarkThemeChange(darkTheme) }

    RestpartijenTheme(darkTheme = darkTheme) {
        permissionGate {
            AppNavigation(
                themeMode = themeMode,
                onThemeModeChange = themeViewModel::choose,
                locationPermission = locationPermission,
            )
        }
    }
}
