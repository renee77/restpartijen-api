package nl.restpartijen.app.reservation.data

import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.job
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.io.IOException
import nl.restpartijen.app.core.model.Reservation
import nl.restpartijen.app.core.model.Session
import nl.restpartijen.app.core.network.ApiError
import nl.restpartijen.app.core.network.ApiResult
import nl.restpartijen.app.core.network.FakeApi
import nl.restpartijen.app.core.network.testApiConfig
import nl.restpartijen.app.core.reservation.ReservationRepository
import nl.restpartijen.core.Role
import nl.restpartijen.core.reservation.model.ReservationStatus
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Duration.Companion.seconds

// A repository test in the shape of ProductRepositoryTest (FTD §13, #168): one good answer and one error in the error
// model of the API. The other statuses of §11.2 are tested in ApiCallTest, and the rounding of eurosToCents in
// EuroConversionTest, so this test only checks what the repository adds: the request and the model it makes.
class ReservationRepositoryTest {
    private val api = FakeApi()

    // One scope for the test and for the external work of the repository, as in ProductRepositoryTest. backgroundScope
    // stands in for the scope of the app.
    private val testScope = TestScope()

    // Typed as the interface, the way Lonneke's ViewModel sees it (K-A2).
    private val repository: ReservationRepository =
        KtorReservationRepository(api.apiClient, testScope.backgroundScope)

    // The same class, the way the ViewModels of My reservations and Reservation detail see it (US-06, US-11).
    private val ownReservations: OwnReservationsRepository =
        KtorReservationRepository(api.apiClient, testScope.backgroundScope)

    private val session = Session("test-token", Role.COLLECTOR, supplierId = null)
    private val otherSession = Session("other-token", Role.COLLECTOR, supplierId = null)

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
    private fun reservationJson(
        id: Long,
        productId: Long,
        status: String,
        price: String = "2.35",
        // As JSON, so with its quotes.
        collectedAt: String = "null",
    ) = """
        {"id":$id,"productId":$productId,"status":"$status","reservedPrice":$price,
         "reservedAt":"2026-12-20T10:00:00Z","expiresAt":"2026-12-20T17:00:00Z","collectedAt":$collectedAt}
    """.trimIndent()

    // Lets GET /reservations answer with these items.
    private fun reservationsAre(vararg items: String) =
        api.answers("reservations", HttpStatusCode.OK, items.joinToString(prefix = "[", postfix = "]"))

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

    // What the app has now. With a limit, because a stream without a list gives nothing at all, and first() would wait
    // for it without end; null then stands for "nothing".
    private suspend fun ownList(of: Session = session): List<OwnReservation>? =
        withTimeoutOrNull(1.seconds) { ownReservations.getOwnReservationsStream(of).first() }

    // Holds the answer to the next request to a path, until the test lets it go.
    private class HeldRequest {
        val arrived = CompletableDeferred<Unit>()
        private val released = CompletableDeferred<Unit>()

        fun release() = released.complete(Unit)

        suspend fun awaitRelease() = released.await()
    }

    // Only the first request waits. FakeApi looks up the answer after the wait, so a held request gets the answer that is
    // set when it is released. Looks at every request since this call and not at the last one: the products of a refresh are
    // asked for side by side.
    private fun hold(path: String): HeldRequest {
        val held = HeldRequest()
        val sentBefore = api.requests.size
        api.beforeAnswer = {
            val isHeld = api.requests.drop(sentBefore).any { it.url.toString() == testApiConfig.baseUrl + path }
            if (isHeld && held.arrived.complete(Unit)) held.awaitRelease()
        }
        return held
    }

    // The requests as "GET reservations", sorted: the products may be fetched in any order.
    private fun sentRequests(): List<String> =
        api.requests.map { "${it.method.value} ${it.url.toString().removePrefix(testApiConfig.baseUrl)}" }.sorted()

    // The server sorts, newest first; the app keeps that order. The price is the one fixed at reserving, in cents
    // (B-25), not the current price of the product. The name and the pickup window come from the product.
    @Test
    fun givesTheOwnReservationsInTheOrderOfTheServer() = testScope.runTest {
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
        val result = ownReservations.refreshOwnReservations(session)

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
        assertEquals(ApiResult.Success(Unit), result)
        assertEquals(expected, ownList())
        assertEquals(listOf("GET products/3", "GET products/42", "GET products/8", "GET reservations"), sentRequests())
    }

