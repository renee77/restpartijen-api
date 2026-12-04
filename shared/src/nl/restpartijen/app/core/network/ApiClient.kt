package nl.restpartijen.app.core.network

import io.ktor.client.HttpClient
import io.ktor.client.plugins.logging.Logger

/**
 * The only way a repository reaches the API (A-34). Koin has this class and not the [HttpClient], so a repository
 * cannot send a request that skips [apiCall]: every outcome becomes an [ApiResult] (A-22).
 *
 * A repository asks Koin for it and wraps each request in [call]:
 * `api.call { get("products").body<List<ProductDto>>() }`.
 *
 * @param client the one client of the app, from [createHttpClient] (FTD §8.6). Only for tests: AppModuleTest checks
 *   on it that a release build has no logging (§16.6). `internal` does not hide it from code in the same module, so a
 *   repository could reach it; never do that, always use [call] (A-34).
 * @param logger gets the server's message of an error response, via [apiCall]. Koin gives one only in a debug build
 *   (debugModule, #96).
 */
class ApiClient(internal val client: HttpClient, private val logger: Logger? = null) {
    /** Runs [request] on the client of the app and turns its outcome into an [ApiResult]. */
    suspend fun <T> call(request: suspend HttpClient.() -> T): ApiResult<T> = apiCall(logger) { client.request() }
}
