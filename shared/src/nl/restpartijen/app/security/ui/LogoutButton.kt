package nl.restpartijen.app.security.ui

import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import shared.generated.resources.Res
import shared.generated.resources.logout
import shared.generated.resources.logout_icon

/**
 * The logout button in the actions of the top app bar, next to the theme choice (#208, US-12). Every role gets it.
 * It has no state of its own, so a test can pass in any value.
 *
 * @param sessionActive whether somebody is logged in. Without a session nothing is drawn.
 * @param onLogout what a tap does.
 */
@Composable
fun LogoutButton(sessionActive: Boolean, onLogout: () -> Unit) {
    if (sessionActive) {
        IconButton(onClick = onLogout) {
            Icon(
                painter = painterResource(Res.drawable.logout_icon),
                contentDescription = stringResource(Res.string.logout),
            )
        }
    }
}
