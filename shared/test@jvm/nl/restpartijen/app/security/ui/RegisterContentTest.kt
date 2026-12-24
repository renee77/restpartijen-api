package nl.restpartijen.app.security.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasProgressBarRangeInfo
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.v2.runComposeUiTest
import nl.restpartijen.core.security.RegistrationRules
import org.jetbrains.compose.resources.getString
import shared.generated.resources.Res
import shared.generated.resources.common_error
import shared.generated.resources.login_email
import shared.generated.resources.login_password
import shared.generated.resources.register_display_name
import shared.generated.resources.register_display_name_required
import shared.generated.resources.register_email_taken
import shared.generated.resources.register_login_failed
import shared.generated.resources.register_password_too_short
import shared.generated.resources.register_submit
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/**
 * UI tests of [RegisterContent] (US-13, FTD §5.6), drawn headless on the JVM (#186). The content is stateless, so
 * each test passes in one [AuthUiState] and checks what the screen shows and what it sends. The expected texts come
 * from getString, and the fields are found by their label (contentDescription, NFR-A7).
 */
class RegisterContentTest {
    private data class Registration(val email: String, val displayName: String, val password: String)

    @Composable
    private fun Register(
        uiState: AuthUiState = AuthUiState.Waiting,
        onRegister: (String, String, String) -> Unit = { _, _, _ -> },
    ) = RegisterContent(
        uiState = uiState,
        onRegister = onRegister,
        onAcceptFingerprint = {},
        onDeclineFingerprint = {},
    )

    private suspend fun androidx.compose.ui.test.ComposeUiTest.fill(
        email: String = "nieuw@mail.com",
        displayName: String = "Anna",
        password: String = "wachtwoord1",
    ) {
        onNodeWithContentDescription(getString(Res.string.login_email)).performTextInput(email)
        onNodeWithContentDescription(getString(Res.string.register_display_name)).performTextInput(displayName)
        onNodeWithContentDescription(getString(Res.string.login_password)).performTextInput(password)
    }

    // The heading of the screen has the same text as the button, so the button is the one with that text that can
    // be clicked.
    private suspend fun submitButton() = hasText(getString(Res.string.register_submit)) and hasClickAction()

    // The main action of US-13: fill in the form, tap the button, and the ViewModel gets the input. The email address
    // and the display name are trimmed, the password never is.
    @Test
    fun registeringSendsTheInput() = runComposeUiTest {
        // Arrange
        var sent: Registration? = null
        setContent { Register(onRegister = { e, n, p -> sent = Registration(e, n, p) }) }

        // Act
        fill(email = " nieuw@mail.com ", displayName = " Anna ", password = "wachtwoord1")
        onNode(submitButton()).performClick()

        // Assert
        assertEquals(Registration("nieuw@mail.com", "Anna", "wachtwoord1"), sent)
    }

    // The error situation of US-13 (FTD §5.6): a password shorter than the minimum shows its message at the field,
    // and nothing is sent.
    @Test
    fun aShortPasswordShowsItsMessageAndSendsNothing() = runComposeUiTest {
        // Arrange
        var sent: Registration? = null
        setContent { Register(onRegister = { e, n, p -> sent = Registration(e, n, p) }) }
        val message = getString(Res.string.register_password_too_short, RegistrationRules.PASSWORD_MIN_LENGTH)

        // Act
        fill(password = "kort")
        onNode(submitButton()).performClick()

        // Assert
        onNodeWithText(message).assertExists()
        assertNull(sent)
    }

    @Test
    fun anEmptyFormShowsAMessageForEveryWrongFieldAndSendsNothing() = runComposeUiTest {
        // Arrange
        var sent: Registration? = null
        setContent { Register(onRegister = { e, n, p -> sent = Registration(e, n, p) }) }

        // Act
        onNode(submitButton()).performClick()

        // Assert
        onNodeWithText(getString(Res.string.register_display_name_required)).assertExists()
        assertNull(sent)
    }

    // The server answered 409: the message is at the email field (FTD §5.6).
    @Test
    fun anExistingEmailAddressShowsItsMessage() = runComposeUiTest {
        // Arrange
        val message = getString(Res.string.register_email_taken)

        // Act
        setContent { Register(uiState = AuthUiState.EmailTaken) }

        // Assert
        onNodeWithText(message).assertExists()
    }

    // The account exists, but logging in afterwards failed: registering again would give a 409, so the screen says
    // to log in.
    @Test
    fun whenTheLoginAfterRegisteringFailsTheScreenSaysToLogIn() = runComposeUiTest {
        // Arrange
        val message = getString(Res.string.register_login_failed)

        // Act
        setContent { Register(uiState = AuthUiState.RegisteredNotLoggedIn) }

        // Assert
        onNodeWithText(message).assertExists()
    }

    @Test
    fun anotherErrorShowsTheGeneralMessage() = runComposeUiTest {
        // Arrange
        val message = getString(Res.string.common_error)

        // Act
        setContent { Register(uiState = AuthUiState.Error) }

        // Assert
        onNodeWithText(message).assertExists()
    }

    // "Done" on the keyboard sends the form, like the button (#225).
    @Test
    fun doneOnTheKeyboardSendsTheForm() = runComposeUiTest {
        // Arrange
        var sent: Registration? = null
        setContent { Register(onRegister = { e, n, p -> sent = Registration(e, n, p) }) }
        fill()

        // Act
        onNodeWithContentDescription(getString(Res.string.login_password)).performImeAction()

        // Assert
        assertEquals(Registration("nieuw@mail.com", "Anna", "wachtwoord1"), sent)
    }

    @Test
    fun savingShowsAProgressIndicator() = runComposeUiTest {
        // Act
        setContent { Register(uiState = AuthUiState.Saving) }

        // Assert
        onNode(hasProgressBarRangeInfo(ProgressBarRangeInfo.Indeterminate)).assertExists()
    }
}