    // The app never shows a cancelled reservation, so its product is not needed either.
    @Test
    fun leavesOutCancelledReservations() = testScope.runTest {
        // Arrange
        val cancelled = reservationJson(id = 7, productId = 3, status = "CANCELLED")
        val active = reservationJson(id = 6, productId = 42, status = "ACTIVE")
        api.answers("reservations", HttpStatusCode.OK, "[$cancelled,$active]")
        productExists(42, "Goudse kaas")
        productExists(3, "Doperwten")

        // Act
        val result = ownReservations.refreshOwnReservations(session)

        // Assert
        val expected = listOf(OwnReservation(6, ReservationStatus.ACTIVE, 235, reserved("Goudse kaas")))
        assertEquals(ApiResult.Success(Unit), result)
        assertEquals(expected, ownList())
        assertEquals(listOf("GET products/42", "GET reservations"), sentRequests())
    }

    // Lapsed and then reserved again: two reservations, one product.
    @Test
    fun fetchesAProductWithTwoReservationsOnce() = testScope.runTest {
        // Arrange
        val again = reservationJson(id = 6, productId = 42, status = "ACTIVE", price = "2.35")
        val lapsed = reservationJson(id = 5, productId = 42, status = "LAPSED", price = "3.00")
        api.answers("reservations", HttpStatusCode.OK, "[$again,$lapsed]")
        productExists(42, "Goudse kaas")

        // Act
        val result = ownReservations.refreshOwnReservations(session)

        // Assert
        val expected = listOf(
            OwnReservation(6, ReservationStatus.ACTIVE, 235, reserved("Goudse kaas")),
            OwnReservation(5, ReservationStatus.LAPSED, 300, reserved("Goudse kaas")),
        )
        assertEquals(ApiResult.Success(Unit), result)
        assertEquals(expected, ownList())
        assertEquals(listOf("GET products/42", "GET reservations"), sentRequests())
    }

    // An admin removed the product: a 404 (B-32). The reservation stays in the list, without a product.
    @Test
    fun keepsAReservationWhoseProductWasRemoved() = testScope.runTest {
        // Arrange
        val lapsed = reservationJson(id = 6, productId = 42, status = "LAPSED")
        val active = reservationJson(id = 5, productId = 3, status = "ACTIVE")
        api.answers("reservations", HttpStatusCode.OK, "[$lapsed,$active]")
        api.answers("products/42", HttpStatusCode.NotFound, """{"code":"NOT_FOUND","message":"Product not found"}""")
        productExists(3, "Doperwten")

        // Act
        val result = ownReservations.refreshOwnReservations(session)

        // Assert
        val expected = listOf(
            OwnReservation(6, ReservationStatus.LAPSED, 235, product = null),
            OwnReservation(5, ReservationStatus.ACTIVE, 235, reserved("Doperwten")),
        )
        assertEquals(ApiResult.Success(Unit), result)
        assertEquals(expected, ownList())
    }

    // Only a 404 says that the product is gone. After any other error the app does not know, so that reservation is
    // marked. The others keep their product: one failed request must not take the whole list away.
    @Test
    fun marksOnlyTheReservationsWhoseProductCannotBeFetched() = testScope.runTest {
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
        val result = ownReservations.refreshOwnReservations(session)

        // Assert
        val expected = listOf(
            OwnReservation(6, ReservationStatus.ACTIVE, 235, product = null, productLoadFailed = true),
            OwnReservation(5, ReservationStatus.ACTIVE, 235, reserved("Goudse kaas"), productLoadFailed = false),
            OwnReservation(4, ReservationStatus.LAPSED, 300, product = null, productLoadFailed = true),
        )
        assertEquals(ApiResult.Success(Unit), result)
        assertEquals(expected, ownList())
    }

    // The status and the price are known, so this is still a list and not an error.
    @Test
    fun givesTheListWhenNoProductCanBeFetched() = testScope.runTest {
        // Arrange
        val first = reservationJson(id = 6, productId = 42, status = "ACTIVE")
        val second = reservationJson(id = 5, productId = 3, status = "COLLECTED")
        api.answers("reservations", HttpStatusCode.OK, "[$first,$second]")
        productFails(42)
        productFails(3)

        // Act
        val result = ownReservations.refreshOwnReservations(session)

        // Assert
        val expected = listOf(
            OwnReservation(6, ReservationStatus.ACTIVE, 235, product = null, productLoadFailed = true),
            OwnReservation(5, ReservationStatus.COLLECTED, 235, product = null, productLoadFailed = true),
        )
        assertEquals(ApiResult.Success(Unit), result)
        assertEquals(expected, ownList())
    }

