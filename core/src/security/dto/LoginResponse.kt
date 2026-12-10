package nl.restpartijen.core.security.dto

import kotlinx.serialization.Serializable
import nl.restpartijen.core.Role

/**
 * Response body of POST /api/v1/auth/login (decision 3.8).
 *
 * @property token the signed JWT for the Authorization header
 * @property role the role of the user, so the app can pick its screens without decoding the token
 * @property supplierId the supplier of a SUPPLIER user (A15); null for every other role. The server sends the key with
 *   null; the default of null also reads an answer without the key
 */
@Serializable
data class LoginResponse(val token: String, val role: Role, val supplierId: Long? = null) {
    /** Shows the token as `***`: it must never end up in a log or an error message. */
    override fun toString(): String = "LoginResponse(token=***, role=$role, supplierId=$supplierId)"
}
