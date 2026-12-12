package nl.restpartijen.app.core.error

import nl.restpartijen.app.core.network.ApiError
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

// FTD §11.2: only a network error and a 5xx can pass by themselves, so only those offer "Opnieuw". The edges of the
// 5xx range are tested on both sides, so a range that is one too wide or too narrow fails.
class CanRetryTest {
    @Test
    fun canRetryWhenThereIsNoNetwork() {
        assertTrue(ApiError.Network.canRetry())
    }

    @Test
    fun canRetryAtTheStartOfTheServerErrors() {
        assertTrue(ApiError.Http(500, "Internal server error").canRetry())
    }

    @Test
    fun canRetryAtTheEndOfTheServerErrors() {
        assertTrue(ApiError.Http(599, "Network connect timeout").canRetry())
    }

    @Test
    fun cannotRetryJustBelowTheServerErrors() {
        assertFalse(ApiError.Http(499, "Client closed request").canRetry())
    }

    @Test
    fun cannotRetryJustAboveTheServerErrors() {
        assertFalse(ApiError.Http(600, "Unknown").canRetry())
    }

    // A 401 is tried again, but by K-A3 after logging in (§8.5), not by a "Opnieuw" button on the screen.
    @Test
    fun cannotRetryWhenLoginIsRequired() {
        assertFalse(ApiError.Http(401, "Unauthorized").canRetry())
    }

    // A 404 gives the same answer again: the thing is not there.
    @Test
    fun cannotRetryWhenSomethingIsNotFound() {
        assertFalse(ApiError.Http(404, "Not found").canRetry())
    }
}
