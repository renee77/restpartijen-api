package nl.restpartijen.app.product.data

import kotlinx.coroutines.flow.Flow
import nl.restpartijen.app.core.network.ApiResult
import nl.restpartijen.core.Allergen

/** The products of a supplier. A ViewModel only knows this interface, so its test can use a fake (FTD §8.2). */
interface ProductRepository {
    /**
     * Asks the API for a suggestion for [barcode] after a scan (US-02). An error of the API or the network is a
     * Failure, not an exception (A-22). Only an answer the app cannot read throws, such as an allergen it does not
     * know: that is a programming error (see [Allergen]).
     */
    suspend fun lookup(barcode: String): ApiResult<ProductLookup>

    /**
     * Asks the API for the current offer of the supplier with [supplierId], for My offer (US-03). The API gives only
     * its LISTED and RESERVED products that have not expired, each with a current price. A product without one is a
     * programming error and throws (see toSupplierProduct, #213). A supplier without products gives an empty list;
     * an unknown supplier, or an error of the API or the network, is a Failure, not an exception (A-22).
     */
    suspend fun getSupplierProducts(supplierId: Long): ApiResult<List<SupplierProduct>>

    /**
     * The offer of the supplier with [supplierId] as it changes, for My offer (US-03, #161). Gives nothing until
     * [refreshSupplierProducts] has fetched the offer once; after that the current list, and a new one after each
     * change. Never asks the API itself.
     */
    fun getSupplierProductsStream(supplierId: Long): Flow<List<SupplierProduct>>

    /**
     * Fetches the offer of the supplier with [supplierId] from the API again; [getSupplierProductsStream] then gives
     * the new list. The result only tells whether that worked. An unknown supplier, or an error of the API or the
     * network, is a Failure, not an exception (A-22), and leaves the last list as it was. A product without a current
     * price is a programming error and throws (see toSupplierProduct, #213).
     */
    suspend fun refreshSupplierProducts(supplierId: Long): ApiResult<Unit>

    /**
     * Asks the API for one product with every field, for the detail screen of My offer (US-03, #161). The screen gets
     * only the [productId] from its route (K-A1), so it fetches the product itself. A product that expired after the
     * list was loaded comes as EXPIRED without a current price; that is a normal answer. A LISTED or RESERVED product
     * without a current price is a programming error and throws (#213). A product deleted in the meantime (404), or
     * an error of the API or the network, is a Failure, not an exception (A-22).
     */
    suspend fun getProduct(productId: Long): ApiResult<SupplierProductDetail>

    /**
     * Deletes the product with [productId] of the supplier who is logged in (US-03, FTD v3 §5.3). Only a LISTED product
     * can be deleted; the API checks that, and that the product belongs to this supplier. Success has no content: the
     * API answers 204. Every refusal is a Failure, not an exception (A-22): 404 when the product is gone, 403 when it
     * belongs to another supplier, 409 when it is no longer LISTED, and 401 without a valid login, which the ViewModel
     * passes to LoginRetry (K-A3).
     */
    suspend fun deleteProduct(productId: Long): ApiResult<Unit>
}
