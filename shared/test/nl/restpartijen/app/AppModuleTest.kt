package nl.restpartijen.app

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.logging.Logger
import io.ktor.client.request.get
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.test.runTest
import nl.restpartijen.app.core.network.ApiClient
import nl.restpartijen.app.core.session.FakeSessionStore
import nl.restpartijen.app.core.session.SessionStore
import org.koin.core.Koin
import org.koin.core.annotation.KoinExperimentalAPI
import org.koin.core.module.Module
import org.koin.dsl.koinApplication
import org.koin.dsl.module
import org.koin.test.verify.verify
import kotlin.test.Test
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

// Every test uses koinModules, the same list RestpartijenApplication loads. A debug build loads debugModule on top
// (#96), so the checks that guard start-up run for both lists.
class AppModuleTest {
    private val releaseModules = koinModules
    private val debugModules = koinModules + debugModule

    // One test per list, so a failure says at once whether release or debug broke.
    @Test
    fun everyConstructorDependencyHasADefinitionInRelease() =
        assertEveryConstructorDependencyHasADefinition(releaseModules)

    @Test
    fun everyConstructorDependencyHasADefinitionInDebug() = assertEveryConstructorDependencyHasADefinition(debugModules)

    // With debugModule too, so a second Logger definition elsewhere fails here instead of crashing a debug build at
    // start-up.
    @Test
    fun noTypeIsDefinedTwiceInRelease() = assertNoTypeIsDefinedTwice(releaseModules)

    @Test
    fun noTypeIsDefinedTwiceInDebug() = assertNoTypeIsDefinedTwice(debugModules)

    // Configuration check: can Koin build the ApiClient from the release list? Building it is the check: get() in
    // withApiFrom throws if a definition is missing. Running the definition for real is what verify() does not do.
    // Its behaviour is tested in ApiClientTest, ApiCallTest and HttpClientTest.
    @Test
    fun providesTheApiClient() {
        withApiFrom(releaseModules) { _, _ -> }
    }

    // Release: koinModules has no Logger, so coreModule's getOrNull() gives null and nothing is logged (#96).
    @Test
    fun theReleaseListHasNoLogger() {
        withApiFrom(releaseModules) { _, koin -> assertNull(koin.getOrNull<Logger>()) }
    }

    // Debug: RestpartijenApplication adds debugModule to koinModules.
    @Test
    fun theDebugListHasALogger() {
        withApiFrom(debugModules) { _, koin -> assertNotNull(koin.getOrNull<Logger>()) }
    }

    // The HttpClient is private in ApiClient, so this checks by behaviour that coreModule gives Koin's Logger to
    // both: the HttpClient logs the request, apiCall the server's message. A recording Logger replaces
    // Logger.ANDROID, whose output a JVM test cannot read.
    @Test
    fun theApiClientLogsToTheLoggerOfKoin() {
        val recorder = RecordingLogger()
        val overrides = module {
            single<Logger> { recorder }
            single<HttpClientEngine> {
                MockEngine {
                    respond(
                        """{"code":"NOT_FOUND","message":"Product not found"}""",
                        HttpStatusCode.NotFound,
                        headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
                    )
                }
            }
        }

        withApiFrom(debugModules + overrides) { api, _ ->
            runTest { api.call { get("products/7").body<String>() } }
        }

        assertTrue(recorder.lines.any { "products/7" in it }, "no request line in ${recorder.lines}")
        assertTrue("API error 404: Product not found" in recorder.lines, "no server message in ${recorder.lines}")
    }

    // verify() is Koin's recommended module check (checkModules is deprecated), but still marked experimental.
    // It checks the constructor parameters of each declared type. It does not run definition lambdas, so a
    // definition bound to an interface (single<SessionStore> { … }) and androidContext() calls are not checked;
    // a concrete type with a Context parameter needs extraTypes = listOf(Context::class).
    // HttpClient is an extra type for the same reason: coreModule builds it inside the ApiClient definition and does
    // not define it on its own, so no repository can ask Koin for it (A-34).
    @OptIn(KoinExperimentalAPI::class)
    private fun assertEveryConstructorDependencyHasADefinition(loaded: List<Module>) {
        module { includes(loaded) }.verify(extraTypes = listOf(HttpClient::class))
    }

    // Same strict mode as the app: loading fails if two modules define the same type.
    private fun assertNoTypeIsDefinedTwice(loaded: List<Module>) {
        koinApplication {
            allowOverride(false)
            modules(loaded)
        }.close()
    }

    // Builds the ApiClient from the given modules. The real SessionStore needs an Android Context, which a JVM
    // test does not have, so the fake one overrides it.
    private fun withApiFrom(loaded: List<Module>, check: (ApiClient, Koin) -> Unit) {
        val app = koinApplication {
            allowOverride(true)
            modules(loaded + module { single<SessionStore> { FakeSessionStore() } })
        }

        try {
            check(app.koin.get<ApiClient>(), app.koin)
        } finally {
            // The HttpClient does not close an engine it was given (manageEngine = false). The HttpClient is private
            // in ApiClient, so the test closes the engine it gets from Koin.
            app.koin.get<HttpClientEngine>().close()
            app.close()
        }
    }

    // Collects every logged line, like the RecordingLogger in HttpClientLoggingTest.
    private class RecordingLogger : Logger {
        val lines = mutableListOf<String>()

        override fun log(message: String) {
            lines += message
        }
    }
}
