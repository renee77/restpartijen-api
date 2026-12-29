package nl.restpartijen.app.product.data

import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.client.request.put
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType
import nl.restpartijen.app.core.network.ApiClient
import nl.restpartijen.app.core.network.ApiResult
import nl.restpartijen.core.product.dto.OpeningHoursResponse

/**
 * [OpeningHoursRepository] on the API. Reaches it only through [ApiClient], so every outcome is an [ApiResult] (A-34).
 *
 * Keeps no list and gives no Flow: only the form shows the opening hours, so no other screen has to follow a change.
 */
class KtorOpeningHoursRepository(private val apiClient: ApiClient) : OpeningHoursRepository {
    // A relative path: the HttpClient puts the base URL of the API in front of it (FTD §11.1).
    override suspend fun getOpeningHours(supplierId: Long): ApiResult<List<OpeningHours>> = apiClient.call {
        get("suppliers/$supplierId/opening-hours")
            .body<List<OpeningHoursResponse>>().map { it.toOpeningHours() }
    }

    // The API answers with the stored week. That is the week the form just sent, so the body is not read: a 2xx is
    // enough for a Success (expectSuccess throws for the rest).
    override suspend fun saveOpeningHours(supplierId: Long, week: List<OpeningHours>): ApiResult<Unit> =
        apiClient.call {
            put("suppliers/$supplierId/opening-hours") {
                // Without a content type, ContentNegotiation does not make JSON of the list.
                contentType(ContentType.Application.Json)
                setBody(week.map { it.toOpeningHoursRequest() })
            }
        }
}
