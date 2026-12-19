package nl.restpartijen.app.core.route

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState

/**
 * The screen part of K-A3 (FTD §8.5) for a ViewModel with a [LoginRetry]. Calls [onShown] each time the screen is
 * shown, and when [loginRequired] is true, [onLoginRequired] and then [loginHandled]. Draws nothing.
 *
 * @param onLoginRequired opens the login screen
 */
@Composable
fun LoginRequiredEffect(
    loginRequired: Boolean,
    onLoginRequired: () -> Unit,
    loginHandled: () -> Unit,
    onShown: () -> Unit,
) {
    // A running effect keeps the lambdas it started with; these always hold the newest ones.
    val currentOnLoginRequired by rememberUpdatedState(onLoginRequired)
    val currentLoginHandled by rememberUpdatedState(loginHandled)
    val currentOnShown by rememberUpdatedState(onShown)

    // Unit as key: runs once each time the screen enters the composition, not on every recomposition.
    LaunchedEffect(Unit) { currentOnShown() }

    // Open the login first, then tell the ViewModel, so it never thinks the login opened when it did not.
    LaunchedEffect(loginRequired) {
        if (loginRequired) {
            currentOnLoginRequired()
            currentLoginHandled()
        }
    }
}
