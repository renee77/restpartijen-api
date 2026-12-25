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
import kotlin.test.assertIs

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
            pickupFrom = "2026-12-10T16:00:00Z",
            pickupUntil = "2026-12-10T18:00:00Z",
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
            pickupFrom = "2026-12-10T16:00:00Z",
            pickupUntil = "2026-12-10T18:00:00Z",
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

    // The API promises a discount and a current price for every product that is not expired (FTD v3 B-18). A missing
    // one means app and server do not fit together. That is a programming error, so get() throws instead of giving
    // a Failure or a half-filled model (#213, the note under A-22).
    @Test
    fun throwsWhenALISTEDProductHasNoCurrentPrice() = runTest {
        api.answers(HttpStatusCode.OK, productJson(status = "LISTED", discount = "30", currentPrice = "null"))

        assertFailsWith<IllegalStateException> { repository.get(42) }
    }

    @Test
    fun throwsWhenARESERVEDProductHasNoCurrentPrice() = runTest {
        api.answers(HttpStatusCode.OK, productJson(status = "RESERVED", discount = "30", currentPrice = "null"))

        assertFailsWith<IllegalStateException> { repository.get(42) }
    }

    @Test
    fun throwsWhenAProductHasNoDiscount() = runTest {
        api.answers(HttpStatusCode.OK, productJson(status = "LISTED", discount = "null", currentPrice = "1.75"))

        assertFailsWith<IllegalStateException> { repository.get(42) }
    }

    // A collected product past its best-before has no price either, but it is not expired: the status stays, and the
    // mapping does not throw (#213).
    @Test
    fun givesACollectedProductWithoutPriceAndDiscount() = runTest {
        api.answers(HttpStatusCode.OK, productJson(status = "COLLECTED", discount = "null", currentPrice = "null"))

        val result = repository.get(42)

        val expected = ProductDetail(
            "Brood",
            250,
            null,
            null,
            ProductStatus.COLLECTED,
            "2026-12-10T16:00:00Z",
            "2026-12-10T18:00:00Z",
        )
        assertEquals(ApiResult.Success(expected), result)
    }

    // US-05: after reserving, the screen shows the pickup window, which comes from the product.
    @Test
    fun givesThePickupWindowOfTheProduct() = runTest {
        // Arrange
        api.answers(HttpStatusCode.OK, productJson(status = "LISTED", discount = "30", currentPrice = "1.75"))

        // Act
        val result = repository.get(42)

        // Assert
        val product = assertIs<ApiResult.Success<ProductDetail>>(result).data
        assertEquals("2026-12-10T16:00:00Z", product.pickupFrom)
        assertEquals("2026-12-10T18:00:00Z", product.pickupUntil)
    }

    // The answer of GET /products/{id}; only what a test varies is a parameter.
    private fun productJson(status: String, discount: String, currentPrice: String) =
        """
        {"id":42,"supplierId":1,"category":"FRESH","name":"Brood","barcode":null,"originalPrice":2.5,
        "bestBeforeAt":"2026-12-10T18:00:00Z","quantity":3,"status":"$status",
        "pickupWindow":{"from":"2026-12-10T16:00:00Z","until":"2026-12-10T18:00:00Z"},
        "allergens":[],"discountPercentage":$discount,"currentPrice":$currentPrice}
        """.trimIndent()
}
