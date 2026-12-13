package nl.restpartijen.app.security.ui

import nl.restpartijen.core.security.RegistrationRules
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull

// The check of the registration form (US-13, UT-L2) with the rules of core. The limits are never written as numbers
// here: the tests use the constants of RegistrationRules, so a change in core does not break them.
class RegistrationFormTest {
    private val email = "afhaler-a@mail.com"
    private val displayName = "Afhaler A"
    private val password = "test-password"

    // ---- Password ----

    @Test
    fun givesTooShortForAPasswordBelowTheMinimum() {
        val problems = checkRegistration(email, displayName, "a".repeat(RegistrationRules.PASSWORD_MIN_LENGTH - 1))

        assertEquals(PasswordProblem.TooShort, problems.password)
    }

    @Test
    fun givesTooShortForAnEmptyPassword() {
        assertEquals(PasswordProblem.TooShort, checkRegistration(email, displayName, "").password)
    }

    @Test
    fun acceptsAPasswordAtBothLimits() {
        val atMinimum = checkRegistration(email, displayName, "a".repeat(RegistrationRules.PASSWORD_MIN_LENGTH))
        val atMaximum = checkRegistration(email, displayName, "a".repeat(RegistrationRules.PASSWORD_MAX_LENGTH))

        assertNull(atMinimum.password)
        assertNull(atMaximum.password)
    }

    @Test
    fun givesTooLongForAPasswordAboveTheMaximum() {
        val problems = checkRegistration(email, displayName, "a".repeat(RegistrationRules.PASSWORD_MAX_LENGTH + 1))

        assertEquals(PasswordProblem.TooLong, problems.password)
    }

    @Test
    fun neverTrimsThePassword() {
        // Like the server: spaces count as characters of the password.
        val problems = checkRegistration(email, displayName, " ".repeat(RegistrationRules.PASSWORD_MIN_LENGTH))

        assertNull(problems.password)
    }

    // ---- Email address ----

    @Test
    fun givesRequiredForAnEmptyOrBlankEmail() {
        assertEquals(EmailProblem.Required, checkRegistration("", displayName, password).email)
        assertEquals(EmailProblem.Required, checkRegistration("   ", displayName, password).email)
    }

    @Test
    fun givesInvalidForAnEmailWithoutTheRightFormat() {
        assertEquals(EmailProblem.Invalid, checkRegistration("afhaler-a.mail.com", displayName, password).email)
    }

    @Test
    fun givesTooLongForAnEmailAboveTheMaximum() {
        val tooLong = "a".repeat(RegistrationRules.EMAIL_MAX_LENGTH) + "@mail.com"

        assertEquals(EmailProblem.TooLong, checkRegistration(tooLong, displayName, password).email)
    }

    @Test
    fun trimsTheEmailBeforeChecking() {
        assertNull(checkRegistration("  $email  ", displayName, password).email)
    }

    // ---- Display name ----

    @Test
    fun givesRequiredForAnEmptyOrBlankDisplayName() {
        assertEquals(DisplayNameProblem.Required, checkRegistration(email, "", password).displayName)
        assertEquals(DisplayNameProblem.Required, checkRegistration(email, "   ", password).displayName)
    }

    @Test
    fun givesTooLongForADisplayNameAboveTheMaximum() {
        val tooLong = "a".repeat(RegistrationRules.DISPLAY_NAME_MAX_LENGTH + 1)

        assertEquals(DisplayNameProblem.TooLong, checkRegistration(email, tooLong, password).displayName)
    }

    @Test
    fun trimsTheDisplayNameBeforeChecking() {
        val atMaximum = " " + "a".repeat(RegistrationRules.DISPLAY_NAME_MAX_LENGTH) + " "

        assertNull(checkRegistration(email, atMaximum, password).displayName)
    }

    // ---- The whole form ----

    @Test
    fun givesAProblemForEveryWrongFieldAtOnce() {
        val problems = checkRegistration("", "", "short")

        assertEquals(
            RegistrationProblems(EmailProblem.Required, DisplayNameProblem.Required, PasswordProblem.TooShort),
            problems,
        )
    }

    @Test
    fun givesNoProblemForAFormThatIsRight() {
        assertFalse(checkRegistration(email, displayName, password).any)
    }

    // ---- Sending ----

    @Test
    fun doesNotSendWhenThePasswordIsTooShort() {
        val sent = mutableListOf<Triple<String, String, String>>()

        val problems = submitRegistration(email, displayName, "short") { e, n, p -> sent += Triple(e, n, p) }

        // The screen shows PasswordProblem.TooShort as its own text at the password field.
        assertEquals(PasswordProblem.TooShort, problems.password)
        assertEquals(emptyList(), sent)
    }

    @Test
    fun sendsTheTrimmedEmailAndDisplayNameAndTheUntouchedPassword() {
        val sent = mutableListOf<Triple<String, String, String>>()

        val problems = submitRegistration("  $email  ", "  $displayName  ", "  $password  ") { e, n, p ->
            sent += Triple(e, n, p)
        }

        assertFalse(problems.any)
        assertEquals(listOf(Triple(email, displayName, "  $password  ")), sent)
    }
}
