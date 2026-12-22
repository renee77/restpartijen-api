package nl.restpartijen.app.navigation

import androidx.compose.foundation.layout.RowScope
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable

/**
 * The bar above every screen. It has no state of its own. Only [AppNavigation] fills the slots: the bar is in the one
 * `Scaffold` that all screens share (A-23), so screens do not add their own.
 *
 * @param title the left side. Empty for now: what goes here is still to be agreed (#206).
 * @param actions the buttons on the right, meant for the theme choice (US-15, #205) and logging out (#208). Each button
 * added here must be an `IconButton`, so it is at least 48 dp, with a `contentDescription` on its icon for the screen
 * reader (NFR-A7).
 */
@Composable
fun AppTopBar(title: @Composable () -> Unit = {}, actions: @Composable RowScope.() -> Unit = {}) {
    TopAppBar(title = title, actions = actions)
}
