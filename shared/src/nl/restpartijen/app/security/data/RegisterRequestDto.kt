package nl.restpartijen.app.security.data

import kotlinx.serialization.Serializable

/**
 * The JSON body of POST /auth/register (server/src/security/dto/RegisterRequest.kt). The field names are the
 * contract with the server. There is no role: the server always makes a collector account.
 *
 * The password never goes in a log or an error message, so [toString] hides it.
 */
@Serializable
data class RegisterRequestDto(val email: String, val displayName: String, val password: String) {
    override fun toString(): String = "RegisterRequestDto(email=$email, displayName=$displayName, password=***)"
}
