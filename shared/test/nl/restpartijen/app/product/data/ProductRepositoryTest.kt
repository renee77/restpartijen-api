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
}
