package nl.restpartijen.app.security.data

import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.content.TextContent
import kotlinx.coroutines.test.runTest
import nl.restpartijen.app.core.model.Role
import nl.restpartijen.app.core.model.Session
import nl.restpartijen.app.core.network.ApiError
import nl.restpartijen.app.core.network.ApiResult
import nl.restpartijen.app.core.network.FakeApi
import nl.restpartijen.app.core.network.testApiConfig
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull

// The example for the repository test of the login (US-12): the real client of the app behind FakeApi. It checks what
// the repository adds: the request it sends and the Session it makes of the answer of POST /auth/login. A supplier
// gets a supplierId in the answer (FTD v3 B-5, decision 3.8). Each status is already tested in ApiCallTest.
class AuthRepositoryTest {
    private val api = FakeApi()

    // Typed as the interface, the way a ViewModel sees it.
    private val repository: AuthRepository = KtorAuthRepository(api.apiClient)

    @AfterTest
    fun closeApi() = api.close()

    @Test
    fun givesASessionWithSupplierIdForASupplierLogin() = runTest {
        api.answers(HttpStatusCode.OK, """{"token":"test-token","role":"SUPPLIER","supplierId":1}""")

        val result = repository.login("supermarkt@mail.com", "test-password")

        assertEquals(ApiResult.Success(Session("test-token", Role.SUPPLIER, 1L)), result)
    }

    @Test
    fun givesASessionWithoutSupplierIdForACollectorLogin() = runTest {
        api.answers(HttpStatusCode.OK, """{"token":"test-token","role":"COLLECTOR"}""")

        val result = repository.login("afhaler-a@mail.com", "test-password")

        assertEquals(ApiResult.Success(Session("test-token", Role.COLLECTOR, null)), result)
    }

    // An unknown email, a removed user and a wrong password all give the same 401 and the same message, so the app
    // cannot tell which field was wrong either. The repository returns it as a Failure, not as an exception (A-22).
    @Test
    fun givesAFailureForWrongCredentials() = runTest {
        api.answers(HttpStatusCode.Unauthorized, """{"code":"UNAUTHORIZED","message":"Invalid email or password"}""")

        val result = repository.login("afhaler-a@mail.com", "wrong-password")

        assertEquals(ApiResult.Failure(ApiError.Http(401, "Invalid email or password")), result)
    }

    @Test
    fun sendsThePostWithEmailAndPasswordToTheLoginPath() = runTest {
        api.answers(HttpStatusCode.OK, """{"token":"test-token","role":"COLLECTOR"}""")

        repository.login("afhaler-a@mail.com", "test-password")

        val request = assertNotNull(api.lastRequest)
        assertEquals(HttpMethod.Post, request.method)
        assertEquals("${testApiConfig.baseUrl}auth/login", request.url.toString())
        // ContentNegotiation turns the body into JSON text.
        val body = assertIs<TextContent>(request.body)
        assertEquals("""{"email":"afhaler-a@mail.com","password":"test-password"}""", body.text)
    }

    @Test
    fun givesASuccessWithoutASessionAfterARegistration() = runTest {
        // The server answers 201 with the new user and no token (RegisterResponse).
        api.answers(
            HttpStatusCode.Created,
            """{"id":1,"email":"afhaler-a@mail.com","displayName":"DisplayName","role":"COLLECTOR"}""",
        )

        val result = repository.register("afhaler-a@mail.com", "DisplayName", "test-password")

        assertEquals(ApiResult.Success(Unit), result)
    }

    @Test
    fun givesAFailureWithTheFieldForAShortPassword() = runTest {
        api.answers(
            HttpStatusCode.BadRequest,
            """{"code":"VALIDATION_ERROR","message":"Password must be at least 8 characters","field":"password"}""",
        )

        val result = repository.register("afhaler-test@mail.com", "DisplayName", "short")

        assertEquals(
            ApiResult.Failure(ApiError.Http(400, "Password must be at least 8 characters", "password")),
            result,
        )
    }

    @Test
    fun givesAFailureForAnEmailThatAlreadyExists() = runTest {
        api.answers(HttpStatusCode.Conflict, """{"code":"CONFLICT","message":"Email is already registered"}""")

        val result = repository.register("afhaler-a@mail.com", "DisplayName", "test-password")

        assertEquals(ApiResult.Failure(ApiError.Http(409, "Email is already registered")), result)
    }

    @Test
    fun sendsThePostWithTheRegistrationToTheRegisterPath() = runTest {
        api.answers(
            HttpStatusCode.Created,
            """{"id":1,"email":"afhaler-test@mail.com","displayName":"DisplayName","role":"COLLECTOR"}""",
        )

        repository.register("afhaler-test@mail.com", "DisplayName", "test-password")

        val request = assertNotNull(api.lastRequest)
        assertEquals(HttpMethod.Post, request.method)
        assertEquals("${testApiConfig.baseUrl}auth/register", request.url.toString())
        // ContentNegotiation turns the body into JSON text.
        val body = assertIs<TextContent>(request.body)
        assertEquals(
            """{"email":"afhaler-test@mail.com","displayName":"DisplayName","password":"test-password"}""",
            body.text,
        )
    }
}
