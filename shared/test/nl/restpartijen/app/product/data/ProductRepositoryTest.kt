package nl.restpartijen.app.product.data

import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.serialization.JsonConvertException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.job
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.datetime.LocalDate
import kotlinx.serialization.json.Json
import nl.restpartijen.app.core.network.ApiError
import nl.restpartijen.app.core.network.ApiResult
import nl.restpartijen.app.core.network.FakeApi
import nl.restpartijen.app.core.network.testApiConfig
import nl.restpartijen.core.Allergen
import nl.restpartijen.core.ProductCategory
import nl.restpartijen.core.ProductStatus
import nl.restpartijen.core.product.dto.PlaceProductRequest
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.time.Duration.Companion.seconds

// The example for every repository test (FTD §13, #97): the real client of the app behind FakeApi, with one good
// answer and one error in the error model of the API. Each status of §11.2 is already tested in ApiCallTest, so a
// repository test only checks what the repository adds: the request it sends and the model it makes of the answer.
class ProductRepositoryTest {
    private val api = FakeApi()

    // One scope for the test and for the external work of the repository, so runTest runs both. backgroundScope stands
    // in for the scope of the app.
    private val testScope = TestScope()

    // Typed as the interface, the way a ViewModel sees it.
    private val repository: ProductRepository = KtorProductRepository(api.apiClient, testScope.backgroundScope)

    @AfterTest
    fun closeApi() = api.close()

    // US-02: after a scan, the form is filled in with the name and allergens from the lookup (FTD §5.1).
    @Test
    fun givesTheLookupForABarcode() = testScope.runTest {
        api.answers(
            HttpStatusCode.OK,
            """{"name":"Goudse kaas","allergens":["MILK","EGGS"],"manualEntryRequired":false}""",
        )

        val result = repository.lookup("8712345678901")

        assertEquals(HttpMethod.Get, api.lastRequest?.method)
        assertEquals("${testApiConfig.baseUrl}products/lookup/8712345678901", api.lastRequest?.url.toString())
        val expected =
            ProductLookup("Goudse kaas", setOf(Allergen.MILK, Allergen.EGGS), manualEntryRequired = false)
        assertEquals(ApiResult.Success(expected), result)
    }

    // Without a usable answer from Open Food Facts (a time-out, or the limit reached), the API still gives 200, with
    // no name, no allergens and manualEntryRequired (FTD v3 B-60). The only case where name is null.
    @Test
    fun givesAManualEntryWhenThereIsNoSuggestion() = testScope.runTest {
        api.answers(HttpStatusCode.OK, """{"name":null,"allergens":[],"manualEntryRequired":true}""")

        val result = repository.lookup("8712345678901")

        assertEquals(ApiResult.Success(ProductLookup(null, emptySet(), manualEntryRequired = true)), result)
    }

    // An unknown barcode gives 404 (FTD v3 B-60). The repository returns it as a Failure, not as an exception (A-22).
    @Test
    fun givesAFailureForAnUnknownBarcode() = testScope.runTest {
        api.answers(HttpStatusCode.NotFound, """{"code":"NOT_FOUND","message":"No product found for this barcode"}""")

        val result = repository.lookup("8712345678901")

        assertEquals(ApiResult.Failure(ApiError.Http(404, "No product found for this barcode")), result)
    }

    // An allergen the app does not know means the app was built with an older Allergen (core) than the server runs.
    // That is a programming error, not something the user can retry, so the lookup throws instead of giving a
    // Failure (FTD §11.2, the note under A-22). Leaving the unknown allergen out would be worse: the form would show a
    // product with fewer allergens than it has.
    @Test
    fun throwsForAnAllergenTheAppDoesNotKnow() = testScope.runTest {
        api.answers(
            HttpStatusCode.OK,
            """{"name":"Goudse kaas","allergens":["MILK","NEW_ONE"],"manualEntryRequired":false}""",
        )

        assertFailsWith<JsonConvertException> { repository.lookup("8712345678901") }
    }

