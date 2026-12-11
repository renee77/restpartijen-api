package nl.restpartijen.app.security.data

import nl.restpartijen.app.core.model.Session
import nl.restpartijen.core.security.dto.LoginResponse

/**
 * Turns the answer of POST /auth/login into the model the rest of the app uses; it only translates.
 * LoginResponse comes from core, the class the server sends it with (#154). Kept apart from [Session], so a change
 * in the API stays inside the repository.
 */
fun LoginResponse.toSession() = Session(token = token, role = role, supplierId = supplierId)