    // No answer at all, so there is no status to look at.
    @Test
    fun marksAReservationWhenTheNetworkFailsForItsProduct() = testScope.runTest {
        // Arrange: the connection is lost after the first request, the one for the reservations.
        api.answers("reservations", HttpStatusCode.OK, "[${reservationJson(6, productId = 42, status = "ACTIVE")}]")
        productExists(42, "Goudse kaas")
        api.beforeAnswer = { if (api.requests.size > 1) throw IOException("no network") }

        // Act
        val result = ownReservations.refreshOwnReservations(session)

        // Assert
        val expected = OwnReservation(6, ReservationStatus.ACTIVE, 235, product = null, productLoadFailed = true)
        assertEquals(ApiResult.Success(Unit), result)
        assertEquals(listOf(expected), ownList())
        assertEquals(listOf("GET products/42", "GET reservations"), sentRequests())
    }

    // No reservations yet is an empty list, not an error.
    @Test
    fun givesAnEmptyListWithoutReservations() = testScope.runTest {
        api.answers("reservations", HttpStatusCode.OK, "[]")

        val result = ownReservations.refreshOwnReservations(session)

        assertEquals(ApiResult.Success(Unit), result)
        assertEquals(emptyList(), ownList())
        assertEquals(listOf("GET reservations"), sentRequests())
    }

    // The ViewModel needs the 401 itself, for LoginRetry (K-A3).
    @Test
    fun givesAFailureWhenTheReservationsCannotBeFetched() = testScope.runTest {
        api.answers(
            "reservations",
            HttpStatusCode.Unauthorized,
            """{"code":"UNAUTHORIZED","message":"Token expired"}""",
        )

        val result = ownReservations.refreshOwnReservations(session)

        assertEquals(ApiResult.Failure(ApiError.Http(401, "Token expired")), result)
        assertEquals(listOf("GET reservations"), sentRequests())
    }

    // The API answers 204 without a body, so there is nothing to read.
    @Test
    fun cancelsAReservation() = testScope.runTest {
        api.answers(HttpStatusCode.NoContent, "")

        val result = ownReservations.cancel(5)

        assertEquals(ApiResult.Success(Unit), result)
        assertEquals(listOf("DELETE reservations/5"), sentRequests())
    }

    // Collected or lapsed since the list was loaded: only an active reservation can be cancelled.
    @Test
    fun givesAFailureWhenTheReservationWasAlreadyHandled() = testScope.runTest {
        api.answers(
            HttpStatusCode.Conflict,
            """{"code":"CONFLICT","message":"Only an ACTIVE reservation can be cancelled"}""",
        )

        val result = ownReservations.cancel(5)

        assertEquals(ApiResult.Failure(ApiError.Http(409, "Only an ACTIVE reservation can be cancelled")), result)
    }

    // --- Products that fail to load ---
    // The reservations came in, but the request for one of the products failed. Moved here from ReservationsViewModelTest
    // with the rule itself (#171).

    private val apples = OwnReservation(5, ReservationStatus.ACTIVE, 235, reserved("Appels"))
    private val pears = OwnReservation(6, ReservationStatus.ACTIVE, 235, reserved("Peren"))
    private val applesJson = reservationJson(id = 5, productId = 42, status = "ACTIVE")
    private val pearsJson = reservationJson(id = 6, productId = 3, status = "ACTIVE")

    private fun productWasRemoved(id: Long) =
        api.answers("products/$id", HttpStatusCode.NotFound, """{"code":"NOT_FOUND","message":"Product not found"}""")

    // Most tests from here on start with this list.
    private suspend fun loadApplesAndPears() {
        reservationsAre(applesJson, pearsJson)
        productExists(42, "Appels")
        productExists(3, "Peren")
        ownReservations.refreshOwnReservations(session)
        assertEquals(listOf(apples, pears), ownList())
    }

    private fun refreshesSent(): Int = sentRequests().count { it == "GET reservations" }

    // Nothing better is known yet, also not after a second failure. The other reservation is complete.
    @Test
    fun aProductThatNeverLoadedStaysMarked() = testScope.runTest {
        reservationsAre(applesJson, pearsJson)
        productFails(42)
        productExists(3, "Peren")
        val failed = apples.copy(product = null, productLoadFailed = true)

        ownReservations.refreshOwnReservations(session)

        assertEquals(listOf(failed, pears), ownList())

        ownReservations.refreshOwnReservations(session)

        assertEquals(2, refreshesSent())
        assertEquals(listOf(failed, pears), ownList())
    }

