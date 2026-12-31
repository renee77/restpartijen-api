package nl.restpartijen.app.reservation.data

import io.ktor.client.call.body
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import nl.restpartijen.app.core.model.Reservation
import nl.restpartijen.app.core.network.ApiClient
import nl.restpartijen.app.core.network.ApiError
import nl.restpartijen.app.core.network.ApiResult
import nl.restpartijen.app.core.reservation.ReservationRepository
import nl.restpartijen.core.product.dto.ProductResponse
import nl.restpartijen.core.reservation.dto.CreateReservationRequest
import nl.restpartijen.core.reservation.dto.ReservationResponse
import nl.restpartijen.core.reservation.model.ReservationStatus

/**
 * [ReservationRepository] (K-A2) and [OwnReservationsRepository] (US-06) on the API. Reaches it only through
 * [ApiClient], so every outcome is an [ApiResult] (A-22, A-34): a 201 becomes a Success, and a 409 (just reserved by
 * someone else, expired, or already handled) a Failure that the screen reads from its status.
 */
class KtorReservationRepository(private val apiClient: ApiClient) :
    ReservationRepository,
    OwnReservationsRepository {
    // A relative path: the HttpClient puts the base URL of the API in front of it (FTD §11.1). The content type tells
    // ContentNegotiation to write the request as JSON; without it, setBody has no way to send a data class.
    override suspend fun reserve(productId: Long): ApiResult<Reservation> = apiClient.call {
        post("reservations") {
            contentType(ContentType.Application.Json)
            setBody(CreateReservationRequest(productId))
        }.body<ReservationResponse>().toReservation()
    }

    override suspend fun getOwn(): ApiResult<List<OwnReservation>> {
        val reservations = when (
            val result = apiClient.call { get("reservations").body<List<ReservationResponse>>() }
        ) {
            is ApiResult.Success -> result.data.filter { it.status != ReservationStatus.CANCELLED }
            is ApiResult.Failure -> return result
        }

        // A reservation only has the id of its product, so the name and the pickup window need a request per product.
        // They run side by side; a product that was reserved twice is asked for once.
        val productIds = reservations.map { it.productId }.distinct()
        val results = coroutineScope { productIds.map { async { getProduct(it) } }.awaitAll() }
        val products = productIds.zip(results).associate { (id, result) ->
            when (result) {
                is ApiResult.Success -> id to result.data
                is ApiResult.Failure -> return result
            }
        }

        return ApiResult.Success(reservations.map { it.toOwnReservation(products[it.productId]) })
    }

    override suspend fun cancel(reservationId: Long): ApiResult<Unit> = apiClient.call {
        // expectSuccess makes every other answer a Failure, and a 204 has no body to read.
        val _ = delete("reservations/$reservationId")
    }

    // A 404 is a removed product (FTD v3 B-32), not an error: the reservation stays in the list without it.
    private suspend fun getProduct(productId: Long): ApiResult<ReservedProduct?> {
        val result = apiClient.call { get("products/$productId").body<ProductResponse>().toReservedProduct() }
        val isRemoved = result is ApiResult.Failure && (result.error as? ApiError.Http)?.status == 404
        return if (isRemoved) ApiResult.Success(null) else result
    }
}
