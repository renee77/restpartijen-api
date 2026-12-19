package nl.restpartijen.app.security.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.hasProgressBarRangeInfo
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.v2.runComposeUiTest
import org.jetbrains.compose.resources.getString
import shared.generated.resources.Res
import shared.generated.resources.common_error
import shared.generated.resources.login_email
import shared.generated.resources.login_invalid_credentials
import shared.generated.resources.login_password
import shared.generated.resources.login_submit
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/**
 * UI tests of [AuthContent] (US-12, FTD §5.6), drawn headless on the JVM (#186). The content is stateless, so each
 * test passes in one [AuthUiState] and checks what the screen shows and what it sends.
 *
 * The expected texts come from getString, so the tests pass in every language the JVM runs in. The fields have their
 * label as contentDescription (NFR-A7), so a test finds them with it. Lives in test@jvm, like the other UI tests.
 */
class AuthContentTest {
    @Composable
    private fun Login(uiState: AuthUiState = AuthUiState.Waiting, onLogin: (String, String) -> Unit = { _, _ -> }) =
        AuthContent(
            uiState = uiState,
            onLogin = onLogin,
            onRegister = {},
            onAcceptFingerprint = {},
            onDeclineFingerprint = {},
        )

    // The main action of US-12: fill in the form, tap "Log in", and the ViewModel gets the input. The email address is
    // trimmed, the password never is.
    @Test
    fun loggingInSendsTheEmailAndThePassword() = runComposeUiTest {
        // Arrange
        var sent: Pair<String, String>? = null
        setContent { Login(onLogin = { email, password -> sent = email to password }) }

        // Act
        onNodeWithContentDescription(getString(Res.string.login_email)).performTextInput("  afhaler-a@mail.com ")
        onNodeWithContentDescription(getString(Res.string.login_password)).performTextInput("test-password")
        onNodeWithText(getString(Res.string.login_submit)).performClick()

        // Assert
        assertEquals("afhaler-a@mail.com" to "test-password", sent)
    }

    // The error situation of US-12 (FTD §5.6): one message for a wrong email or password.
    @Test
    fun wrongCredentialsShowOneMessage() = runComposeUiTest {
        // Arrange
        val message = getString(Res.string.login_invalid_credentials)

        // Act
        setContent { Login(uiState = AuthUiState.InvalidCredentials) }

        // Assert
        onNodeWithText(message).assertExists()
    }

    @Test
    fun anotherErrorShowsTheGeneralMessage() = runComposeUiTest {
        // Arrange
        val message = getString(Res.string.common_error)

        // Act
        setContent { Login(uiState = AuthUiState.Error) }

        // Assert
        onNodeWithText(message).assertExists()
    }

    // The form needs both fields; the screen only checks that they are filled in (the server decides the rest).
    @Test
    fun doesNotLogInWithEmptyFields() = runComposeUiTest {
        // Arrange
        var sent: Pair<String, String>? = null
        setContent { Login(onLogin = { email, password -> sent = email to password }) }

        // Act
        onNodeWithText(getString(Res.string.login_submit)).performClick()

        // Assert
        assertNull(sent)
    }

    // "Done" on the keyboard sends the form, like the button (FTD §5.6, #225).
    @Test
    fun doneOnTheKeyboardSendsTheForm() = runComposeUiTest {
        // Arrange
        var sent: Pair<String, String>? = null
        setContent { Login(onLogin = { email, password -> sent = email to password }) }
        onNodeWithContentDescription(getString(Res.string.login_email)).performTextInput("afhaler-a@mail.com")
        onNodeWithContentDescription(getString(Res.string.login_password)).performTextInput("test-password")

        // Act
        onNodeWithContentDescription(getString(Res.string.login_password)).performImeAction()

        // Assert
        assertEquals("afhaler-a@mail.com" to "test-password", sent)
    }

    // The password is not shown: a text field for a password reports itself as one to a screen reader.
    @Test
    fun thePasswordFieldIsAPasswordField() = runComposeUiTest {
        // Act
        setContent { Login() }

        // Assert
        onNodeWithContentDescription(getString(Res.string.login_password))
            .assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.Password))
    }

    @Test
    fun savingShowsAProgressIndicator() = runComposeUiTest {
        // Act
        setContent { Login(uiState = AuthUiState.Saving) }

        // Assert
        onNode(hasProgressBarRangeInfo(ProgressBarRangeInfo.Indeterminate)).assertExists()
    }
}
