package nl.restpartijen.app.product.data

import io.ktor.client.call.body
import io.ktor.client.request.get
import nl.restpartijen.app.core.network.ApiClient
import nl.restpartijen.app.core.network.ApiResult
import nl.restpartijen.core.product.dto.ProductLookupResponse

/** [ProductRepository] on the API. Reaches it only through [ApiClient], so every outcome is an [ApiResult] (A-34). */
class KtorProductRepository(private val apiClient: ApiClient) : ProductRepository {
    // A relative path: the HttpClient puts the base URL of the API in front of it (FTD §11.1).
    override suspend fun lookup(barcode: String): ApiResult<ProductLookup> =
        apiClient.call { get("products/lookup/$barcode").body<ProductLookupResponse>().toProductLookup() }
}
