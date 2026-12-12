package nl.restpartijen.app.security.data

import nl.restpartijen.app.core.model.Session
import nl.restpartijen.app.core.network.ApiResult

/**
 * Logging in and registering at the API. A ViewModel only knows this interface, so its test can use a fake
 * (FTD §8.2).
 */
interface AuthRepository {
    /**
     * Logs in with [email] and [password] (US-12). A wrong email or password is a Failure with status 401 (A-22).
     */
    suspend fun login(email: String, password: String): ApiResult<Session>

    /**
     * Registers a collector account (US-13). The server answers 201 with the new user and no token, so a success
     * carries nothing: the ViewModel logs in afterwards. A short password is a Failure with status 400 and the field
     * `password`; an email that is already taken is a Failure with status 409.
     */
    suspend fun register(email: String, displayName: String, password: String): ApiResult<Unit>
}
