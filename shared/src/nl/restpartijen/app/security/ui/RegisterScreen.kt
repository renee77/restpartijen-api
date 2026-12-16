package nl.restpartijen.app.security.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import nl.restpartijen.app.core.theme.Spacing
import nl.restpartijen.app.core.ui.AppLogo
import nl.restpartijen.app.core.ui.PrimaryButton
import nl.restpartijen.core.security.RegistrationRules
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import shared.generated.resources.Res
import shared.generated.resources.common_error
import shared.generated.resources.error_invalid_field
import shared.generated.resources.login_email
import shared.generated.resources.login_password
import shared.generated.resources.register_display_name
import shared.generated.resources.register_display_name_required
import shared.generated.resources.register_email_invalid
import shared.generated.resources.register_email_required
import shared.generated.resources.register_email_taken
import shared.generated.resources.register_login_failed
import shared.generated.resources.register_password_too_short
import shared.generated.resources.register_submit
import shared.generated.resources.register_too_long
import shared.generated.resources.register_welcome

// The names of the fields in a 400 of POST /auth/register (server/src/security/service/RegistrationValidator.kt).
private const val EMAIL_FIELD = "email"
private const val DISPLAY_NAME_FIELD = "displayName"
private const val PASSWORD_FIELD = "password"

/**
 * The register screen (US-13): email, display name and password. After a successful registration the ViewModel logs
 * in, and [onRegistered] is called when the state becomes [AuthUiState.Done], like [AuthScreen] does for a login.
 */
@Composable
fun RegisterScreen(onRegistered: () -> Unit) {
    val viewModel = koinViewModel<AuthViewModel>()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val currentOnRegistered by rememberUpdatedState(onRegistered)

    LaunchedEffect(uiState) {
        if (uiState == AuthUiState.Done) currentOnRegistered()
    }

    // RegisterScreen(): geef de twee antwoorden door
    RegisterContent(
        uiState = uiState,
        onRegister = viewModel::register,
        onAcceptFingerprint = viewModel::acceptFingerprintOffer,
        onDeclineFingerprint = viewModel::declineFingerprintOffer,
    )
}

/**
 * Draws [uiState]. The text of the three fields lives here and survives a rotation (FTD §5.8); everything else comes
 * from the ViewModel, so a test or preview can pass in any state.
 */
