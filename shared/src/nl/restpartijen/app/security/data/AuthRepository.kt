package nl.restpartijen.app.security.data

import nl.restpartijen.app.core.model.Session
import nl.restpartijen.app.core.network.ApiResult

/** Logging in at the API. A ViewModel only knows this interface, so its test can use a fake (FTD §8.2). */
interface AuthRepository {
    /**
     * Logs in with [email] and [password] (US-12). A wrong email or password is a Failure with status 401 (A-22).
     */
    suspend fun login(email: String, password: String): ApiResult<Session>
}
