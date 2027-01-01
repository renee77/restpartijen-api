package nl.restpartijen.app.reservation.data

import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import nl.restpartijen.app.core.network.ApiClient
import nl.restpartijen.app.core.network.ApiResult
import nl.restpartijen.core.reservation.dto.SearchResultResponse

/** [SearchRepository] on the API. Reaches it only through [ApiClient], so every outcome is an [ApiResult] (A-34). */
class KtorSearchRepository(private val apiClient: ApiClient) : SearchRepository {
    // parameter leaves out a null, so only the filters that are on go into the URL. The API wants the price in euros
    // (B-25); the server rounds it back to whole cents, so dividing by 100 here loses nothing.
    override suspend fun search(filter: SearchFilter): ApiResult<List<FoundProduct>> = apiClient.call {
        get("products") {
            parameter("category", filter.category?.name)
            parameter("maxPrice", filter.maxPriceCents?.let { it / 100.0 })
            parameter("minShelfLifeHours", filter.minShelfLifeHours)
        }.body<List<SearchResultResponse>>().map { it.toFoundProduct() }
    }
}