// RegisterContent(): twee extra parameters
@Composable
fun RegisterContent(
    uiState: AuthUiState,
    onRegister: (email: String, displayName: String, password: String) -> Unit,
    onAcceptFingerprint: () -> Unit,
    onDeclineFingerprint: () -> Unit,
) {
    var email by rememberSaveable { mutableStateOf("") }
    var displayName by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }

    // False until the user taps "Create account" for the first time, so no message appears after the first letter.
    // After that the messages follow the input and go away as soon as a field is right.
    var submitted by rememberSaveable { mutableStateOf(false) }

    // While the registration runs, or after it is done, nothing can be changed or tapped.
    // RegisterContent(): ook tijdens het aanbod is niets te wijzigen
    val busy = uiState == AuthUiState.Saving ||
        uiState == AuthUiState.Done ||
        uiState == AuthUiState.OfferingFingerprint

    // The rules of the server (RegistrationRules in core, B-56) are checked here first, so the user sees what is
    // wrong without a request, and with a concrete text. Nothing is sent while a field is wrong. The server checks
    // everything again and stays the last word: a 400 still shows its message at the field.
    val problems = if (submitted) checkRegistration(email, displayName, password) else RegistrationProblems()
    val submit: () -> Unit = {
        if (!busy) {
            submitted = true
            submitRegistration(email, displayName, password, onRegister)
        }
    }

    val invalidField = (uiState as? AuthUiState.InvalidField)?.field
    val checkField = stringResource(Res.string.error_invalid_field)
    val emailTaken = stringResource(Res.string.register_email_taken)

    // A problem found here comes first; the message of the server is for what the server found.
    val emailError = problems.email?.message() ?: when {
        uiState == AuthUiState.EmailTaken -> emailTaken
        invalidField == EMAIL_FIELD -> checkField
        else -> null
    }
    val displayNameError =
        problems.displayName?.message() ?: if (invalidField == DISPLAY_NAME_FIELD) checkField else null
    val passwordError = problems.password?.message() ?: if (invalidField == PASSWORD_FIELD) checkField else null

    // What does not belong to one field goes in the banner. A field that this screen does not know is a problem of
    // the app, not something the user can fix, so it is the general error.
    val message: StringResource? = when {
        uiState == AuthUiState.Error -> Res.string.common_error

        uiState == AuthUiState.RegisteredNotLoggedIn -> Res.string.register_login_failed

        invalidField != null && invalidField !in setOf(EMAIL_FIELD, DISPLAY_NAME_FIELD, PASSWORD_FIELD) ->
            Res.string.common_error

        else -> null
    }

    Scaffold { innerPadding ->
        Column(
            modifier = Modifier.padding(innerPadding).fillMaxWidth().verticalScroll(rememberScrollState())
                .padding(Spacing.large),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Spacing.medium),
        ) {
            AppLogo()

            // A heading, so a screen reader user can jump to it.
            Text(
                text = stringResource(Res.string.register_welcome),
                style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier.semantics { heading() },
            )

            if (message != null) MessageBanner(text = stringResource(message))

            LabeledField(
                label = stringResource(Res.string.login_email),
                value = email,
                onValueChange = { email = it },
                enabled = !busy,
                isError = false,
                errorText = emailError,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next),
            )

            LabeledField(
                label = stringResource(Res.string.register_display_name),
                value = displayName,
                onValueChange = { displayName = it },
                enabled = !busy,
                isError = false,
                errorText = displayNameError,
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Words,
                    keyboardType = KeyboardType.Text,
                    imeAction = ImeAction.Next,
                ),
            )

            LabeledField(
                label = stringResource(Res.string.login_password),
                value = password,
                onValueChange = { password = it },
                enabled = !busy,
                isError = false,
                errorText = passwordError,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { submit() }),
                // Deprecated since Compose 1.13, like every TextField with a VisualTransformation. Suppressed until the
                // move to SecureTextField (#225).
                visualTransformation = @Suppress("DEPRECATION") PasswordVisualTransformation(),
            )

            PrimaryButton(
                text = stringResource(Res.string.register_submit),
                onClick = submit,
                modifier = Modifier.fillMaxWidth(),
            )

            if (busy) CircularProgressIndicator()
        }
    }
    // After a registration on a device with a fingerprint (US-14): the same question as after a login.
    if (uiState == AuthUiState.OfferingFingerprint) {
        FingerprintOfferDialog(onAccept = onAcceptFingerprint, onDecline = onDeclineFingerprint)
    }
}

// The texts of the problems. The numbers come from RegistrationRules in core and are an argument of the text, so
// they stand in one place only.
@Composable
private fun EmailProblem.message(): String = when (this) {
    EmailProblem.Required -> stringResource(Res.string.register_email_required)
    EmailProblem.Invalid -> stringResource(Res.string.register_email_invalid)
    EmailProblem.TooLong -> stringResource(Res.string.register_too_long, RegistrationRules.EMAIL_MAX_LENGTH)
}

@Composable
private fun DisplayNameProblem.message(): String = when (this) {
    DisplayNameProblem.Required -> stringResource(Res.string.register_display_name_required)

    DisplayNameProblem.TooLong ->
        stringResource(Res.string.register_too_long, RegistrationRules.DISPLAY_NAME_MAX_LENGTH)
}

@Composable
private fun PasswordProblem.message(): String = when (this) {
    PasswordProblem.TooShort -> stringResource(
        Res.string.register_password_too_short,
        RegistrationRules.PASSWORD_MIN_LENGTH,
    )

    PasswordProblem.TooLong -> stringResource(Res.string.register_too_long, RegistrationRules.PASSWORD_MAX_LENGTH)
}
