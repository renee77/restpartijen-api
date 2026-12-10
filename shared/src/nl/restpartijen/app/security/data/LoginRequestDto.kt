package nl.restpartijen.app.security.data

import kotlinx.serialization.Serializable

/**
 * The JSON body of POST /auth/login (server/src/security/dto/LoginRequest.kt). The field names are the contract
 * with the server. It only goes out of the app, so there is no model for it: the repository fills it from the
 * arguments of `login`.
 *
 * The password never goes in a log or an error message, so [toString] hides it.
 */
@Serializable
data class LoginRequestDto(val email: String, val password: String) {
    override fun toString(): String = "LoginRequestDto(email=$email, password=***)"
}
