package nl.restpartijen.app.core.network

import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.toByteArray
import io.ktor.client.request.HttpRequestData
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import nl.restpartijen.app.core.model.Session

/**
 * A fake API for repository tests: the real createHttpClient and ApiClient of the app, with a MockEngine in
 * place of the network (FTD §13). Every repository test uses this one, so all of them test the same settings.
 * Built on [TestHttpClients], which the tests of the network layer itself use.
 *
 * Shared on purpose, and meant to grow. Does your test need something it cannot do yet, such as checking the
 * body of a POST or answering two requests differently? Add it here, instead of writing your own version in
 * your test file. Keep the addition small, and let your own test use it.
 *
 * Use one per test class and call [close] in an @AfterTest function.
 */
class FakeApi(session: Session? = null) {
    // What the fake server answers; a test changes it with answers().
    private var status = HttpStatusCode.OK
    private var body = "{}"

    // The answers of paths that have one of their own, by full URL; a test adds them with answers(path, ...).
    private val answersByUrl = mutableMapOf<String, Pair<HttpStatusCode, String>>()

    // Requests that a repository sends side by side can arrive on different threads.
    private val recording = Mutex()
    private val recorded = mutableListOf<HttpRequestData>()

    /** Every request that reached the fake server, in the order of arrival. */
    val requests: List<HttpRequestData> get() = recorded.toList()

    /** The last request that reached the fake server, so a test can check what was really sent. */
    var lastRequest: HttpRequestData? = null
        private set

    /**
     * The body of [lastRequest] as text, such as the JSON of a POST; empty for a request without a body, null until a
     * request is made.
     */
    var lastRequestBody: String? = null
        private set

    /** Runs before each answer; a test can wait in it, to look at what happens while a request is on its way. */
    var beforeAnswer: suspend () -> Unit = {}

    private val clients = TestHttpClients()

    // The Content-Type header tells ContentNegotiation that the body is JSON; without it, nothing is read.
    private val httpClient = clients.create(session = session) { request ->
        val sentBody = request.body.toByteArray().decodeToString()
        recording.withLock {
            recorded += request
            lastRequest = request
            lastRequestBody = sentBody
        }
        beforeAnswer()
        val (answerStatus, answerBody) = answersByUrl[request.url.toString()] ?: (status to body)
        val contentType = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString())
        respond(answerBody, answerStatus, contentType)
    }

    /** The ApiClient that a repository gets from Koin in the app, here in front of the fake server. */
    val apiClient = ApiClient(httpClient)

    /**
     * From now on, the fake server answers every request with [status] and the JSON [body], except a request to a path
     * with an answer of its own.
     */
    fun answers(status: HttpStatusCode, body: String) {
        this.status = status
        this.body = body
    }

    /** From now on, requests to [path], such as "products/42", get this answer instead of the general one. */
    fun answers(path: String, status: HttpStatusCode, body: String) {
        answersByUrl[testApiConfig.baseUrl + path] = status to body
    }

    /** Closes the client and its engine. */
    fun close() = clients.close()
}
