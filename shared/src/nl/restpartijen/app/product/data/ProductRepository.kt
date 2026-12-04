package nl.restpartijen.app.product.data

import nl.restpartijen.app.core.network.ApiResult

/** The products of a supplier. A ViewModel only knows this interface, so its test can use a fake (FTD §8.2). */
interface ProductRepository {
    /**
     * Asks the API for a suggestion for [barcode] after a scan (US-02). An error is a Failure, never an exception (A-22).
     */
    suspend fun lookup(barcode: String): ApiResult<ProductLookup>
}
