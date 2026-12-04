package nl.restpartijen.app.product.data

import nl.restpartijen.app.core.network.ApiClient
import nl.restpartijen.app.core.network.ApiError
import nl.restpartijen.app.core.network.ApiResult

/** [ProductRepository] on the API. Reaches it only through [ApiClient], so every outcome is an [ApiResult] (A-34). */
class KtorProductRepository(apiClient: ApiClient) : ProductRepository {
    // SKELETON: compiles but does nothing yet, so the tests fail on their asserts. A Failure with another error than
    // the tests expect, so no test can pass by accident.
    override suspend fun lookup(barcode: String): ApiResult<ProductSuggestion> = ApiResult.Failure(ApiError.Network)
}
