package nl.restpartijen.app.core.route

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

/**
 * Opens the register screen on top of the login screen (US-13). After a successful registration the user is logged
 * in, so the navigation removes both screens and the user is back where the login was asked for (K-A3).
 */
@Serializable // Lets Navigation 3 save the back stack, so it survives rotation.
data object RegisterRoute : NavKey
