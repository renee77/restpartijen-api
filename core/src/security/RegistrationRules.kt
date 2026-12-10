package nl.restpartijen.core.security

/**
 * The input rules for registering an account (A11, B-56). The server's RegistrationValidator checks them and turns a
 * broken rule into a 400 that names the field; in core so the registration form of the app (US-13) can check the
 * same rules before sending.
 *
 * An object, unlike the top-level rules of a product: the name keeps constants such as EMAIL_MAX_LENGTH readable at
 * the call site, where they are imported one by one.
 */
object RegistrationRules {
    /** Longest accepted e-mail address, after trimming. */
    const val EMAIL_MAX_LENGTH = 254

    /** Shortest accepted password. */
    const val PASSWORD_MIN_LENGTH = 8

    /** Longest accepted password. */
    const val PASSWORD_MAX_LENGTH = 64

    /** Longest accepted display name, after trimming. */
    const val DISPLAY_NAME_MAX_LENGTH = 50

    /** Exactly one @, text before and after it, a dot inside the domain, no spaces. */
    fun isSimpleEmailFormat(email: String): Boolean {
        if (email.any { it.isWhitespace() }) return false
        if (email.count { it == '@' } != 1) return false
        val (local, domain) = email.split('@')
        if (local.isEmpty() || domain.isEmpty()) return false
        val dot = domain.indexOf('.')
        return dot > 0 && dot < domain.length - 1
    }
}
