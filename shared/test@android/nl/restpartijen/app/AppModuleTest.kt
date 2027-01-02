package nl.restpartijen.app

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.logging.Logger
import io.ktor.client.plugins.logging.Logging
import io.ktor.client.plugins.pluginOrNull
import io.ktor.client.request.get
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.async
import kotlinx.coroutines.isActive
import kotlinx.coroutines.test.runTest
import nl.restpartijen.app.core.applicationScopeName
import nl.restpartijen.app.core.network.ApiClient
import nl.restpartijen.app.core.network.RecordingLogger
import nl.restpartijen.app.core.reservation.ReservationRepository
import nl.restpartijen.app.core.session.FakeSessionStore
import nl.restpartijen.app.core.session.SessionStore
import nl.restpartijen.app.product.data.KtorProductRepository
import nl.restpartijen.app.product.data.ProductRepository
import nl.restpartijen.app.reservation.data.KtorReservationRepository
import nl.restpartijen.app.reservation.data.KtorSearchRepository
import nl.restpartijen.app.reservation.data.OwnReservationsRepository
import nl.restpartijen.app.reservation.data.SearchRepository
import org.koin.core.Koin
import org.koin.core.annotation.KoinExperimentalAPI
import org.koin.core.module.Module
import org.koin.dsl.koinApplication
import org.koin.dsl.module
import org.koin.test.verify.verify
import kotlin.test.Test
import kotlin.test.assertIs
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
        withApiFrom(releaseModules) { }
    }

    // Koin gives the reserve button of US-05 the real repository, which reaches the API through the ApiClient (#168,
    // K-A2, A-34). FakeReservationRepository lives in test/ and must never be what a release build gets (FTD §8.3).
    @Test
    fun providesTheRealReservationRepository() {
        withApiFrom(releaseModules) { assertIs<KtorReservationRepository>(get<ReservationRepository>()) }
    }

    // Discover (US-04, #164) searches through the real repository.
    @Test
    fun providesTheRealSearchRepository() {
        withApiFrom(releaseModules) { assertIs<KtorSearchRepository>(get<SearchRepository>()) }
    }

    // My reservations (US-06, #170) lists and cancels through the real repository.
    @Test
    fun providesTheRealOwnReservationsRepository() {
        withApiFrom(releaseModules) { assertIs<KtorReservationRepository>(get<OwnReservationsRepository>()) }
    }

    // The real repository also needs the scope of the app, which verify() does not check: building it does.
    @Test
    fun providesTheRealProductRepository() {
        withApiFrom(releaseModules) { assertIs<KtorProductRepository>(get<ProductRepository>()) }
    }

    // One failed task must not stop the scope of the app: with an ordinary Job, every later delete would be cancelled
    // until the app restarts.
    @Test
    fun theScopeOfTheAppSurvivesAFailedTask() {
        withApiFrom(releaseModules) {
            val scope = get<CoroutineScope>(applicationScopeName)

            runTest { scope.async { error("Unexpected") }.join() }

            assertTrue(scope.isActive)
        }
    }

    // Release: koinModules has no Logger, so the client of the ApiClient must have no Logging plugin (FTD §16.6, #96).
    // Checks the result, not only that Koin has no Logger: a fallback such as `getOrNull() ?: Logger.SIMPLE` in
    // coreModule would make a release build log every URL, and only this test would catch it.
    @Test
    fun theApiClientHasNoLoggingWithoutTheDebugModule() {
        withApiFrom(releaseModules) { assertNull(it.client.pluginOrNull(Logging)) }
    }

    // Debug: RestpartijenApplication adds debugModule to koinModules.
    @Test
    fun theApiClientLogsWithTheDebugModule() {
        withApiFrom(debugModules) { assertNotNull(it.client.pluginOrNull(Logging)) }
    }

    // Checks by behaviour that coreModule gives Koin's Logger to both: the HttpClient logs the request, apiCall the
    // server's message. A recording Logger replaces Logger.ANDROID, whose output a JVM test cannot read.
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

        withApiFrom(debugModules + overrides) { api ->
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

    // Builds the ApiClient from the given modules; check can ask the same Koin for more. The real SessionStore needs
    // an Android Context, which a JVM test does not have, so the fake one overrides it.
    private fun withApiFrom(loaded: List<Module>, check: Koin.(ApiClient) -> Unit) {
        val app = koinApplication {
            allowOverride(true)
            modules(loaded + module { single<SessionStore> { FakeSessionStore() } })
        }

        try {
            // Outside the inner try: if Koin cannot build the ApiClient, that error is what the test reports.
            val api = app.koin.get<ApiClient>()
            try {
                app.koin.check(api)
            } finally {
                // The client does not close an engine it was given (manageEngine = false), so close both: the ones
                // this ApiClient really got, not a new engine from Koin.
                api.client.close()
                api.client.engine.close()
            }
        } finally {
            app.close()
        }
    }
}
