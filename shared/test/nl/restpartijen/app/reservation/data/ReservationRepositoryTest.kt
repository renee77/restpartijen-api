package nl.restpartijen.app.reservation.data

import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.test.runTest
import nl.restpartijen.app.core.model.Reservation
import nl.restpartijen.app.core.network.ApiError
import nl.restpartijen.app.core.network.ApiResult
import nl.restpartijen.app.core.network.FakeApi
import nl.restpartijen.app.core.network.testApiConfig
import nl.restpartijen.app.core.reservation.ReservationRepository
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals

// A repository test in the shape of ProductRepositoryTest (FTD §13, #168): one good answer and one error in the error
// model of the API. The other statuses of §11.2 are tested in ApiCallTest, and the rounding of eurosToCents in
// EuroConversionTest, so this test only checks what the repository adds: the request and the model it makes.
class ReservationRepositoryTest {
    private val api = FakeApi()

    // Typed as the interface, the way Lonneke's ViewModel sees it (K-A2).
    private val repository: ReservationRepository = KtorReservationRepository(api.apiClient)

    @AfterTest
    fun closeApi() = api.close()

    // US-05: the collector reserves a product. The API answers 201 with the reservation (ReservationResponse in core);
    // the app keeps the price fixed at reserving in cents (FTD v3 B-25) and the moment the reservation lapses (§5.5).
    @Test
    fun reservesAProduct() = runTest {
        api.answers(
            HttpStatusCode.Created,
            """
            {"id":5,"productId":42,"status":"ACTIVE","reservedPrice":2.35,"reservedAt":"2026-12-20T10:00:00Z",
             "expiresAt":"2026-12-20T17:00:00Z","collectedAt":null}
            """.trimIndent(),
        )

        val result = repository.reserve(42)

        assertEquals(HttpMethod.Post, api.lastRequest?.method)
        assertEquals("${testApiConfig.baseUrl}reservations", api.lastRequest?.url.toString())
        // CreateReservationRequest in core: only the product, because a reservation is for the whole product (§5.5).
        assertEquals("""{"productId":42}""", api.lastRequestBody)
        val expected =
            Reservation(id = 5, productId = 42, reservedPriceInCents = 235, expiresAt = "2026-12-20T17:00:00Z")
        assertEquals(ApiResult.Success(expected), result)
    }

    // A product that is no longer LISTED, has expired, or was just reserved by someone else gives 409 (§9.5,
    // ReservationService.reserve). The repository returns it as a Failure, not as an exception (A-22); the screen
    // reads the status from ApiError.Http.
    @Test
    fun givesAFailureWhenTheProductCannotBeReserved() = runTest {
        api.answers(
            HttpStatusCode.Conflict,
            """{"code":"CONFLICT","message":"Product 42 was just reserved by someone else"}""",
        )

        val result = repository.reserve(42)

        assertEquals(ApiResult.Failure(ApiError.Http(409, "Product 42 was just reserved by someone else")), result)
    }
}
