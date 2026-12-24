package nl.restpartijen.app.reservation.data

import io.ktor.client.call.body
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType
import nl.restpartijen.app.core.model.Reservation
import nl.restpartijen.app.core.network.ApiClient
import nl.restpartijen.app.core.network.ApiResult
import nl.restpartijen.app.core.reservation.ReservationRepository
import nl.restpartijen.core.reservation.dto.CreateReservationRequest
import nl.restpartijen.core.reservation.dto.ReservationResponse

/**
 * [ReservationRepository] on the API (K-A2). Reaches it only through [ApiClient], so every outcome is an [ApiResult]
 * (A-22, A-34): a 201 becomes a Success, and a 409 (just reserved by someone else, or expired) a Failure that the
 * screen reads from its status.
 */
class KtorReservationRepository(private val apiClient: ApiClient) : ReservationRepository {
    // A relative path: the HttpClient puts the base URL of the API in front of it (FTD §11.1). The content type tells
    // ContentNegotiation to write the request as JSON; without it, setBody has no way to send a data class.
    override suspend fun reserve(productId: Long): ApiResult<Reservation> = apiClient.call {
        post("reservations") {
            contentType(ContentType.Application.Json)
            setBody(CreateReservationRequest(productId))
        }.body<ReservationResponse>().toReservation()
    }
}
