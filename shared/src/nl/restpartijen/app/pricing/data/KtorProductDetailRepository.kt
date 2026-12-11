package nl.restpartijen.app.pricing.data

import io.ktor.client.call.body
import io.ktor.client.request.get
import nl.restpartijen.app.core.network.ApiClient
import nl.restpartijen.app.core.network.ApiResult
import nl.restpartijen.core.product.dto.ProductResponse

/** [ProductDetailRepository] on the API. Reaches it only through [ApiClient], so every outcome is an [ApiResult] (A-34). */
class KtorProductDetailRepository(private val apiClient: ApiClient) : ProductDetailRepository {
    override suspend fun get(productId: Long): ApiResult<ProductDetail> =
        apiClient.call { get("products/$productId").body<ProductResponse>().toProductDetail() }
}
