package nl.restpartijen.app.core.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

/**
 * Opens the Reservations screen: the start of the Reservations tab, with the reservations of the user (FTD §8.4).
 * The tab bar puts it at the bottom of that tab's back stack. Without a session the screen reports `loginRequired`,
 * so the navigation puts [LoginRoute] on top (A-27).
 */
@Serializable // Lets Navigation 3 save the back stack, so it survives rotation.
data object ReservationsRoute : NavKey
