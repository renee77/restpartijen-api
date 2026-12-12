package nl.restpartijen.core.security

import nl.restpartijen.core.security.RegistrationRules.isSimpleEmailFormat
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * RegistrationRules (A11): the limits, and the e-mail format: one @, text on both sides, a dot inside the domain,
 * no spaces.
 */
class RegistrationRulesTest {
    @Test
    fun `the limits are those of A11`() {
        // Written out, so a changed constant fails here instead of moving every boundary test along with it
        assertEquals(254, RegistrationRules.EMAIL_MAX_LENGTH)
        assertEquals(8, RegistrationRules.PASSWORD_MIN_LENGTH)
        assertEquals(64, RegistrationRules.PASSWORD_MAX_LENGTH)
        assertEquals(50, RegistrationRules.DISPLAY_NAME_MAX_LENGTH)
    }

    @Test
    fun `a simple e-mail address passes`() {
        assertTrue(isSimpleEmailFormat("test@mail.com"))
    }

    @Test
    fun `email without @ is rejected`() {
        assertFalse(isSimpleEmailFormat("NotReallyAMail.com"))
    }

    @Test
    fun `email without dot is rejected`() {
        assertFalse(isSimpleEmailFormat("NotReally@AMail"))
    }

    @Test
    fun `e-mail with spaces is rejected`() {
        assertFalse(isSimpleEmailFormat("ThisIs NotAMail"))
    }

    @Test
    fun `email with two @ is rejected`() {
        // Both parts around the first @ look valid, so only the rule of one @ rejects it
        assertFalse(isSimpleEmailFormat("a@mail.com@mail.com"))
    }

    @Test
    fun `email without text before the @ is rejected`() {
        assertFalse(isSimpleEmailFormat("@mail.com"))
    }

    @Test
    fun `email with the dot at the start of the domain is rejected`() {
        assertFalse(isSimpleEmailFormat("a@.com"))
    }

    @Test
    fun `email with the dot at the end of the domain is rejected`() {
        assertFalse(isSimpleEmailFormat("a@mail."))
    }
}
