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
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import shared.generated.resources.Res
import shared.generated.resources.common_error
import shared.generated.resources.error_invalid_field
import shared.generated.resources.login_email
import shared.generated.resources.login_password
import shared.generated.resources.register_display_name
import shared.generated.resources.register_email_taken
import shared.generated.resources.register_login_failed
import shared.generated.resources.register_submit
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

    RegisterContent(uiState = uiState, onRegister = viewModel::register)
}

/**
 * Draws [uiState]. The text of the three fields lives here and survives a rotation (FTD §5.8); everything else comes
 * from the ViewModel, so a test or preview can pass in any state.
 */
@Composable
fun RegisterContent(uiState: AuthUiState, onRegister: (email: String, displayName: String, password: String) -> Unit) {
    var email by rememberSaveable { mutableStateOf("") }
    var displayName by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }

    // While the registration runs, or after it is done, nothing can be changed or tapped.
    val busy = uiState == AuthUiState.Saving || uiState == AuthUiState.Done
    val canRegister = !busy && email.isNotBlank() && displayName.isNotBlank() && password.isNotEmpty()
    val submit: () -> Unit = { if (canRegister) onRegister(email.trim(), displayName.trim(), password) }

    // The server decides what is valid, so the screen only checks that all three are filled in.
    val invalidField = (uiState as? AuthUiState.InvalidField)?.field
    val checkField = stringResource(Res.string.error_invalid_field)
    val emailTaken = stringResource(Res.string.register_email_taken)

    val emailError = when {
        uiState == AuthUiState.EmailTaken -> emailTaken
        invalidField == EMAIL_FIELD -> checkField
        else -> null
    }
    val displayNameError = if (invalidField == DISPLAY_NAME_FIELD) checkField else null
    val passwordError = if (invalidField == PASSWORD_FIELD) checkField else null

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
                visualTransformation = PasswordVisualTransformation(),
            )

            PrimaryButton(
                text = stringResource(Res.string.register_submit),
                onClick = submit,
                modifier = Modifier.fillMaxWidth(),
            )

            if (busy) CircularProgressIndicator()
        }
    }
}
