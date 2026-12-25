package nl.restpartijen.app.product.data

import io.ktor.client.call.body
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.flow.update
import nl.restpartijen.app.core.network.ApiClient
import nl.restpartijen.app.core.network.ApiResult
import nl.restpartijen.core.product.dto.ProductLookupResponse
import nl.restpartijen.core.product.dto.ProductResponse

/**
 * [ProductRepository] on the API. Reaches it only through [ApiClient], so every outcome is an [ApiResult] (A-34).
 *
 * @param externalScope lives longer than a screen, so work in it runs to the end, even when the user goes back.
 */
class KtorProductRepository(private val apiClient: ApiClient, private val externalScope: CoroutineScope) :
    ProductRepository {
    // The source of truth of My offer: the offer per supplierId, so another account never gets the list of the last
    // one. In memory for now; Room takes its place with #200. A supplierId without an entry has not been fetched yet,
    // while an empty list means the supplier has no offer.
    private val offersBySupplier = MutableStateFlow<Map<Long, List<SupplierProduct>>>(emptyMap())

    // A relative path: the HttpClient puts the base URL of the API in front of it (FTD §11.1).
    override suspend fun lookup(barcode: String): ApiResult<ProductLookup> =
        apiClient.call { get("products/lookup/$barcode").body<ProductLookupResponse>().toProductLookup() }

    // mapNotNull leaves out the null of a supplier that has not been fetched yet, so the Flow starts at the first
    // refresh.
    override fun getSupplierProductsStream(supplierId: Long): Flow<List<SupplierProduct>> =
        offersBySupplier.mapNotNull { it[supplierId] }

    // body reads the JSON in the shape the server sends (ProductResponse from core); map turns each product into the
    // model of the app. A product without a current price makes toSupplierProduct throw (#213).
    // The source changes only after the answer is read: when the request or the reading fails, the last list stays.
    // update is atomic, so a change at the same moment is not lost.
    override suspend fun refreshSupplierProducts(supplierId: Long): ApiResult<Unit> = apiClient.call {
        val products = get("suppliers/$supplierId/products")
            .body<List<ProductResponse>>().map { it.toSupplierProduct() }
        offersBySupplier.update { it + (supplierId to products) }
    }

    // The same endpoint as Productdetail, and the same ProductResponse as the list: one product, so its conversion is
    // called directly instead of through map. A LISTED or RESERVED product without a price makes it throw (#213).
    override suspend fun getProduct(productId: Long): ApiResult<SupplierProductDetail> = apiClient.call {
        get("products/$productId").body<ProductResponse>().toSupplierProductDetail()
    }

    // The API answers 204 without a body, so there is nothing to read. The server decides first: when it refuses (409),
    // delete throws and the source keeps the product. An id belongs to one product, so the other lists stay the same.
    // externalScope: going back clears the ViewModel while the server may already have deleted the product. Only
    // await() stops then; the work in async finishes, so the product does not stay behind in My offer. The time-out of
    // the client still ends a request that gets no answer.
    override suspend fun deleteProduct(productId: Long): ApiResult<Unit> = externalScope.async {
        apiClient.call {
            delete("products/$productId")
            offersBySupplier.update { offers ->
                offers.mapValues { (_, products) -> products.filterNot { it.id == productId } }
            }
        }
    }.await()

    // The API answers 201 with the stored product, so My offer shows it without a new request. The supplierId comes
    // from that answer: the API takes it from the token, so the caller does not have to know it. externalScope: for the
    // same reason as deleteProduct, so a product the server has stored does not go missing from My offer.
    override suspend fun addProduct(product: NewProduct): ApiResult<Unit> = externalScope.async {
        apiClient.call {
            val response = post("products") {
                contentType(ContentType.Application.Json)
                setBody(product.toPlaceProductRequest())
            }.body<ProductResponse>()
            val placedProduct = response.toSupplierProduct()

            offersBySupplier.update { offers ->
                // Not fetched yet: a list with only this product would look like the whole offer.
                val current = offers[response.supplierId] ?: return@update offers
                offers + (response.supplierId to (current + placedProduct))
            }
        }
    }.await()
}