    // US-03: My offer lists the products of the supplier with their current price in cents (FTD §5.2, §11.1). The
    // API gives only LISTED and RESERVED products, so both appear, in the order of the API. Refreshing puts the answer
    // in the source of the repository; the Flow gives what is in that source, so My offer changes along (#161).
    @Test
    fun givesTheOfferOfASupplier() = testScope.runTest {
        api.answers(
            HttpStatusCode.OK,
            "[" + productJson(id = 1, name = "Goudse kaas", status = "LISTED", currentPrice = "2.49") + "," +
                productJson(id = 2, name = "Volkorenbrood", status = "RESERVED", currentPrice = "1.5") + "]",
        )

        val result = repository.refreshSupplierProducts(7)

        assertEquals(HttpMethod.Get, api.lastRequest?.method)
        assertEquals("${testApiConfig.baseUrl}suppliers/7/products", api.lastRequest?.url.toString())
        assertEquals(ApiResult.Success(Unit), result)
        val expected = listOf(
            supplierProduct(id = 1, name = "Goudse kaas", status = ProductStatus.LISTED, currentPriceCents = 249),
            supplierProduct(id = 2, name = "Volkorenbrood", status = ProductStatus.RESERVED, currentPriceCents = 150),
        )
        assertEquals(expected, repository.getSupplierProductsStream(7).first())
    }

    // The price goes through eurosToCents, which rounds (FTD v3 B-25). As a Double, 0.29 × 100 is
    // 28.999999999999996; cutting that off would give 28 cents instead of 29.
    @Test
    fun roundsThePriceToTheNearestCent() = testScope.runTest {
        api.answers(HttpStatusCode.OK, "[" + productJson(currentPrice = "0.29") + "]")

        repository.refreshSupplierProducts(7)

        assertEquals(listOf(supplierProduct(currentPriceCents = 29)), repository.getSupplierProductsStream(7).first())
    }

    // A supplier without products is no error: the API gives 200 with an empty list, and My offer shows that.
    @Test
    fun givesAnEmptyListForASupplierWithoutProducts() = testScope.runTest {
        api.answers(HttpStatusCode.OK, "[]")

        repository.refreshSupplierProducts(7)

        assertEquals(emptyList(), repository.getSupplierProductsStream(7).first())
    }

    // An unknown supplier gives 404 (ProductService.getSupplierProducts). A Failure, not an exception (A-22).
    @Test
    fun givesAFailureForAnUnknownSupplier() = testScope.runTest {
        api.answers(HttpStatusCode.NotFound, """{"code":"NOT_FOUND","message":"Supplier not found"}""")

        val result = repository.refreshSupplierProducts(99)

        assertEquals(ApiResult.Failure(ApiError.Http(404, "Supplier not found")), result)
    }

    // A refresh that fails keeps the last list: My offer would otherwise lose its products when the network is gone.
    @Test
    fun keepsTheLastOfferWhenRefreshingFails() = testScope.runTest {
        api.answers(HttpStatusCode.OK, "[" + productJson(id = 1) + "]")
        repository.refreshSupplierProducts(7)
        api.answers(HttpStatusCode.InternalServerError, """{"code":"INTERNAL_ERROR","message":"Unexpected error"}""")

        repository.refreshSupplierProducts(7)

        // With a limit, because a lost list gives nothing at all, and first() would wait for it without end.
        val offer = withTimeoutOrNull(1.seconds) { repository.getSupplierProductsStream(7).first() }
        assertEquals(listOf(supplierProduct(id = 1)), offer)
    }

    // Two suppliers can log in one after the other in the same app: neither may see the offer of the other.
    @Test
    fun keepsTheOfferOfEachSupplierApart() = testScope.runTest {
        api.answers(HttpStatusCode.OK, "[" + productJson(id = 1) + "]")
        repository.refreshSupplierProducts(7)
        api.answers(HttpStatusCode.OK, "[" + productJson(id = 2) + "]")
        repository.refreshSupplierProducts(8)

        assertEquals(listOf(supplierProduct(id = 1)), repository.getSupplierProductsStream(7).first())
        assertEquals(listOf(supplierProduct(id = 2)), repository.getSupplierProductsStream(8).first())
    }

