package nl.restpartijen.core.security

import nl.restpartijen.core.security.RegistrationRules.isSimpleEmailFormat
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** The e-mail format of RegistrationRules (A11): one @, text on both sides, a dot inside the domain, no spaces. */
class RegistrationRulesTest {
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
}
