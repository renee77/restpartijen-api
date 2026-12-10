package nl.restpartijen.app.pricing.data

import nl.restpartijen.app.core.network.ApiResult

/** One product with its current price. A ViewModel only knows this interface, so its test can use a fake (FTD §8.2). */
interface ProductDetailRepository {
    /** Asks the API for the product with [productId] (US-07). An error of the API or the network is a Failure (A-22). */
    suspend fun get(productId: Long): ApiResult<ProductDetail>
}
