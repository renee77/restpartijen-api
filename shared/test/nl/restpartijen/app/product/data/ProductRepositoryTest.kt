package nl.restpartijen.app.product.data

import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.serialization.JsonConvertException
import kotlinx.coroutines.test.runTest
import nl.restpartijen.app.core.network.ApiError
import nl.restpartijen.app.core.network.ApiResult
import nl.restpartijen.app.core.network.FakeApi
import nl.restpartijen.app.core.network.testApiConfig
import nl.restpartijen.core.Allergen
import nl.restpartijen.core.ProductStatus
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

// The example for every repository test (FTD §13, #97): the real client of the app behind FakeApi, with one good
// answer and one error in the error model of the API. Each status of §11.2 is already tested in ApiCallTest, so a
// repository test only checks what the repository adds: the request it sends and the model it makes of the answer.
class ProductRepositoryTest {
    private val api = FakeApi()

    // Typed as the interface, the way a ViewModel sees it.
    private val repository: ProductRepository = KtorProductRepository(api.apiClient)

    @AfterTest
    fun closeApi() = api.close()

    // US-02: after a scan, the form is filled in with the name and allergens from the lookup (FTD §5.1).
    @Test
    fun givesTheLookupForABarcode() = runTest {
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
    fun givesAManualEntryWhenThereIsNoSuggestion() = runTest {
        api.answers(HttpStatusCode.OK, """{"name":null,"allergens":[],"manualEntryRequired":true}""")

        val result = repository.lookup("8712345678901")

        assertEquals(ApiResult.Success(ProductLookup(null, emptySet(), manualEntryRequired = true)), result)
    }

    // An unknown barcode gives 404 (FTD v3 B-60). The repository returns it as a Failure, not as an exception (A-22).
    @Test
    fun givesAFailureForAnUnknownBarcode() = runTest {
        api.answers(HttpStatusCode.NotFound, """{"code":"NOT_FOUND","message":"No product found for this barcode"}""")

        val result = repository.lookup("8712345678901")

        assertEquals(ApiResult.Failure(ApiError.Http(404, "No product found for this barcode")), result)
    }

    // An allergen the app does not know means the app was built with an older Allergen (core) than the server runs.
    // That is a programming error, not something the user can retry, so the lookup throws instead of giving a
    // Failure (FTD §11.2, the note under A-22). Leaving the unknown allergen out would be worse: the form would show a
    // product with fewer allergens than it has.
    @Test
    fun throwsForAnAllergenTheAppDoesNotKnow() = runTest {
        api.answers(
            HttpStatusCode.OK,
            """{"name":"Goudse kaas","allergens":["MILK","NEW_ONE"],"manualEntryRequired":false}""",
        )

        assertFailsWith<JsonConvertException> { repository.lookup("8712345678901") }
    }

    // US-03: My offer lists the products of the supplier with their current price in cents (FTD §5.2, §11.1). The
    // API gives only LISTED and RESERVED products, so both appear, in the order of the API.
    @Test
    fun givesTheOfferOfASupplier() = runTest {
        api.answers(
            HttpStatusCode.OK,
            "[" + productJson(id = 1, name = "Goudse kaas", status = "LISTED", currentPrice = "2.49") + "," +
                productJson(id = 2, name = "Volkorenbrood", status = "RESERVED", currentPrice = "1.5") + "]",
        )

        val result = repository.getSupplierProducts(7)

        assertEquals(HttpMethod.Get, api.lastRequest?.method)
        assertEquals("${testApiConfig.baseUrl}suppliers/7/products", api.lastRequest?.url.toString())
        val expected = listOf(
            supplierProduct(id = 1, name = "Goudse kaas", status = ProductStatus.LISTED, currentPriceCents = 249),
            supplierProduct(id = 2, name = "Volkorenbrood", status = ProductStatus.RESERVED, currentPriceCents = 150),
        )
        assertEquals(ApiResult.Success(expected), result)
    }

    // The price goes through eurosToCents, which rounds (FTD v3 B-25). As a Double, 0.29 × 100 is
    // 28.999999999999996; cutting that off would give 28 cents instead of 29.
    @Test
    fun roundsThePriceToTheNearestCent() = runTest {
        api.answers(HttpStatusCode.OK, "[" + productJson(currentPrice = "0.29") + "]")

        val result = repository.getSupplierProducts(7)

        assertEquals(ApiResult.Success(listOf(supplierProduct(currentPriceCents = 29))), result)
    }

    // A supplier without products is no error: the API gives 200 with an empty list, and My offer shows that.
    @Test
    fun givesAnEmptyListForASupplierWithoutProducts() = runTest {
        api.answers(HttpStatusCode.OK, "[]")

        val result = repository.getSupplierProducts(7)

        assertEquals(ApiResult.Success(emptyList()), result)
    }

    // An unknown supplier gives 404 (ProductService.getSupplierProducts). A Failure, not an exception (A-22).
    @Test
    fun givesAFailureForAnUnknownSupplier() = runTest {
        api.answers(HttpStatusCode.NotFound, """{"code":"NOT_FOUND","message":"Supplier not found"}""")

        val result = repository.getSupplierProducts(99)

        assertEquals(ApiResult.Failure(ApiError.Http(404, "Supplier not found")), result)
    }

    // A reserved product past its best-before date comes without a current price (PricingService gives none, and
    // ProductService only turns a LISTED one into EXPIRED). Its reservation has lapsed too: a reservation ends with the
    // pickup window, which ends before the best-before date. Nobody can collect it any more, so My offer leaves it out,
    // like the server does with an expired LISTED product (decision Eva, 15 Dec). Product 18 in the seed data.
    @Test
    fun leavesOutAProductWithoutACurrentPrice() = runTest {
        api.answers(
            HttpStatusCode.OK,
            "[" + productJson(id = 1, status = "LISTED", currentPrice = "2.49") + "," +
                productJson(id = 18, status = "RESERVED", currentPrice = "null") + "]",
        )

        val result = repository.getSupplierProducts(7)

        assertEquals(ApiResult.Success(listOf(supplierProduct(id = 1))), result)
    }

    // One product as the API sends it (ProductResponse in core). Only what a test varies is a parameter; the rest
    // is fixed, and matches supplierProduct() below.
    private fun productJson(
        id: Long = 1,
        name: String = "Goudse kaas",
        status: String = "LISTED",
        currentPrice: String = "2.49",
    ) = """
        {"id":$id,"supplierId":7,"category":"FRESH","name":"$name","barcode":"8712345678901",
         "originalPrice":4.98,"bestBeforeAt":"2026-12-14T22:59:59Z","quantity":3,"status":"$status",
         "pickupWindow":{"from":"2026-12-13T16:00:00Z","until":"2026-12-13T17:00:00Z"},
         "allergens":["MILK"],"discountPercentage":50,"currentPrice":$currentPrice}
    """.trimIndent()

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
        bestBeforeAt = "2026-12-14T22:59:59Z",
    )
}
