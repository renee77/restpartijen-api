package nl.restpartijen.app.core.network

import io.ktor.client.call.NoTransformationFoundException
import io.ktor.client.call.body
import io.ktor.client.plugins.ResponseException
import io.ktor.client.plugins.logging.Logger
import io.ktor.serialization.ContentConvertException
import kotlinx.io.IOException

/**
 * Runs one call to the API and turns its outcome into an [ApiResult] (A-22). The one place where the exceptions of
 * Ktor become an [ApiError], so no repository has to handle them itself.
 *
 * A repository wraps its call: `apiCall(logger) { client.get("products").body<List<ProductDto>>() }`.
 * Any other exception, such as a cancelled coroutine, is not caught: it passes through unchanged.
 *
 * @param logger gets the server's message of an error response. The app has one only in a debug build: a repository
 *   takes a `Logger?` and Koin gives it with `getOrNull()`, as coreModule does for the HttpClient (#96). Without one
 *   (the default, and what a release build gets), nothing is logged.
 */
suspend fun <T> apiCall(logger: Logger? = null, call: suspend () -> T): ApiResult<T> = try {
    ApiResult.Success(call())
} catch (e: ResponseException) {
    // The server answered with an error status. expectSuccess in createHttpClient throws for every 3xx, 4xx and 5xx;
    // the API never redirects, so a 3xx is an error too.
    val error = e.toHttpError()
    // The server's message is English and never shown (§11.2), so the log is its only place. Status and URL are
    // already in the log of the HttpClient; this adds what that log leaves out: the message from the error body.
    logger?.log("API error ${error.status}: ${error.message}" + (error.field?.let { " (field: $it)" } ?: ""))
    ApiResult.Failure(error)
} catch (e: IOException) {
    // No answer: no network, a refused connection, or a time-out (HttpRequestTimeoutException is an IOException).
    ApiResult.Failure(ApiError.Network)
}

// Reads the API's error body { code, message, field? }. Without it (an unknown path, a proxy, an HTML page) the
// status description, such as "Not Found", becomes the message: it only goes to the log, so it just has to be clear.
private suspend fun ResponseException.toHttpError(): ApiError.Http {
    val status = response.status
    val body = try {
        response.body<ErrorResponseDto>()
    } catch (e: NoTransformationFoundException) {
        null // The body is not JSON, so there is nothing to read it with.
    } catch (e: ContentConvertException) {
        null // The body says it is JSON, but it is not the error model of the API.
    }
    return ApiError.Http(status.value, body?.message ?: status.description, body?.field)
}