    // The API promises a price for every product it gives for My offer: it leaves out an expired one, also a RESERVED
    // one (#219). A missing price means app and server do not fit together. That is a programming error, so the
    // mapping throws and does not hide the product (#213, FTD A-22). Product 18 in the seed data once had this.
    @Test
    fun throwsWhenAProductHasNoCurrentPrice() = testScope.runTest {
        api.answers(
            HttpStatusCode.OK,
            "[" + productJson(id = 1, status = "LISTED", currentPrice = "2.49") + "," +
                productJson(id = 18, status = "RESERVED", currentPrice = "null") + "]",
        )

        assertFailsWith<IllegalStateException> { repository.refreshSupplierProducts(7) }
    }

    // #161: a tap in My offer opens the detail screen with only the productId (K-A1), so the screen fetches the
    // product itself from GET /products/{id}. The detail has both prices, in cents (FTD §11.1).
    @Test
    fun givesTheDetailOfAProduct() = testScope.runTest {
        api.answers(HttpStatusCode.OK, productJson(id = 5))

        val result = repository.getProduct(5)

        assertEquals(HttpMethod.Get, api.lastRequest?.method)
        assertEquals("${testApiConfig.baseUrl}products/5", api.lastRequest?.url.toString())
        assertEquals(ApiResult.Success(supplierProductDetail(id = 5)), result)
    }

    // A product can expire between loading My offer and the tap. GET /products/{id} then gives it as EXPIRED,
    // without a discount and without a current price (FTD v3 §5.7, B-18). That is a normal answer, not an error.
    @Test
    fun givesAnExpiredProductWithoutACurrentPrice() = testScope.runTest {
        api.answers(
            HttpStatusCode.OK,
            productJson(status = "EXPIRED", discountPercentage = "null", currentPrice = "null"),
        )

        val result = repository.getProduct(1)

        val expected = supplierProductDetail(status = ProductStatus.EXPIRED, currentPriceCents = null)
        assertEquals(ApiResult.Success(expected), result)
    }

    // The API gives a LISTED or RESERVED product a current price; one past its best-before comes as EXPIRED (#213).
    // A missing price then means app and server do not fit together: a programming error, so the mapping throws and
    // does not show a product without its price (FTD A-22), like Productdetail does.
    @Test
    fun throwsWhenAListedProductHasNoCurrentPrice() = testScope.runTest {
        api.answers(HttpStatusCode.OK, productJson(status = "LISTED", currentPrice = "null"))

        assertFailsWith<IllegalStateException> { repository.getProduct(1) }
    }

    @Test
    fun throwsWhenAReservedProductHasNoCurrentPrice() = testScope.runTest {
        api.answers(HttpStatusCode.OK, productJson(status = "RESERVED", currentPrice = "null"))

        assertFailsWith<IllegalStateException> { repository.getProduct(1) }
    }

    // A product that was deleted in the meantime gives 404 (B-32): a Failure, not an exception (A-22).
    @Test
    fun givesAFailureForAProductThatIsGone() = testScope.runTest {
        api.answers(HttpStatusCode.NotFound, """{"code":"NOT_FOUND","message":"Product not found"}""")

        val result = repository.getProduct(5)

        assertEquals(ApiResult.Failure(ApiError.Http(404, "Product not found")), result)
    }

    // US-03: the supplier deletes an own LISTED product. The API answers 204 without a body (FTD v3 §5.3), so there
    // is nothing to give back but the success itself.
    @Test
    fun deletesAProduct() = testScope.runTest {
        api.answers(HttpStatusCode.NoContent, "")

        val result = repository.deleteProduct(5)

        assertEquals(HttpMethod.Delete, api.lastRequest?.method)
        assertEquals("${testApiConfig.baseUrl}products/5", api.lastRequest?.url.toString())
        assertEquals(ApiResult.Success(Unit), result)
    }

    // The product was reserved after the detail was loaded: only a LISTED product can be deleted (FTD v3 §5.3). The
    // detail screen shows an error instead of the product, so this must be a Failure (A-22).
    @Test
    fun givesAFailureWhenTheProductIsNoLongerListed() = testScope.runTest {
        api.answers(HttpStatusCode.Conflict, """{"code":"CONFLICT","message":"Only a LISTED product can be deleted"}""")

        val result = repository.deleteProduct(5)

        assertEquals(ApiResult.Failure(ApiError.Http(409, "Only a LISTED product can be deleted")), result)
    }