    // Two products and another order, so a product that is kept by its place in the list ends up at the wrong
    // reservation. The status and the price differ too: only the product may come from the old list.
    @Test
    fun aFailedProductKeepsTheOneThatWasKnown() = testScope.runTest {
        // Arrange
        loadApplesAndPears()
        reservationsAre(pearsJson, reservationJson(id = 5, productId = 42, status = "COLLECTED", price = "1.00"))
        productExists(3, "Rijpe peren")
        productFails(42)
        val expected = listOf(
            OwnReservation(6, ReservationStatus.ACTIVE, 235, reserved("Rijpe peren")),
            OwnReservation(5, ReservationStatus.COLLECTED, 100, reserved("Appels"), productLoadFailed = false),
        )

        // Act
        ownReservations.refreshOwnReservations(session)

        // Assert
        assertEquals(expected, ownList())

        // Act: it fails once more, so the kept product has to be kept again.
        ownReservations.refreshOwnReservations(session)

        // Assert
        assertEquals(3, refreshesSent())
        assertEquals(expected, ownList())
    }

    // That the product was removed is known too, and it does not come back.
    @Test
    fun aFailedProductThatWasRemovedStaysRemoved() = testScope.runTest {
        reservationsAre(applesJson, pearsJson)
        productWasRemoved(42)
        productExists(3, "Peren")
        ownReservations.refreshOwnReservations(session)
        productFails(42)

        ownReservations.refreshOwnReservations(session)

        assertEquals(2, refreshesSent())
        assertEquals(listOf(apples.copy(product = null, productLoadFailed = false), pears), ownList())
    }

    @Test
    fun aLaterGoodRefreshReplacesTheFailedProduct() = testScope.runTest {
        reservationsAre(applesJson, pearsJson)
        productFails(42)
        productExists(3, "Peren")
        ownReservations.refreshOwnReservations(session)
        assertEquals(listOf(apples.copy(product = null, productLoadFailed = true), pears), ownList())
        productExists(42, "Appels")

        ownReservations.refreshOwnReservations(session)

        assertEquals(listOf(apples, pears), ownList())
    }

    // A kept product is only for when nothing newer is known: here the product was removed in the meantime.
    @Test
    fun aLaterGoodRefreshReplacesTheKeptProduct() = testScope.runTest {
        // Arrange
        loadApplesAndPears()
        productFails(42)
        ownReservations.refreshOwnReservations(session)
        assertEquals(listOf(apples, pears), ownList())
        productWasRemoved(42)

        // Act
        ownReservations.refreshOwnReservations(session)

        // Assert
        assertEquals(listOf(apples.copy(product = null, productLoadFailed = false), pears), ownList())
    }

    // The server never gives two accounts the same reservation. The ids are equal here, because only then would a product
    // that was kept for too long show up. The repository does not see a logout, only the next session.
    @Test
    fun aFailedProductIsNotFilledInForAnotherSession() = testScope.runTest {
        loadApplesAndPears()
        reservationsAre(applesJson)
        productFails(42)

        ownReservations.refreshOwnReservations(otherSession)

        assertEquals(listOf(apples.copy(product = null, productLoadFailed = true)), ownList(otherSession))
    }

    // --- The stream of the own reservations (#171) ---

    // Empty would mean "no reservations", while nothing is known yet.
    @Test
    fun theStreamGivesNothingAndAsksNothingBeforeTheFirstRefresh() = testScope.runTest {
        assertNull(ownList())

        assertEquals(emptyList(), sentRequests())
    }

    // My reservations and Reservation detail both follow this stream, so it has to give every change. The same list
    // once more is no change.
    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun theStreamGivesEveryChangeOnce() = testScope.runTest {
        // Arrange
        val lists = mutableListOf<List<OwnReservation>>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            ownReservations.getOwnReservationsStream(session).collect { lists += it }
        }
        loadApplesAndPears()
        api.answers("reservations/5", HttpStatusCode.NoContent, "")

        // Act
        ownReservations.refreshOwnReservations(session)
        ownReservations.cancel(5)
        runCurrent()

