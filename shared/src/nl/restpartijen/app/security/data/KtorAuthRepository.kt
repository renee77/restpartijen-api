package nl.restpartijen.app.security.data

import io.ktor.client.call.body
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType
import nl.restpartijen.app.core.model.Session
import nl.restpartijen.app.core.network.ApiClient
import nl.restpartijen.app.core.network.ApiResult
import nl.restpartijen.core.security.dto.LoginRequest
import nl.restpartijen.core.security.dto.LoginResponse
import nl.restpartijen.core.security.dto.RegisterRequest

/** [AuthRepository] on the API. Reaches it only through [ApiClient], so every outcome is an [ApiResult] (A-34). */
class KtorAuthRepository(private val apiClient: ApiClient) : AuthRepository {
    // A relative path: the HttpClient puts the base URL of the API in front of it (FTD §11.1).
    override suspend fun login(email: String, password: String): ApiResult<Session> = apiClient.call {
        post("auth/login") {
            // The client sets no default content type; without it ContentNegotiation does not make JSON of the body.
            contentType(ContentType.Application.Json)
            setBody(LoginRequest(email, password))
        }.body<LoginResponse>().toSession()
    }

    // The server answers 201 with the new user and no token. The app needs none of it, so the body is not read:
    // the call is a success when the status is 2xx (expectSuccess throws for the rest) and the result is Unit.
    override suspend fun register(email: String, displayName: String, password: String): ApiResult<Unit> =
        apiClient.call {
            post("auth/register") {
                contentType(ContentType.Application.Json)
                setBody(RegisterRequest(email, displayName, password))
            }
        }
}