    // #161: after a delete, the product is gone from the source too, so My offer changes without asking the API again.
    @Test
    fun takesADeletedProductOutOfTheOffer() = testScope.runTest {
        api.answers(
            HttpStatusCode.OK,
            "[" + productJson(id = 1) + "," + productJson(id = 2, name = "Volkorenbrood") + "]",
        )
        repository.refreshSupplierProducts(7)
        api.answers(HttpStatusCode.NoContent, "")

        repository.deleteProduct(1)

        val expected = listOf(supplierProduct(id = 2, name = "Volkorenbrood"))
        assertEquals(expected, repository.getSupplierProductsStream(7).first())
    }

    // Going back clears the ViewModel and cancels its coroutine, while the server may already have deleted the product.
    // The delete then still finishes, so the product does not stay behind in My offer.
    @Test
    fun finishesTheDeleteWhenTheCallerIsCancelled() = testScope.runTest {
        api.answers(HttpStatusCode.OK, "[" + productJson(id = 1) + "]")
        repository.refreshSupplierProducts(7)
        api.answers(HttpStatusCode.NoContent, "")
        val requestArrived = CompletableDeferred<Unit>()
        val answer = CompletableDeferred<Unit>()
        api.beforeAnswer = {
            requestArrived.complete(Unit)
            answer.await()
        }
        val delete = launch { repository.deleteProduct(1) }
        requestArrived.await()

        delete.cancel()
        answer.complete(Unit)
        delete.join()
        // The caller no longer waits for the delete, so the test does.
        backgroundScope.coroutineContext.job.children.forEach { it.join() }

        assertEquals(emptyList(), repository.getSupplierProductsStream(7).first())
    }

    // The server decides: a refused delete (409, reserved in the meantime) must leave the product in the list.
    @Test
    fun keepsAProductInTheOfferWhenTheDeleteIsRefused() = testScope.runTest {
        api.answers(HttpStatusCode.OK, "[" + productJson(id = 1) + "]")
        repository.refreshSupplierProducts(7)
        api.answers(HttpStatusCode.Conflict, """{"code":"CONFLICT","message":"Only a LISTED product can be deleted"}""")

        repository.deleteProduct(1)

        assertEquals(listOf(supplierProduct(id = 1)), repository.getSupplierProductsStream(7).first())
    }

    // Deleting needs a token (FTD v3 §5.3). Without a valid one the API gives 401; the repository passes it on as a
    // Failure, and the ViewModel asks for the login through LoginRetry (K-A3, FTD §8.5).
    @Test
    fun givesAFailureWithoutAValidLogin() = testScope.runTest {
        api.answers(HttpStatusCode.Unauthorized, """{"code":"UNAUTHORIZED","message":"Missing or invalid token"}""")

        val result = repository.deleteProduct(5)

        assertEquals(ApiResult.Failure(ApiError.Http(401, "Missing or invalid token")), result)
    }

    // The product is already gone, for instance deleted on another device: 404, not 409 (B-38, issue #45).
    @Test
    fun givesAFailureWhenDeletingAProductThatIsGone() = testScope.runTest {
        api.answers(HttpStatusCode.NotFound, """{"code":"NOT_FOUND","message":"Product not found"}""")

        val result = repository.deleteProduct(5)

        assertEquals(ApiResult.Failure(ApiError.Http(404, "Product not found")), result)
    }

    // US-01: the supplier places a product (FTD §5.1, #158). The repository builds the request the API asks for
    // (PlaceProductRequest in core): the price from cents back to euros, the date without a time. The API answers 201.
    @Test
    fun placesAProduct() = testScope.runTest {
        api.answers(HttpStatusCode.Created, productJson(id = 2))

        val result = repository.addProduct(newProduct())

        assertEquals(HttpMethod.Post, api.lastRequest?.method)
        assertEquals("${testApiConfig.baseUrl}products", api.lastRequest?.url.toString())
        val expected = PlaceProductRequest(
            category = ProductCategory.FRESH,
            name = "Goudse kaas",
            originalPrice = 4.98,
            bestBeforeAt = LocalDate(2026, 12, 14),
            quantity = 3,
            barcode = "8712345678901",
            allergens = setOf(Allergen.MILK),
        )
        assertEquals(expected, sentRequest())
        assertEquals(ApiResult.Success(Unit), result)
    }