        // Assert
        assertEquals(listOf(listOf(apples, pears), listOf(pears)), lists)
    }

    // My reservations would otherwise lose its list when the network is gone.
    @Test
    fun aRefreshThatFailsKeepsTheLastList() = testScope.runTest {
        loadApplesAndPears()
        api.answers(
            "reservations",
            HttpStatusCode.InternalServerError,
            """{"code":"INTERNAL_ERROR","message":"Internal error"}""",
        )

        val result = ownReservations.refreshOwnReservations(session)

        assertEquals(ApiResult.Failure(ApiError.Http(500, "Internal error")), result)
        assertEquals(listOf(apples, pears), ownList())
    }

    // Two collectors can log in one after the other in the same app: neither may see the reservations of the other. A
    // collector has no id in the app, so the session tells them apart.
    @Test
    fun anotherSessionNeverGetsTheList() = testScope.runTest {
        // Arrange
        loadApplesAndPears()

        // Assert
        assertNull(ownList(otherSession))

        // Act
        reservationsAre(pearsJson)
        ownReservations.refreshOwnReservations(otherSession)

        // Assert: only the list of the last session is kept, because every login gives a new token.
        assertEquals(listOf(pears), ownList(otherSession))
        assertNull(ownList(session))
    }

    // --- Cancelling and the list (#171) ---

    @Test
    fun aCancelledReservationLeavesTheListWithoutARefresh() = testScope.runTest {
        loadApplesAndPears()
        api.answers("reservations/5", HttpStatusCode.NoContent, "")

        ownReservations.cancel(5)

        assertEquals(listOf(pears), ownList())
        assertEquals(1, refreshesSent())
    }

    // The server decides: after a 409 the reservation stays, and the ViewModel chooses whether to refresh.
    @Test
    fun aRefusedCancelChangesNothingInTheList() = testScope.runTest {
        loadApplesAndPears()
        api.answers(
            "reservations/5",
            HttpStatusCode.Conflict,
            """{"code":"CONFLICT","message":"Only an ACTIVE reservation can be cancelled"}""",
        )

        ownReservations.cancel(5)

        assertEquals(listOf(apples, pears), ownList())
        assertEquals(1, refreshesSent())
    }

    // --- Confirming the pickup (US-11, #171) ---

    private val pickedUpAt = "2026-12-20T16:30:00Z"
    private val collectedApples = apples.copy(status = ReservationStatus.COLLECTED, collectedAt = pickedUpAt)
    private val collectedApplesJson =
        reservationJson(id = 5, productId = 42, status = "COLLECTED", collectedAt = "\"$pickedUpAt\"")

    private fun confirmSucceeds() = api.answers("reservations/5/collect", HttpStatusCode.OK, collectedApplesJson)

    // The detail shows the moment as proof for the supplier, also when the list was loaded later on.
    @Test
    fun aCollectedReservationHasTheMomentOfThePickup() = testScope.runTest {
        reservationsAre(collectedApplesJson, pearsJson)
        productExists(42, "Appels")
        productExists(3, "Peren")

        ownReservations.refreshOwnReservations(session)

        assertEquals(listOf(collectedApples, pears), ownList())
    }

    // Only the status and the moment change: the answer has no product, so that comes from the list.
    @Test
    fun confirmingThePickupMakesTheReservationCollected() = testScope.runTest {
        // Arrange
        loadApplesAndPears()
        confirmSucceeds()

        // Act
        val result = ownReservations.confirmPickup(5)

        // Assert
        assertEquals(HttpMethod.Post, api.lastRequest?.method)
        assertEquals("${testApiConfig.baseUrl}reservations/5/collect", api.lastRequest?.url.toString())
        assertEquals("", api.lastRequestBody)
        assertEquals(ApiResult.Success(Unit), result)
        assertEquals(listOf(collectedApples, pears), ownList())
        assertEquals(1, refreshesSent())
    }

    // Outside the pickup window, by the clock of the server.
    @Test
    fun confirmingOutsideThePickupWindowIsAFailure() =
        refuseConfirm(HttpStatusCode.UnprocessableEntity, "DOMAIN_RULE_VIOLATION")

    // Collected, cancelled or lapsed since the list was loaded.
    @Test
    fun confirmingAHandledReservationIsAFailure() = refuseConfirm(HttpStatusCode.Conflict, "CONFLICT")

    private fun refuseConfirm(status: HttpStatusCode, code: String) = testScope.runTest {
        loadApplesAndPears()
        api.answers("reservations/5/collect", status, """{"code":"$code","message":"Cannot be collected"}""")

        val result = ownReservations.confirmPickup(5)

        assertEquals(ApiResult.Failure(ApiError.Http(status.value, "Cannot be collected")), result)
        assertEquals(listOf(apples, pears), ownList())
        assertEquals(1, refreshesSent())
    }

    // --- Going back while the request runs (#171) ---
    // That clears the ViewModel and cancels its coroutine, while the server may already have done the work. It then still
    // finishes, so the list does not stay behind.

    @Test
    fun finishesTheCancelWhenTheCallerIsCancelled() {
        api.answers("reservations/5", HttpStatusCode.NoContent, "")
        stopTheCallerOf("reservations/5", expected = listOf(pears)) { ownReservations.cancel(5) }
    }

    @Test
    fun finishesTheConfirmWhenTheCallerIsCancelled() {
        confirmSucceeds()
        stopTheCallerOf("reservations/5/collect", expected = listOf(collectedApples, pears)) {
            ownReservations.confirmPickup(5)
        }
    }

    private fun stopTheCallerOf(path: String, expected: List<OwnReservation>, call: suspend () -> Unit) =
        testScope.runTest {
            // Arrange
            loadApplesAndPears()
            val request = hold(path)
            val caller = launch { call() }
            request.arrived.await()

            // Act
            caller.cancel()
            request.release()
            caller.join()
            // The caller no longer waits for the request, so the test does.
            backgroundScope.coroutineContext.job.children.forEach { it.join() }

            // Assert
            assertEquals(expected, ownList())
        }

    // --- Late answers (#171) ---
    // A refresh that started before a change can still hold the old situation, so its answer may not undo the change.

    @Test
    fun aRefreshFromBeforeACancelDoesNotBringTheReservationBack() {
        api.answers("reservations/5", HttpStatusCode.NoContent, "")
        changeDuringRefresh("reservations", expected = listOf(pears)) { ownReservations.cancel(5) }
    }

    @Test
    fun aRefreshFromBeforeAConfirmDoesNotUndoIt() {
        confirmSucceeds()
        changeDuringRefresh("reservations", expected = listOf(collectedApples, pears)) {
            ownReservations.confirmPickup(5)
        }
    }

    // The old reservations are already in, and only a product is still on its way: the refresh did start earlier.
    @Test
    fun aRefreshThatStillWaitsForAProductDoesNotUndoAConfirm() {
        confirmSucceeds()
        changeDuringRefresh("products/42", expected = listOf(collectedApples, pears)) {
            ownReservations.confirmPickup(5)
        }
    }

    private fun changeDuringRefresh(
        heldPath: String,
        expected: List<OwnReservation>,
        change: suspend () -> ApiResult<Unit>,
    ) = testScope.runTest {
        // Arrange
        loadApplesAndPears()
        val held = hold(heldPath)
        val refresh = launch { ownReservations.refreshOwnReservations(session) }
        held.arrived.await()

        // Act
        assertEquals(ApiResult.Success(Unit), change())
        held.release()
        refresh.join()

        // Assert
        assertEquals(expected, ownList())
    }

    @Test
    fun anOlderRefreshDoesNotReplaceANewerOne() = testScope.runTest {
        // Arrange
        loadApplesAndPears()
        val older = hold("reservations")
        val olderRefresh = launch { ownReservations.refreshOwnReservations(session) }
        older.arrived.await()
        reservationsAre(pearsJson)
        ownReservations.refreshOwnReservations(session)
        assertEquals(listOf(pears), ownList())

        // Act: the older one gets the old list.
        reservationsAre(applesJson, pearsJson)
        older.release()
        olderRefresh.join()

        // Assert
        assertEquals(listOf(pears), ownList())
    }

    // The other way round: the older refresh answers first. It is applied, but that does not make the newer one old.
    @Test
    fun aNewerRefreshStillCountsAfterAnOlderOneAnswered() = testScope.runTest {
        // Arrange
        loadApplesAndPears()
        val older = hold("reservations")
        val olderRefresh = launch { ownReservations.refreshOwnReservations(session) }
        older.arrived.await()
        val newer = hold("reservations")
        val newerRefresh = launch { ownReservations.refreshOwnReservations(session) }
        newer.arrived.await()

        // Act
        older.release()
        olderRefresh.join()
        reservationsAre(pearsJson)
        newer.release()
        newerRefresh.join()

        // Assert
        assertEquals(listOf(pears), ownList())
    }
}
