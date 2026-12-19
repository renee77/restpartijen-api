package nl.restpartijen.app.core.route

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState

/**
 * The screen half of K-A3 (A-27, ADR-13, FTD §8.5): the steps that a screen with a [LoginRetry] in its ViewModel has to
 * take. Call it once at the top of the screen, with the values of that ViewModel:
 *
 * ```
 * LoginRequiredEffect(
 *     loginRequired = uiState.loginRequired,
 *     onLoginRequired = onLoginRequired,
 *     loginHandled = viewModel::loginHandled,
 *     onShown = viewModel::onShown,
 * )
 * ```
 *
 * - Step 4: each time the screen enters the composition, it calls [onShown]. That includes coming back from the login
 *   screen, because the screen leaves the composition while LoginRoute is on top; the ViewModel then drops an action
 *   whose login was not finished (#106).
 * - Step 2: when [loginRequired] is true, it calls [onLoginRequired] and then [loginHandled], in that order. Without
 *   [loginHandled], LoginRoute would be added again on the next recomposition or rotation.
 *
 * One place for these calls, so no screen can forget one (#209, #214). The effect draws nothing.
 *
 * The callbacks go through rememberUpdatedState: an effect keeps the lambda it started with, so without it a screen
 * that recomposes with a new lambda would still call the old one. See
 * [Side-effects in Compose](https://developer.android.com/develop/ui/compose/side-effects).
 *
 * @param loginRequired the ViewModel's `loginRequired` (from [LoginRetry.loginRequired], in its UiState)
 * @param onLoginRequired opens the login screen; the navigation decides where that is
 * @param loginHandled the ViewModel's `loginHandled()`, which forwards to [LoginRetry.loginHandled]
 * @param onShown the ViewModel's `onShown()`, which forwards to [LoginRetry.onShown]
 */
@Composable
fun LoginRequiredEffect(
    loginRequired: Boolean,
    onLoginRequired: () -> Unit,
    loginHandled: () -> Unit,
    onShown: () -> Unit,
) {
    val currentOnLoginRequired by rememberUpdatedState(onLoginRequired)
    val currentLoginHandled by rememberUpdatedState(loginHandled)
    val currentOnShown by rememberUpdatedState(onShown)

    // Step 4: Unit as key, so it runs once each time the screen enters the composition, not on every recomposition.
    LaunchedEffect(Unit) { currentOnShown() }

    // Step 2: open the login, then tell the ViewModel.
    LaunchedEffect(loginRequired) {
        if (loginRequired) {
            currentOnLoginRequired()
            currentLoginHandled()
        }
    }
}
