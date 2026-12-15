package nl.restpartijen.app.product.data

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
     * its LISTED and RESERVED products. The app leaves out one more: a RESERVED product past its best-before date,
     * which comes without a current price and can no longer be collected. A supplier without products gives an empty
     * list; an unknown supplier, or an error of the API or the network, is a Failure, not an exception (A-22).
     */
    suspend fun getSupplierProducts(supplierId: Long): ApiResult<List<SupplierProduct>>
}
