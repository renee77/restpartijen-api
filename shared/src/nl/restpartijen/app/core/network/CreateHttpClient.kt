package nl.restpartijen.app.core.network

import io.ktor.client.HttpClient
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.defaultRequest
import io.ktor.http.Url
import io.ktor.client.plugins.logging.LogLevel
import io.ktor.client.plugins.logging.Logger
import io.ktor.client.plugins.logging.Logging
import io.ktor.client.plugins.logging.LoggingFormat
import io.ktor.http.HttpHeaders
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.json.Json
import nl.restpartijen.app.core.session.SessionStore

/**
 * Creates the one HttpClient that every repository uses (FTD §8.6).
 *
 * The engine, the session store and the address of the API come from the caller: OkHttp, the real store and
 * the emulator's address in the app; MockEngine, a fake store and a test address in tests. So a test checks
 * exactly the settings the app uses. The caller owns the engine: closing the client does not close it.
 *
 * The client sends a relative path such as `get("products")` to [ApiConfig.baseUrl], adds the token of
 * the current session for the API host only, reads JSON into @Serializable classes, ignores fields it
 * does not know, does not follow redirects, and throws for a 3xx, 4xx or 5xx response.
 *
 * With a [logger], the client logs the method, URL and status code of every request, plus the body size and,
 * for a request that gets no answer, the exception text; never headers or bodies. Without one (the default, and
 * what a release build passes), it logs nothing.
 */
fun createHttpClient(
    engine: HttpClientEngine,
    sessionStore: SessionStore,
    apiConfig: ApiConfig,
    logger: Logger? = null,
): HttpClient =
    HttpClient(engine) {
        // The base URL lives here, so no repository knows the address of the API.
        defaultRequest {
            url(apiConfig.baseUrl)
        }

        install(ContentNegotiation) {
            // A new field on the server must not break the app.
            json(Json { ignoreUnknownKeys = true })
        }

        // Timeouts from the quality scenario "Geen netwerk" (FTD §8.7).
        install(HttpTimeout) {
            connectTimeoutMillis = 5_000
            requestTimeoutMillis = 15_000
        }

        // The SessionAuthorization plugin adds the token (A-30). allowedHost and allowedProtocol keep the token away from
        // any other host and from plain http; without them, every host and protocol would get it.
        install(SessionAuthorization) {
            this.sessionStore = sessionStore
            allowedHost = apiConfig.host
            allowedProtocol = Url(apiConfig.baseUrl).protocol
        }

        // Request logging only in debug: the app passes a logger only then, so a release build does not even
        // install the plugin (FTD §16.6, #96). INFO logs no headers and no bodies; the OkHttp format gives one
        // line out and one line back.
        if (logger != null) {
            install(Logging) {
                // Without this line the plugin falls back to Logger.DEFAULT, which logs through SLF4J instead of
                // the logger the caller passed (Logger.ANDROID in the app, a recording logger in tests).
                this.logger = logger
                level = LogLevel.INFO
                format = LoggingFormat.OkHttp
                // Safety net: when headers are logged, the value of Authorization is hidden instead of the token.
                // In the OkHttp format Ktor 3.6.0 prints it as ██ and ignores the placeholder argument. INFO logs
                // no headers, so this only matters if someone later sets the level to HEADERS or ALL, the levels
                // that can leak the token (OkHttp logging-interceptor README).
                sanitizeHeader { header -> header == HttpHeaders.Authorization }
            }
        }

        // The API never redirects, so a redirect means a wrong address or something between app and server.
        // Throwing makes that visible instead of silently following it. (Ktor already drops the token when a
        // redirect goes to another host or port, so this is not about leaking the token.)
        followRedirects = false

        // A 3xx, 4xx or 5xx throws, so the conversion to ApiResult sees every error (A-22).
        expectSuccess = true
    }