    // The app counts in cents, the API in euros (FTD §11.1). 29 cents must arrive as 0.29; dividing two whole numbers
    // would give 0.
    @Test
    fun sendsThePriceInEuros() = testScope.runTest {
        api.answers(HttpStatusCode.Created, productJson(id = 2))

        repository.addProduct(newProduct(originalPriceCents = 29))

        assertEquals(0.29, sentRequest()?.originalPrice)
    }

    // Criterion 3 of #158: after 201 the new product is in My offer. The API answers with the stored product, which
    // goes into the source, so My offer changes without asking the API again. It comes last, because the API orders
    // the offer by id and a new product has the highest one.
    @Test
    fun putsAPlacedProductInTheOffer() = testScope.runTest {
        api.answers(HttpStatusCode.OK, "[" + productJson(id = 1) + "]")
        repository.refreshSupplierProducts(7)
        api.answers(HttpStatusCode.Created, productJson(id = 2, name = "Volkorenbrood"))

        repository.addProduct(newProduct())

        val expected = listOf(supplierProduct(id = 1), supplierProduct(id = 2, name = "Volkorenbrood"))
        assertEquals(expected, repository.getSupplierProductsStream(7).first())
    }

    // Without a fetched offer there is no list to add to. A list with only the new product would look like the whole
    // offer of the supplier, so the source stays as it is and My offer fetches the list itself.
    @Test
    fun doesNotStartAnOfferThatWasNotFetched() = testScope.runTest {
        api.answers(HttpStatusCode.Created, productJson(id = 2))

        repository.addProduct(newProduct())

        // With a limit, because an offer that is not there gives nothing at all, and first() would wait without end.
        val offer = withTimeoutOrNull(1.seconds) { repository.getSupplierProductsStream(7).first() }
        assertEquals(null, offer)
    }

    // Criterion 2 of #158: a broken rule gives 422 with the field (FTD §11.2), such as a best-before date that has
    // passed. The field must reach the ViewModel, so the screen can show its own text at that field.
    @Test
    fun givesAFailureWithTheFieldOfABrokenRule() = testScope.runTest {
        api.answers(HttpStatusCode.UnprocessableEntity, brokenRuleJson)

        val result = repository.addProduct(newProduct())

        val expected = ApiError.Http(422, "bestBeforeAt must be in the future", field = "bestBeforeAt")
        assertEquals(ApiResult.Failure(expected), result)
    }

    // The server decides: a product it refuses never enters the source.
    @Test
    fun keepsTheOfferWhenPlacingIsRefused() = testScope.runTest {
        api.answers(HttpStatusCode.OK, "[" + productJson(id = 1) + "]")
        repository.refreshSupplierProducts(7)
        api.answers(HttpStatusCode.UnprocessableEntity, brokenRuleJson)

        repository.addProduct(newProduct())

        assertEquals(listOf(supplierProduct(id = 1)), repository.getSupplierProductsStream(7).first())
    }

    // Placing needs the token of a supplier (FTD v3 §5.1). Without a valid one the API gives 401; the repository passes
    // it on as a Failure, and the ViewModel asks for the login through LoginRetry (criterion 4 of #158, K-A3).
    @Test
    fun givesAFailureWhenPlacingWithoutAValidLogin() = testScope.runTest {
        api.answers(HttpStatusCode.Unauthorized, """{"code":"UNAUTHORIZED","message":"Missing or invalid token"}""")

        val result = repository.addProduct(newProduct())

        assertEquals(ApiResult.Failure(ApiError.Http(401, "Missing or invalid token")), result)
    }

