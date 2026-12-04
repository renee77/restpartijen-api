package nl.restpartijen.app.core.network

import io.ktor.client.plugins.logging.Logger

/**
 * A Logger for tests: collects every logged line instead of writing it, so a test can check what was logged. One
 * class for all tests, so a change in Ktor's Logger interface is fixed in one place.
 *
 * The HttpClient logs a request as one message with several lines; each line is kept on its own, the way Ktor tests
 * its own log format (OkHttpFormatTest, Ktor 3.6.0).
 */
class RecordingLogger : Logger {
    val lines = mutableListOf<String>()

    override fun log(message: String) {
        lines += message.lines()
    }
}
