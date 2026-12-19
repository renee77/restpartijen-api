package nl.restpartijen.app.product.data

import io.ktor.client.call.body
import io.ktor.client.request.delete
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

    // body reads the JSON in the shape the server sends (ProductResponse from core); map turns each product into the
    // model of the app. A product without a current price makes toSupplierProduct throw (#213).
    override suspend fun getSupplierProducts(supplierId: Long): ApiResult<List<SupplierProduct>> = apiClient.call {
        get("suppliers/$supplierId/products")
            .body<List<ProductResponse>>().map { it.toSupplierProduct() }
    }

    // The same endpoint as Productdetail, and the same ProductResponse as the list: one product, so its conversion is
    // called directly instead of through map. A LISTED or RESERVED product without a price makes it throw (#213).
    override suspend fun getProduct(productId: Long): ApiResult<SupplierProductDetail> = apiClient.call {
        get("products/$productId").body<ProductResponse>().toSupplierProductDetail()
    }

    // The API answers 204 without a body, so there is nothing to read. The declared type ApiResult<Unit> matters:
    // without it, Kotlin infers ApiResult<HttpResponse> from the last value in the block. With it, the block returns
    // Unit and the HttpResponse of delete is dropped.
    override suspend fun deleteProduct(productId: Long): ApiResult<Unit> = apiClient.call {
        delete("products/$productId")
    }
}
