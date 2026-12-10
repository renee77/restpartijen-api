package com.restpartijen.api.security.service

import com.restpartijen.api.shared.ValidationException
import nl.restpartijen.core.security.RegistrationRules.DISPLAY_NAME_MAX_LENGTH
import nl.restpartijen.core.security.RegistrationRules.EMAIL_MAX_LENGTH
import nl.restpartijen.core.security.RegistrationRules.PASSWORD_MAX_LENGTH
import nl.restpartijen.core.security.RegistrationRules.PASSWORD_MIN_LENGTH
import nl.restpartijen.core.security.RegistrationRules.isSimpleEmailFormat

/**
 * Checks the input for registering an account (A11) against RegistrationRules in core, the rules the app can
 * check too. Every broken rule throws a ValidationException that names the field.
 */
object RegistrationValidator {
    /** Validates registration input (A11). Stops at the first broken rule. */
    fun validate(email: String, password: String, displayName: String) {
        validateEmail(email.trim())
        validatePassword(password) // never trimmed
        validateDisplayName(displayName.trim())
    }

    /** Required, at most [EMAIL_MAX_LENGTH] characters and a simple e-mail format. */
    private fun validateEmail(email: String) {
        if (email.isEmpty()) fail("email", "Email is required")
        if (email.length > EMAIL_MAX_LENGTH) {
            fail("email", "Email can be at most $EMAIL_MAX_LENGTH characters")
        }
        if (!isSimpleEmailFormat(email)) fail("email", "Email format is invalid")
    }

    /** Between [PASSWORD_MIN_LENGTH] and [PASSWORD_MAX_LENGTH] characters. */
    private fun validatePassword(password: String) {
        if (password.length < PASSWORD_MIN_LENGTH) {
            fail("password", "Password must be at least $PASSWORD_MIN_LENGTH characters")
        }
        if (password.length > PASSWORD_MAX_LENGTH) {
            fail("password", "Password can be at most $PASSWORD_MAX_LENGTH characters")
        }
    }

    /** Required and at most [DISPLAY_NAME_MAX_LENGTH] characters. */
    private fun validateDisplayName(displayName: String) {
        if (displayName.isEmpty()) fail("displayName", "Display name is required")
        if (displayName.length > DISPLAY_NAME_MAX_LENGTH) {
            fail("displayName", "Display name can be at most $DISPLAY_NAME_MAX_LENGTH characters")
        }
    }

    /** Throws the ValidationException for one broken rule; StatusPages turns it into a 400 that names [field]. */
    private fun fail(field: String, message: String): Nothing = throw ValidationException(message, field)
}
