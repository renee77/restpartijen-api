package nl.restpartijen.app.pricing.data

import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.serialization.JsonConvertException
import kotlinx.coroutines.test.runTest
import nl.restpartijen.app.core.network.ApiError
import nl.restpartijen.app.core.network.ApiResult
import nl.restpartijen.app.core.network.FakeApi
import nl.restpartijen.app.core.network.testApiConfig
import nl.restpartijen.core.ProductStatus
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

// The repository test of Productdetail (US-07): the real client of the app behind FakeApi, with the answer of
// GET /products/{id} as the API sends it. Each status of §11.2 is already tested in ApiCallTest, so this test only
// checks what the repository adds: the request it sends and the model it makes of the answer.
class ProductDetailRepositoryTest {
    private val api = FakeApi()

    // Typed as the interface, the way a ViewModel sees it.
    private val repository: ProductDetailRepository = KtorProductDetailRepository(api.apiClient)

    @AfterTest
    fun closeApi() = api.close()

    // US-07: the screen shows the original price, the discount and the current price, as the API gives them.
    // The API sends euros; the model has whole cents. This test also checks the request: only here, because every
    // other test sends the same one.
    @Test
    fun givesTheProductWithPriceAndDiscount() = runTest {
        api.answers(
            HttpStatusCode.OK,
            """
            {"id":42,"supplierId":1,"category":"FRESH","name":"Brood","barcode":null,"originalPrice":2.5,
            "bestBeforeAt":"2026-12-10T18:00:00Z","quantity":3,"status":"LISTED",
            "pickupWindow":{"from":"2026-12-10T16:00:00Z","until":"2026-12-10T18:00:00Z"},
            "allergens":[],"discountPercentage":30,"currentPrice":1.75}
            """.trimIndent(),
        )

        val result = repository.get(42)

        assertEquals(HttpMethod.Get, api.lastRequest?.method)
        assertEquals("${testApiConfig.baseUrl}products/42", api.lastRequest?.url.toString())
        val expected = ProductDetail(
            name = "Brood",
            originalPriceCents = 250,
            discountPercentage = 30,
            currentPriceCents = 175,
            status = ProductStatus.LISTED,
        )
        assertEquals(ApiResult.Success(expected), result)
    }

    // An expired product is still a 200, with the status EXPIRED and no discount and no current price (FTD v3 B-18).
    // The server sends both keys as null, so the test does the same.
    @Test
    fun givesTheProductWithoutPriceAndDiscountWhenExpired() = runTest {
        api.answers(
            HttpStatusCode.OK,
            """
            {"id":42,"supplierId":1,"category":"FRESH","name":"Brood","barcode":null,"originalPrice":2.5,
            "bestBeforeAt":"2026-12-10T18:00:00Z","quantity":3,"status":"EXPIRED",
            "pickupWindow":{"from":"2026-12-10T16:00:00Z","until":"2026-12-10T18:00:00Z"},
            "allergens":[],"discountPercentage":null,"currentPrice":null}
            """.trimIndent(),
        )

        val result = repository.get(42)

        val expected = ProductDetail(
            name = "Brood",
            originalPriceCents = 250,
            discountPercentage = null,
            currentPriceCents = null,
            status = ProductStatus.EXPIRED,
        )
        assertEquals(ApiResult.Success(expected), result)
    }

    // An unknown or removed product gives 404. The repository returns it as a Failure, not as an exception (A-22).
    @Test
    fun givesAFailureForAnUnknownProduct() = runTest {
        api.answers(HttpStatusCode.NotFound, """{"code":"NOT_FOUND","message":"Product not found"}""")

        val result = repository.get(42)

        assertEquals(ApiResult.Failure(ApiError.Http(404, "Product not found")), result)
    }

    // A status the app does not know means the app was built with an older ProductStatus (core) than the server
    // runs. That is a programming error, not something the user can retry, so get() throws instead of giving a
    // Failure (FTD §11.2, the note under A-22), like an allergen the app does not know.
    @Test
    fun throwsForAStatusTheAppDoesNotKnow() = runTest {
        api.answers(
            HttpStatusCode.OK,
            """
            {"id":42,"supplierId":1,"category":"FRESH","name":"Brood","barcode":null,"originalPrice":2.5,
            "bestBeforeAt":"2026-12-10T18:00:00Z","quantity":3,"status":"NEW_ONE",
            "pickupWindow":{"from":"2026-12-10T16:00:00Z","until":"2026-12-10T18:00:00Z"},
            "allergens":[],"discountPercentage":30,"currentPrice":1.75}
            """.trimIndent(),
        )

        assertFailsWith<JsonConvertException> { repository.get(42) }
    }
}
