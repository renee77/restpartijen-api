package nl.restpartijen.app.reservation.data

import io.ktor.client.call.body
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.flow.updateAndGet
import nl.restpartijen.app.core.model.Reservation
import nl.restpartijen.app.core.model.Session
import nl.restpartijen.app.core.network.ApiClient
import nl.restpartijen.app.core.network.ApiResult
import nl.restpartijen.app.core.reservation.ReservationRepository
import nl.restpartijen.core.product.dto.ProductResponse
import nl.restpartijen.core.reservation.dto.CreateReservationRequest
import nl.restpartijen.core.reservation.dto.ReservationResponse
import nl.restpartijen.core.reservation.model.ReservationStatus

/**
 * [ReservationRepository] (K-A2) and [OwnReservationsRepository] (US-06, US-11) on the API. Reaches it only through
 * [ApiClient], so every outcome is an [ApiResult] (A-22, A-34): a 201 becomes a Success, and a 409 (just reserved by
 * someone else, expired, or already handled) a Failure that the screen reads from its status.
 *
 * @param externalScope lives longer than a screen, so work in it runs to the end, even when the user goes back.
 */
class KtorReservationRepository(private val apiClient: ApiClient, private val externalScope: CoroutineScope) :
    ReservationRepository,
    OwnReservationsRepository {
    // The source of truth of the own reservations, in memory. Only of the last session that loaded them: every login
    // has a new token, so a list per session would keep the old ones for nothing.
    private val source = MutableStateFlow(OwnReservationsSource())

    // A relative path: the HttpClient puts the base URL of the API in front of it (FTD §11.1). The content type tells
    // ContentNegotiation to write the request as JSON; without it, setBody has no way to send a data class.
    override suspend fun reserve(productId: Long): ApiResult<Reservation> = apiClient.call {
        post("reservations") {
            contentType(ContentType.Application.Json)
            setBody(CreateReservationRequest(productId))
        }.body<ReservationResponse>().toReservation()
    }

    // distinctUntilChanged: the source also changes when a load starts, which is no news for a screen.
    override fun getOwnReservationsStream(session: Session): Flow<List<OwnReservation>> =
        source.mapNotNull { it.reservationsOf(session) }.distinctUntilChanged()

    override suspend fun refreshOwnReservations(session: Session): ApiResult<Unit> {
        val load = source.updateAndGet { it.startLoad() }.step

        return when (val result = fetchOwnReservations()) {
            is ApiResult.Success -> {
                source.update { it.withLoaded(session, result.data, load) }
                ApiResult.Success(Unit)
            }

            is ApiResult.Failure -> result
        }
    }

    // expectSuccess makes every answer but a 2xx a Failure, so the source only changes after the server agreed. A 204
    // has no body to read. In externalScope for the same reason as deleteProduct of My offer: going back clears the
    // ViewModel while the server may already have cancelled. Only await() stops then.
    override suspend fun cancel(reservationId: Long): ApiResult<Unit> = externalScope.async {
        apiClient.call {
            val _ = delete("reservations/$reservationId")
            source.update { it.withChange { list -> list.filterNot { item -> item.id == reservationId } } }
        }
    }.await()

    override suspend fun confirmPickup(reservationId: Long): ApiResult<Unit> = externalScope.async {
        apiClient.call {
            val answer = post("reservations/$reservationId/collect").body<ReservationResponse>()
            source.update {
                it.withChange { list ->
                    list.map { item ->
                        if (item.id == reservationId) {
                            item.copy(status = answer.status, collectedAt = answer.collectedAt)
                        } else {
                            item
                        }
                    }
                }
            }
        }
    }.await()

    private suspend fun fetchOwnReservations(): ApiResult<List<OwnReservation>> {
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
        val products = productIds.zip(results).toMap()

        return ApiResult.Success(reservations.map { it.toOwnReservation(products.getValue(it.productId)) })
    }

    private suspend fun getProduct(productId: Long): ApiResult<ReservedProduct> =
        apiClient.call { get("products/$productId").body<ProductResponse>().toReservedProduct() }
}
