package nl.restpartijen.app.reservation.data

import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.util.toMap
import kotlinx.coroutines.test.runTest
import nl.restpartijen.app.core.network.ApiError
import nl.restpartijen.app.core.network.ApiResult
import nl.restpartijen.app.core.network.FakeApi
import nl.restpartijen.app.core.network.testApiConfig
import nl.restpartijen.core.ProductCategory
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals

// A repository test in the shape of ReservationRepositoryTest (FTD §13): what the repository adds is the query with the
// filters and the model it makes (US-04, #164). The other errors of §11.2 are tested in ApiCallTest.
class SearchRepositoryTest {
    private val api = FakeApi()

    // Typed as the interface, the way DiscoverViewModel sees it.
    private val repository: SearchRepository = KtorSearchRepository(api.apiClient)

    @AfterTest
    fun closeApi() = api.close()

    // The query of the last request, by name.
    private fun sentQuery(): Map<String, List<String>>? = api.lastRequest?.url?.parameters?.toMap()

    // The JSON of SearchResultResponse in core. The app keeps prices in cents (B-25) and the order of the server:
    // soonest best-before first. The id and the coordinates of the supplier are for the map and the distance.
    @Test
    fun givesTheFoundProductsWithPricesInCents() = runTest {
        // Arrange
        api.answers(
            HttpStatusCode.OK,
            """
            [
              {"id":42,"name":"Goudse kaas","category":"FRESH",
               "supplier":{"id":7,"name":"Bakkerij Jansen","latitude":52.09,"longitude":5.12},
               "originalPrice":3.35,"discountPercentage":30,"currentPrice":2.35,"shelfLifeRemainingHours":18,
               "pickupWindow":{"from":"2026-12-28T16:00:00Z","until":"2026-12-28T17:00:00Z"}},
              {"id":3,"name":"Doperwten","category":"FROZEN",
               "supplier":{"id":8,"name":"De Vriezer","latitude":52.37,"longitude":4.89},
               "originalPrice":12.99,"discountPercentage":0,"currentPrice":12.99,"shelfLifeRemainingHours":1440,
               "pickupWindow":{"from":"2026-12-28T16:00:00Z","until":"2026-12-28T17:00:00Z"}}
            ]
            """.trimIndent(),
        )

        // Act
        val result = repository.search(SearchFilter())

        // Assert
        val expected = listOf(
            FoundProduct(
                id = 42,
                name = "Goudse kaas",
                category = ProductCategory.FRESH,
                supplierId = 7,
                supplierName = "Bakkerij Jansen",
                originalPriceCents = 335,
                discountPercentage = 30,
                currentPriceCents = 235,
                shelfLifeRemainingHours = 18,
                supplierLocation = Coordinates(latitude = 52.09, longitude = 5.12),
            ),
            FoundProduct(
                id = 3,
                name = "Doperwten",
                category = ProductCategory.FROZEN,
                supplierId = 8,
                supplierName = "De Vriezer",
                originalPriceCents = 1299,
                discountPercentage = 0,
                currentPriceCents = 1299,
                shelfLifeRemainingHours = 1440,
                supplierLocation = Coordinates(latitude = 52.37, longitude = 4.89),
            ),
        )
        assertEquals(ApiResult.Success(expected), result)
    }

    // Nothing found is an empty list, not an error.
    @Test
    fun givesAnEmptyListWhenNothingIsFound() = runTest {
        api.answers(HttpStatusCode.OK, "[]")

        val result = repository.search(SearchFilter(category = ProductCategory.AMBIENT))

        assertEquals(ApiResult.Success(emptyList()), result)
    }

    // The whole URL, so an empty parameter such as "category=" fails too: the server answers that with a 400.
    @Test
    fun sendsNoQueryWithoutFilters() = runTest {
        api.answers(HttpStatusCode.OK, "[]")

        repository.search(SearchFilter())

        assertEquals(HttpMethod.Get, api.lastRequest?.method)
        assertEquals("${testApiConfig.baseUrl}products", api.lastRequest?.url.toString())
    }

    // The server reads maxPrice in euros (B-25), so 250 cents goes along as 2.5.
    @Test
    fun sendsAllFiltersThatAreSet() = runTest {
        api.answers(HttpStatusCode.OK, "[]")

        repository.search(
            SearchFilter(category = ProductCategory.FROZEN, maxPriceCents = 250, minShelfLifeHours = 72),
        )

        val expected = mapOf(
            "category" to listOf("FROZEN"),
            "maxPrice" to listOf("2.5"),
            "minShelfLifeHours" to listOf("72"),
        )
        assertEquals(expected, sentQuery())
    }

    // FTD §15: the position of the user never goes to the API. The app calculates the distance itself, so the request
    // holds the filters and nothing else: not in the URL, and not in a body.
    @Test
    fun sendsNothingButTheFilters() = runTest {
        api.answers(HttpStatusCode.OK, "[]")

        repository.search(
            SearchFilter(category = ProductCategory.FRESH, maxPriceCents = 1000, minShelfLifeHours = 24),
        )

        assertEquals("${testApiConfig.baseUrl}products", api.lastRequest?.url.toString().substringBefore('?'))
        assertEquals(setOf("category", "maxPrice", "minShelfLifeHours"), sentQuery()?.keys)
        assertEquals("", api.lastRequestBody)
    }

    // One filter: the two that are not set stay out of the query.
    @Test
    fun sendsOnlyTheFilterThatIsSet() = runTest {
        api.answers(HttpStatusCode.OK, "[]")

        repository.search(SearchFilter(maxPriceCents = 500))

        assertEquals(mapOf("maxPrice" to listOf("5.0")), sentQuery())
    }

    // An error in the error model of the API comes back as a Failure, not as an exception (A-22).
    @Test
    fun givesAFailureWhenTheApiAnswersWithAnError() = runTest {
        api.answers(HttpStatusCode.InternalServerError, """{"code":"INTERNAL_ERROR","message":"Internal error"}""")

        val result = repository.search(SearchFilter())

        assertEquals(ApiResult.Failure(ApiError.Http(500, "Internal error")), result)
    }
}
