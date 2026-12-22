package nl.restpartijen.app.product.ui

import androidx.compose.runtime.Composable

/**
 * The detail screen of one product in My offer: the supplier sees its data and can delete a listed product (#161).
 * It knows no navigation; the caller decides where back and the login lead.
 *
 * @param productId the product to show, from SupplierProductDetailRoute
 * @param onBack leaves this screen
 * @param onLoginRequired opens the login screen
 */
@Composable
fun SupplierProductDetailScreen(productId: Long, onBack: () -> Unit, onLoginRequired: () -> Unit) {
}
