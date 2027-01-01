package nl.restpartijen.app.core.route

import kotlinx.serialization.Serializable

/**
 * Opens the form to place a batch (US-01, #158): the button in My offer puts it on the back stack. It has no arguments:
 * the supplier comes from the session (K-A4).
 */
@Serializable // Lets Navigation 3 save the back stack, so it survives rotation.
data object AddProductRoute : AppRoute
