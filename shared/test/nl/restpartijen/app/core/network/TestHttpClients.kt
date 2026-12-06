package nl.restpartijen.app.core.network

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockRequestHandler
import io.ktor.client.plugins.logging.Logger
import nl.restpartijen.app.core.model.Session
import nl.restpartijen.app.core.session.FakeSessionStore

// The address of the API in tests. A name that cannot exist (.test is reserved), so a test can never reach a real
// server, and no test depends on the address the Android app uses.
val testApiConfig = ApiConfig(host = "api.example.test")

/**
 * Builds the real HttpClient of the app (createHttpClient) on a MockEngine, and closes every client it built.
 *
 * The routine part of a network test lives here: the client, a fake session store, and the clean-up. What a test
 * is about stays in the test itself: the handler that answers (a status, a header, or an exception), the session
 * and the logger. Repository tests use [FakeApi], which is built on this class.
 *
 * Use one per test class and call [close] in an @AfterTest function.
 */
class TestHttpClients {
    private val clients = mutableListOf<HttpClient>()

    /** A client of the app that sends every request to [handler] instead of the network. */
    fun create(session: Session? = null, logger: Logger? = null, handler: MockRequestHandler): HttpClient =
        createHttpClient(MockEngine(handler), FakeSessionStore(session), testApiConfig, logger).also { clients += it }

    /** Closes every client and its engine: a client does not close an engine it was given (manageEngine = false). */
    fun close() {
        clients.forEach {
            it.close()
            it.engine.close()
        }
    }
}
