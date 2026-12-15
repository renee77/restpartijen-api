package nl.restpartijen.app.product.data

import io.ktor.client.call.body
import io.ktor.client.request.get
import nl.restpartijen.app.core.network.ApiClient
import nl.restpartijen.app.core.network.ApiResult
import nl.restpartijen.core.product.dto.ProductLookupResponse
import nl.restpartijen.core.product.dto.ProductResponse

/** [ProductRepository] on the API. Reaches it only through [ApiClient], so every outcome is an [ApiResult] (A-34). */
class KtorProductRepository(private val apiClient: ApiClient) : ProductRepository {
    // A relative path: the HttpClient puts the base URL of the API in front of it (FTD §11.1).
    override suspend fun lookup(barcode: String): ApiResult<ProductLookup> =
        apiClient.call { get("products/lookup/$barcode").body<ProductLookupResponse>().toProductLookup() }

    // body reads the JSON in the shape the server sends (ProductResponse from core); mapNotNull then turns each product
    // into the model of the app and leaves out one without a current price (see toSupplierProduct).
    override suspend fun getSupplierProducts(supplierId: Long): ApiResult<List<SupplierProduct>> = apiClient.call {
        get("suppliers/$supplierId/products")
            .body<List<ProductResponse>>().mapNotNull { it.toSupplierProduct() }
    }
}
