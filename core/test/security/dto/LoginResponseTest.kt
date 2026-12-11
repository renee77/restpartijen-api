package nl.restpartijen.core.security.dto

import nl.restpartijen.core.Role
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** LoginResponse.toString names the class and keeps the token out of logs. */
class LoginResponseTest {
    @Test
    fun `toString names LoginResponse and masks the token`() {
        // Arrange: a response with a recognizable token
        val response = LoginResponse(token = "SecretToken123", role = Role.SUPPLIER, supplierId = 7)

        // Act
        val text = response.toString()

        // Assert: the right class, the token only as ***, the role and supplier still readable.
        // The messages leave out the text, so a failure does not print the test token.
        assertTrue(text.startsWith("LoginResponse("), "toString does not start with LoginResponse(")
        assertTrue(text.contains("token=***"), "toString does not show token=***")
        assertFalse(text.contains("SecretToken123"), "toString leaked the token")
        assertTrue(text.contains("role=SUPPLIER"), "toString does not show the role")
        assertTrue(text.contains("supplierId=7"), "toString does not show the supplierId")
    }
}
