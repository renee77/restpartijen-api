package nl.restpartijen.app.core.route

import kotlinx.serialization.Serializable

/**
 * Opens the detail screen of one product of the supplier (FTD §8.4): a tap in My offer puts it on the back stack.
 * The detail screen reads [productId] and loads the product itself, so it shows the current status.
 */
@Serializable // Lets Navigation 3 save the back stack, so it survives rotation.
data class SupplierProductDetailRoute(val productId: Long) : AppRoute
