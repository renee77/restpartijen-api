package nl.restpartijen.app.security.ui

import nl.restpartijen.core.security.RegistrationRules

/** What is wrong with the email address (US-13). */
internal enum class EmailProblem { Required, Invalid, TooLong }

/** What is wrong with the display name. */
internal enum class DisplayNameProblem { Required, TooLong }

/** What is wrong with the password. Too short includes empty, as on the server. */
internal enum class PasswordProblem { TooShort, TooLong }

/** The problems of the three fields. A field without a problem is null. */
internal data class RegistrationProblems(
    val email: EmailProblem? = null,
    val displayName: DisplayNameProblem? = null,
    val password: PasswordProblem? = null,
) {
    /** True when at least one field has a problem. */
    val any: Boolean get() = email != null || displayName != null || password != null
}

/**
 * Checks the form with the rules that the server checks too (RegistrationRules in core, B-56), so the user sees what is
 * wrong before a request is sent. All fields are checked, so every wrong field gets its own message. The server
 * checks everything again and stays the last word. Like the server, the email address and the display name are
 * trimmed first and the password never is.
 */
internal fun checkRegistration(email: String, displayName: String, password: String): RegistrationProblems =
    RegistrationProblems(
        email = checkEmail(email.trim()),
        displayName = checkDisplayName(displayName.trim()),
        password = checkPassword(password),
    )

/**
 * Sends the input through [send], trimmed like the server does, when [checkRegistration] finds no problem. Gives the
 * problems, so the screen can show them. Nothing is sent when there is a problem.
 */
internal fun submitRegistration(
    email: String,
    displayName: String,
    password: String,
    send: (email: String, displayName: String, password: String) -> Unit,
): RegistrationProblems {
    val problems = checkRegistration(email, displayName, password)
    if (!problems.any) send(email.trim(), displayName.trim(), password)
    return problems
}

// The same order as the server: required, then too long, then the format.
private fun checkEmail(email: String): EmailProblem? = when {
    email.isEmpty() -> EmailProblem.Required
    email.length > RegistrationRules.EMAIL_MAX_LENGTH -> EmailProblem.TooLong
    !RegistrationRules.isSimpleEmailFormat(email) -> EmailProblem.Invalid
    else -> null
}

private fun checkDisplayName(displayName: String): DisplayNameProblem? = when {
    displayName.isEmpty() -> DisplayNameProblem.Required
    displayName.length > RegistrationRules.DISPLAY_NAME_MAX_LENGTH -> DisplayNameProblem.TooLong
    else -> null
}

private fun checkPassword(password: String): PasswordProblem? = when {
    password.length < RegistrationRules.PASSWORD_MIN_LENGTH -> PasswordProblem.TooShort
    password.length > RegistrationRules.PASSWORD_MAX_LENGTH -> PasswordProblem.TooLong
    else -> null
}
