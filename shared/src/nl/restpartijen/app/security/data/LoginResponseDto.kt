package nl.restpartijen.app.security.data

import kotlinx.serialization.Serializable
import nl.restpartijen.app.core.model.Role
import nl.restpartijen.app.core.model.Session

/**
 * The JSON of POST /auth/login, exactly as the API sends it (server/src/security/dto/LoginResponse.kt). The field
 * names are the contract with the server: kotlinx.serialization reads each JSON key into the field with the same name.
 *
 * Kept apart from [Session], the model the rest of the app uses, so a change in the API stays inside the repository.
 *
 * @property supplierId only for a supplier; the server leaves the key out for every other role, so it has a default
 *   of null
 */
@Serializable
data class LoginResponseDto(val token: String, val role: Role, val supplierId: Long? = null) {
    // The token must never end up in a log or an error message.
    override fun toString(): String = "LoginResponseDto(token=***, role=$role, supplierId=$supplierId)"
}

/** Turns the answer of the API into the model the rest of the app uses; it only translates. */
fun LoginResponseDto.toSession() = Session(token = token, role = role, supplierId = supplierId)
