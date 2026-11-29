package nl.restpartijen.app

import androidx.compose.runtime.Composable
import nl.restpartijen.app.core.theme.RestpartijenTheme
import nl.restpartijen.app.navigation.AppNavigation

@Composable
fun App() {
    RestpartijenTheme {
        AppNavigation()
    }
}
