package nl.restpartijen.core.security.dto

import kotlinx.serialization.Serializable
import nl.restpartijen.core.Role

/**
 * JSON response for a single User.
 *
 * Kept separate from the domain model so the API contract can change without touching User, and vice versa.
 * It leaves out the password hash and the timestamps.
 *
 * @property id the user id
 * @property email the normalized e-mail address
 * @property displayName the name shown for the account
 * @property role the role of the account
 */
@Serializable
data class UserResponse(val id: Long, val email: String, val displayName: String, val role: Role)
