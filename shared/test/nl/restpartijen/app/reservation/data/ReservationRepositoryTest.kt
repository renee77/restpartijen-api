package nl.restpartijen.app.reservation.data

import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.test.runTest
import kotlinx.io.IOException
import nl.restpartijen.app.core.model.Reservation
import nl.restpartijen.app.core.network.ApiError
import nl.restpartijen.app.core.network.ApiResult
import nl.restpartijen.app.core.network.FakeApi
import nl.restpartijen.app.core.network.testApiConfig
import nl.restpartijen.app.core.reservation.ReservationRepository
import nl.restpartijen.core.reservation.model.ReservationStatus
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

    // The same class, the way ReservationsViewModel sees it (US-06, #170).
    private val ownReservations: OwnReservationsRepository = KtorReservationRepository(api.apiClient)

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

    // --- My reservations (US-06, #170) ---

    // One item of GET /reservations, ReservationResponse in core.
    private fun reservationJson(id: Long, productId: Long, status: String, price: String = "2.35") = """
        {"id":$id,"productId":$productId,"status":"$status","reservedPrice":$price,
         "reservedAt":"2026-12-20T10:00:00Z","expiresAt":"2026-12-20T17:00:00Z","collectedAt":null}
    """.trimIndent()

    // Lets GET /products/{id} answer with a ProductResponse in core. Its prices differ from the reserved price.
    private fun productExists(
        id: Long,
        name: String,
        from: String = "2026-12-20T16:00:00Z",
        until: String = "2026-12-20T17:00:00Z",
    ) = api.answers(
        "products/$id",
        HttpStatusCode.OK,
        """
        {"id":$id,"supplierId":7,"category":"FRESH","name":"$name","barcode":null,"originalPrice":9.99,
         "bestBeforeAt":"2026-12-22T23:00:00Z","quantity":3,"status":"RESERVED",
         "pickupWindow":{"from":"$from","until":"$until"},"allergens":[],
         "discountPercentage":30,"currentPrice":6.99}
        """.trimIndent(),
    )

    // Lets GET /products/{id} answer with an error that says nothing about the product.
    private fun productFails(id: Long) = api.answers(
        "products/$id",
        HttpStatusCode.InternalServerError,
        """{"code":"INTERNAL_ERROR","message":"Internal error"}""",
    )

    private fun reserved(name: String) = ReservedProduct(name, "2026-12-20T16:00:00Z", "2026-12-20T17:00:00Z")

    // The requests as "GET reservations", sorted: the products may be fetched in any order.
    private fun sentRequests(): List<String> =
        api.requests.map { "${it.method.value} ${it.url.toString().removePrefix(testApiConfig.baseUrl)}" }.sorted()

    // The server sorts, newest first; the app keeps that order. The price is the one fixed at reserving, in cents
    // (B-25), not the current price of the product. The name and the pickup window come from the product.
    @Test
    fun givesTheOwnReservationsInTheOrderOfTheServer() = runTest {
        // Arrange: the ids are not in order, so sorting by id would fail too.
        val reservations = listOf(
            reservationJson(id = 6, productId = 42, status = "ACTIVE", price = "2.35"),
            reservationJson(id = 9, productId = 3, status = "COLLECTED", price = "12.99"),
            reservationJson(id = 4, productId = 8, status = "LAPSED", price = "0.1"),
        )
        api.answers("reservations", HttpStatusCode.OK, reservations.joinToString(prefix = "[", postfix = "]"))
        productExists(42, "Goudse kaas", from = "2026-12-20T16:00:00Z", until = "2026-12-20T17:00:00Z")
        productExists(3, "Doperwten", from = "2026-12-18T08:00:00Z", until = "2026-12-19T12:00:00Z")
        productExists(8, "Brood", from = "2026-12-15T09:00:00Z", until = "2026-12-15T11:00:00Z")

        // Act
        val result = ownReservations.getOwn()

        // Assert
        val expected = listOf(
            OwnReservation(
                id = 6,
                status = ReservationStatus.ACTIVE,
                reservedPriceCents = 235,
                product = ReservedProduct("Goudse kaas", "2026-12-20T16:00:00Z", "2026-12-20T17:00:00Z"),
            ),
            OwnReservation(
                id = 9,
                status = ReservationStatus.COLLECTED,
                reservedPriceCents = 1299,
                product = ReservedProduct("Doperwten", "2026-12-18T08:00:00Z", "2026-12-19T12:00:00Z"),
            ),
            OwnReservation(
                id = 4,
                status = ReservationStatus.LAPSED,
                reservedPriceCents = 10,
                product = ReservedProduct("Brood", "2026-12-15T09:00:00Z", "2026-12-15T11:00:00Z"),
            ),
        )
        assertEquals(ApiResult.Success(expected), result)
        assertEquals(listOf("GET products/3", "GET products/42", "GET products/8", "GET reservations"), sentRequests())
    }

    // The app never shows a cancelled reservation, so its product is not needed either.
    @Test
    fun leavesOutCancelledReservations() = runTest {
        // Arrange
        val cancelled = reservationJson(id = 7, productId = 3, status = "CANCELLED")
        val active = reservationJson(id = 6, productId = 42, status = "ACTIVE")
        api.answers("reservations", HttpStatusCode.OK, "[$cancelled,$active]")
        productExists(42, "Goudse kaas")
        productExists(3, "Doperwten")

        // Act
        val result = ownReservations.getOwn()

        // Assert
        val expected = listOf(OwnReservation(6, ReservationStatus.ACTIVE, 235, reserved("Goudse kaas")))
        assertEquals(ApiResult.Success(expected), result)
        assertEquals(listOf("GET products/42", "GET reservations"), sentRequests())
    }

    // Lapsed and then reserved again: two reservations, one product.
    @Test
    fun fetchesAProductWithTwoReservationsOnce() = runTest {
        // Arrange
        val again = reservationJson(id = 6, productId = 42, status = "ACTIVE", price = "2.35")
        val lapsed = reservationJson(id = 5, productId = 42, status = "LAPSED", price = "3.00")
        api.answers("reservations", HttpStatusCode.OK, "[$again,$lapsed]")
        productExists(42, "Goudse kaas")

        // Act
        val result = ownReservations.getOwn()

        // Assert
        val expected = listOf(
            OwnReservation(6, ReservationStatus.ACTIVE, 235, reserved("Goudse kaas")),
            OwnReservation(5, ReservationStatus.LAPSED, 300, reserved("Goudse kaas")),
        )
        assertEquals(ApiResult.Success(expected), result)
        assertEquals(listOf("GET products/42", "GET reservations"), sentRequests())
    }

    // An admin removed the product: a 404 (B-32). The reservation stays in the list, without a product.
    @Test
    fun keepsAReservationWhoseProductWasRemoved() = runTest {
        // Arrange
        val lapsed = reservationJson(id = 6, productId = 42, status = "LAPSED")
        val active = reservationJson(id = 5, productId = 3, status = "ACTIVE")
        api.answers("reservations", HttpStatusCode.OK, "[$lapsed,$active]")
        api.answers("products/42", HttpStatusCode.NotFound, """{"code":"NOT_FOUND","message":"Product not found"}""")
        productExists(3, "Doperwten")

        // Act
        val result = ownReservations.getOwn()

        // Assert
        val expected = listOf(
            OwnReservation(6, ReservationStatus.LAPSED, 235, product = null),
            OwnReservation(5, ReservationStatus.ACTIVE, 235, reserved("Doperwten")),
        )
        assertEquals(ApiResult.Success(expected), result)
    }

    // Only a 404 says that the product is gone. After any other error the app does not know, so that reservation is
    // marked. The others keep their product: one failed request must not take the whole list away.
    @Test
    fun marksOnlyTheReservationsWhoseProductCannotBeFetched() = runTest {
        // Arrange: two reservations of the product that fails, with another one in between.
        val reservations = listOf(
            reservationJson(id = 6, productId = 3, status = "ACTIVE", price = "2.35"),
            reservationJson(id = 5, productId = 42, status = "ACTIVE"),
            reservationJson(id = 4, productId = 3, status = "LAPSED", price = "3.00"),
        )
        api.answers("reservations", HttpStatusCode.OK, reservations.joinToString(prefix = "[", postfix = "]"))
        productExists(42, "Goudse kaas")
        productFails(3)

        // Act
        val result = ownReservations.getOwn()

        // Assert
        val expected = listOf(
            OwnReservation(6, ReservationStatus.ACTIVE, 235, product = null, productLoadFailed = true),
            OwnReservation(5, ReservationStatus.ACTIVE, 235, reserved("Goudse kaas"), productLoadFailed = false),
            OwnReservation(4, ReservationStatus.LAPSED, 300, product = null, productLoadFailed = true),
        )
        assertEquals(ApiResult.Success(expected), result)
    }

    // The status and the price are known, so this is still a list and not an error.
    @Test
    fun givesTheListWhenNoProductCanBeFetched() = runTest {
        // Arrange
        val first = reservationJson(id = 6, productId = 42, status = "ACTIVE")
        val second = reservationJson(id = 5, productId = 3, status = "COLLECTED")
        api.answers("reservations", HttpStatusCode.OK, "[$first,$second]")
        productFails(42)
        productFails(3)

        // Act
        val result = ownReservations.getOwn()

        // Assert
        val expected = listOf(
            OwnReservation(6, ReservationStatus.ACTIVE, 235, product = null, productLoadFailed = true),
            OwnReservation(5, ReservationStatus.COLLECTED, 235, product = null, productLoadFailed = true),
        )
        assertEquals(ApiResult.Success(expected), result)
    }

    // No answer at all, so there is no status to look at.
    @Test
    fun marksAReservationWhenTheNetworkFailsForItsProduct() = runTest {
        // Arrange: the connection is lost after the first request, the one for the reservations.
        api.answers("reservations", HttpStatusCode.OK, "[${reservationJson(6, productId = 42, status = "ACTIVE")}]")
        productExists(42, "Goudse kaas")
        api.beforeAnswer = { if (api.requests.size > 1) throw IOException("no network") }

        // Act
        val result = ownReservations.getOwn()

        // Assert
        val expected = OwnReservation(6, ReservationStatus.ACTIVE, 235, product = null, productLoadFailed = true)
        assertEquals(ApiResult.Success(listOf(expected)), result)
        assertEquals(listOf("GET products/42", "GET reservations"), sentRequests())
    }

    // No reservations yet is an empty list, not an error.
    @Test
    fun givesAnEmptyListWithoutReservations() = runTest {
        api.answers("reservations", HttpStatusCode.OK, "[]")

        val result = ownReservations.getOwn()

        assertEquals(ApiResult.Success(emptyList()), result)
        assertEquals(listOf("GET reservations"), sentRequests())
    }

    // The ViewModel needs the 401 itself, for LoginRetry (K-A3).
    @Test
    fun givesAFailureWhenTheReservationsCannotBeFetched() = runTest {
        api.answers(
            "reservations",
            HttpStatusCode.Unauthorized,
            """{"code":"UNAUTHORIZED","message":"Token expired"}""",
        )

        val result = ownReservations.getOwn()

        assertEquals(ApiResult.Failure(ApiError.Http(401, "Token expired")), result)
        assertEquals(listOf("GET reservations"), sentRequests())
    }

    // The API answers 204 without a body, so there is nothing to read.
    @Test
    fun cancelsAReservation() = runTest {
        api.answers(HttpStatusCode.NoContent, "")

        val result = ownReservations.cancel(5)

        assertEquals(ApiResult.Success(Unit), result)
        assertEquals(listOf("DELETE reservations/5"), sentRequests())
    }

    // Collected or lapsed since the list was loaded: only an active reservation can be cancelled.
    @Test
    fun givesAFailureWhenTheReservationWasAlreadyHandled() = runTest {
        api.answers(
            HttpStatusCode.Conflict,
            """{"code":"CONFLICT","message":"Only an ACTIVE reservation can be cancelled"}""",
        )

        val result = ownReservations.cancel(5)

        assertEquals(ApiResult.Failure(ApiError.Http(409, "Only an ACTIVE reservation can be cancelled")), result)
    }
}
