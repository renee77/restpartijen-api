package nl.restpartijen.app

import io.ktor.client.HttpClient
import io.ktor.client.plugins.logging.Logging
import io.ktor.client.plugins.pluginOrNull
import nl.restpartijen.app.core.session.FakeSessionStore
import nl.restpartijen.app.core.session.SessionStore
import org.koin.core.annotation.KoinExperimentalAPI
import org.koin.core.module.Module
import org.koin.dsl.koinApplication
import org.koin.dsl.module
import org.koin.test.verify.verify
import kotlin.test.Test
import kotlin.test.assertNotNull
import kotlin.test.assertNull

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

    // Configuration check: can Koin build the HttpClient from the release list? Building it is the check: get() in
    // withClientFrom throws if a definition is missing. Running the definition for real is what verify() does not
    // do. Its behaviour is tested in HttpClientTest.
    @Test
    fun providesTheHttpClient() {
        withClientFrom(releaseModules) { }
    }

    // Release: koinModules has no Logger, so coreModule's getOrNull() gives null and the client logs nothing (#96).
    @Test
    fun theHttpClientHasNoLoggingWithoutTheDebugModule() {
        withClientFrom(releaseModules) { assertNull(it.pluginOrNull(Logging)) }
    }

    // Debug: RestpartijenApplication adds debugModule to koinModules.
    @Test
    fun theHttpClientLogsWithTheDebugModule() {
        withClientFrom(debugModules) { assertNotNull(it.pluginOrNull(Logging)) }
    }

    // verify() is Koin's recommended module check (checkModules is deprecated), but still marked experimental.
    // It checks the constructor parameters of each declared type. It does not run definition lambdas, so a
    // definition bound to an interface (single<SessionStore> { … }) and androidContext() calls are not checked;
    // a concrete type with a Context parameter needs extraTypes = listOf(Context::class).
    @OptIn(KoinExperimentalAPI::class)
    private fun assertEveryConstructorDependencyHasADefinition(loaded: List<Module>) {
        module { includes(loaded) }.verify()
    }

    // Same strict mode as the app: loading fails if two modules define the same type.
    private fun assertNoTypeIsDefinedTwice(loaded: List<Module>) {
        koinApplication {
            allowOverride(false)
            modules(loaded)
        }.close()
    }

    // Builds the HttpClient from the given modules. The real SessionStore needs an Android Context, which a JVM
    // test does not have, so the fake one overrides it.
    private fun withClientFrom(loaded: List<Module>, check: (HttpClient) -> Unit) {
        val app = koinApplication {
            allowOverride(true)
            modules(loaded + module { single<SessionStore> { FakeSessionStore() } })
        }

        try {
            val client = app.koin.get<HttpClient>()
            try {
                check(client)
            } finally {
                // The client does not close an engine it was given (manageEngine = false), so close both.
                client.close()
                client.engine.close()
            }
        } finally {
            app.close()
        }
    }
}
