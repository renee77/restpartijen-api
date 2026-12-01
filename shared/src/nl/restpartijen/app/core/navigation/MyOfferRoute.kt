package nl.restpartijen.app.core.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

/**
 * Opens the My offer screen: the start of the My offer tab, with the products of the supplier (FTD §8.4, K-A4).
 * The tab bar puts it at the bottom of that tab's back stack, and hides the tab for a collector. A hidden tab is no
 * security; the API decides (§16.2). Without a session the screen reports `loginRequired`, so the navigation puts
 * [LoginRoute] on top (A-27).
 */
@Serializable // Lets Navigation 3 save the back stack, so it survives rotation.
data object MyOfferRoute : NavKey
