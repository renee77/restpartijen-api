package com.restpartijen.api.security.dto

import com.restpartijen.api.security.model.User
import kotlinx.serialization.Serializable
import nl.restpartijen.core.Role
import nl.restpartijen.core.security.dto.UserResponse

/** Maps a user to its JSON answer, without the password hash. */
fun User.toResponse(): UserResponse = UserResponse(
    id = id,
    email = email,
    displayName = displayName,
    role = role,
)