    // Going back clears the ViewModel and cancels its coroutine, while the server may already have stored the product.
    // Placing then still finishes, so the new product does not go missing from My offer. The same as a delete.
    @Test
    fun finishesThePlacingWhenTheCallerIsCancelled() = testScope.runTest {
        api.answers(HttpStatusCode.OK, "[" + productJson(id = 1) + "]")
        repository.refreshSupplierProducts(7)
        api.answers(HttpStatusCode.Created, productJson(id = 2, name = "Volkorenbrood"))
        val requestArrived = CompletableDeferred<Unit>()
        val answer = CompletableDeferred<Unit>()
        api.beforeAnswer = {
            requestArrived.complete(Unit)
            answer.await()
        }
        val placing = launch { repository.addProduct(newProduct()) }
        requestArrived.await()

        placing.cancel()
        answer.complete(Unit)
        placing.join()
        // The caller no longer waits for the placing, so the test does.
        backgroundScope.coroutineContext.job.children.forEach { it.join() }

        val expected = listOf(supplierProduct(id = 1), supplierProduct(id = 2, name = "Volkorenbrood"))
        assertEquals(expected, repository.getSupplierProductsStream(7).first())
    }

    // A 422 of the API for a best-before date that has passed (FTD v3 §10.2), with the field it is about.
    private val brokenRuleJson =
        """{"code":"DOMAIN_RULE_VIOLATION","message":"bestBeforeAt must be in the future","field":"bestBeforeAt"}"""

    // The product the supplier fills in on Partij toevoegen. Only the price varies in a test.
    private fun newProduct(originalPriceCents: Long = 498) = NewProduct(
        category = ProductCategory.FRESH,
        name = "Goudse kaas",
        originalPriceCents = originalPriceCents,
        bestBeforeAt = LocalDate(2026, 12, 14),
        quantity = 3,
        barcode = "8712345678901",
        allergens = setOf(Allergen.MILK),
    )

    // The body of the last request, read back as the request model of the API; null when nothing was sent.
    private fun sentRequest(): PlaceProductRequest? =
        api.lastRequestBody?.let { Json.decodeFromString<PlaceProductRequest>(it) }

    // One product as the API sends it (ProductResponse in core). Only what a test varies is a parameter; the rest
    // is fixed, and matches supplierProduct() and supplierProductDetail() below.
    private fun productJson(
        id: Long = 1,
        name: String = "Goudse kaas",
        status: String = "LISTED",
        discountPercentage: String = "50",
        currentPrice: String = "2.49",
    ) = """
        {"id":$id,"supplierId":7,"category":"FRESH","name":"$name","barcode":"8712345678901",
         "originalPrice":4.98,"bestBeforeAt":"2026-12-14T23:00:00Z","quantity":3,"status":"$status",
         "pickupWindow":{"from":"2026-12-13T16:00:00Z","until":"2026-12-13T17:00:00Z"},
         "allergens":["MILK"],"discountPercentage":$discountPercentage,"currentPrice":$currentPrice}
    """.trimIndent()

    // The detail the repository should make of productJson() with the same values.
    private fun supplierProductDetail(
        id: Long = 1,
        status: ProductStatus = ProductStatus.LISTED,
        currentPriceCents: Long? = 249,
    ) = SupplierProductDetail(
        id = id,
        name = "Goudse kaas",
        barcode = "8712345678901",
        originalPriceCents = 498,
        currentPriceCents = currentPriceCents,
        allergens = setOf(Allergen.MILK),
        status = status,
        quantity = 3,
        bestBeforeAt = "2026-12-14T23:00:00Z",
    )

    // The model the repository should make of productJson() with the same values.
    private fun supplierProduct(
        id: Long = 1,
        name: String = "Goudse kaas",
        status: ProductStatus = ProductStatus.LISTED,
        currentPriceCents: Long = 249,
    ) = SupplierProduct(
        id = id,
        name = name,
        currentPriceCents = currentPriceCents,
        allergens = setOf(Allergen.MILK),
        pickupFrom = "2026-12-13T16:00:00Z",
        pickupUntil = "2026-12-13T17:00:00Z",
        status = status,
        quantity = 3,
        bestBeforeAt = "2026-12-14T23:00:00Z",
    )
}
