package nl.restpartijen.app.product.data

import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalTime
import nl.restpartijen.app.core.network.ApiError
import nl.restpartijen.app.core.network.ApiResult
import nl.restpartijen.app.core.network.FakeApi
import nl.restpartijen.app.core.network.testApiConfig
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals

// US-10: a supplier reads and replaces the own opening hours. Built like ProductRepositoryTest, the example for every
// repository test (FTD §13, #97).
class OpeningHoursRepositoryTest {
    private val api = FakeApi()

    // Typed as the interface, the way a ViewModel sees it.
    private val repository: OpeningHoursRepository = KtorOpeningHoursRepository(api.apiClient)

    // One week in both shapes: the model of the app and the JSON of the API. Tuesday and the days after Wednesday are
    // closed, so they are in neither of them.
    private val week = listOf(
        OpeningHours(DayOfWeek.MONDAY, opensAt = LocalTime(8, 0), closesAt = LocalTime(17, 0)),
        OpeningHours(DayOfWeek.WEDNESDAY, opensAt = LocalTime(8, 0), closesAt = LocalTime(21, 0)),
    )
    private val weekJson =
        """[{"day":"MONDAY","opensAt":"08:00","closesAt":"17:00"},""" +
            """{"day":"WEDNESDAY","opensAt":"08:00","closesAt":"21:00"}]"""

    @AfterTest
    fun closeApi() = api.close()

    // The API sends text; the form works with days and times, so the repository gives those.
    @Test
    fun givesTheWeekOfASupplier() = runTest {
        api.answers(HttpStatusCode.OK, weekJson)

        val result = repository.getOpeningHours(7)

        assertEquals(HttpMethod.Get, api.lastRequest?.method)
        assertEquals("${testApiConfig.baseUrl}suppliers/7/opening-hours", api.lastRequest?.url.toString())
        assertEquals(ApiResult.Success(week), result)
    }

    // An unknown supplier gives 404 (OpeningHoursService.getOpeningHours). A Failure, not an exception (A-22).
    @Test
    fun givesAFailureForAnUnknownSupplier() = runTest {
        api.answers(HttpStatusCode.NotFound, """{"code":"NOT_FOUND","message":"Supplier not found"}""")

        val result = repository.getOpeningHours(99)

        assertEquals(ApiResult.Failure(ApiError.Http(404, "Supplier not found")), result)
    }

    // PUT replaces the whole week, so every open day must be in the body: a day that is missing is closed afterwards.
    @Test
    fun sendsTheWholeWeek() = runTest {
        api.answers(HttpStatusCode.OK, weekJson)

        val result = repository.saveOpeningHours(7, week)

        assertEquals(HttpMethod.Put, api.lastRequest?.method)
        assertEquals("${testApiConfig.baseUrl}suppliers/7/opening-hours", api.lastRequest?.url.toString())
        assertEquals(weekJson, api.lastRequestBody)
        assertEquals(ApiResult.Success(Unit), result)
    }

    // The API refuses a week without an open day (422). With the field, the form shows another
    // general text than without it.
    @Test
    fun givesAFailureWithTheFieldWhenTheWeekIsRefused() = runTest {
        val message = "openingHours must contain at least one open day"
        api.answers(
            HttpStatusCode.UnprocessableEntity,
            """{"code":"DOMAIN_RULE_VIOLATION","message":"$message","field":"openingHours"}""",
        )

        val result = repository.saveOpeningHours(7, emptyList())

        assertEquals(ApiResult.Failure(ApiError.Http(422, message, field = "openingHours")), result)
    }
}
