package nl.restpartijen.app.security.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.KeyboardActionHandler
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.TextObfuscationMode
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedSecureTextField
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import nl.restpartijen.app.core.theme.Spacing
import nl.restpartijen.app.core.ui.PrimaryButton
import nl.restpartijen.app.core.ui.SecondaryButton
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import shared.generated.resources.Res
import shared.generated.resources.biometric_offer_accept
import shared.generated.resources.biometric_offer_decline
import shared.generated.resources.biometric_offer_text
import shared.generated.resources.biometric_offer_title
import shared.generated.resources.common_error
import shared.generated.resources.login_email
import shared.generated.resources.login_invalid_credentials
import shared.generated.resources.login_password
import shared.generated.resources.login_submit
import shared.generated.resources.login_to_register

/**
 * The login screen (US-12): email and password, and one message for a wrong email or password (FTD §5.6). The logo,
 * the title and the back arrow are in the top app bar (#243). The arrow and the back gesture of the system go through
 * the navigation, which removes this screen (K-A3).
 *
 * Navigation (S5) removes the screen after a successful login: [onLoggedIn] is called whenever the state becomes
 * [AuthUiState.Done]. After the login the user is asked whether to use the fingerprint next time (US-14); the screen
 * stays until that question is answered.
 */
@Composable
fun AuthScreen(onLoggedIn: () -> Unit, onRegister: () -> Unit) {
    val viewModel = koinViewModel<AuthViewModel>()
    // Collects only while the screen is visible, so a screen in the background does no work.
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    // Always the latest callback, without restarting the effect below when the caller passes a new lambda.
    val currentOnLoggedIn by rememberUpdatedState(onLoggedIn)

    // Runs when the state changes: once the session is saved, tell the navigation.
    LaunchedEffect(uiState) {
        if (uiState == AuthUiState.Done) currentOnLoggedIn()
    }

    AuthContent(
        uiState = uiState,
        onLogin = viewModel::login,
        onRegister = onRegister,
        onAcceptFingerprint = viewModel::acceptFingerprintOffer,
        onDeclineFingerprint = viewModel::declineFingerprintOffer,
    )
}

/**
 * Draws [uiState]. The text of the two fields lives here and survives a rotation (FTD §5.8); everything else comes
 * from the ViewModel, so a test or preview can pass in any state.
 */
@Composable
fun AuthContent(
    uiState: AuthUiState,
    onLogin: (email: String, password: String) -> Unit,
    onRegister: () -> Unit,
    onAcceptFingerprint: () -> Unit,
    onDeclineFingerprint: () -> Unit,
) {
    var email by rememberSaveable { mutableStateOf("") }
    val password = rememberTextFieldState()

    // While a login runs, while the user answers the fingerprint offer, or after it is done, nothing can be changed or
    // tapped. The ViewModel ignores a second tap anyway; this makes it visible.
    val busy = uiState == AuthUiState.Saving ||
        uiState == AuthUiState.Done ||
        uiState == AuthUiState.OfferingFingerprint
    val canLogin = !busy && email.isNotBlank() && password.text.isNotEmpty()
    val submit: () -> Unit = { if (canLogin) onLogin(email.trim(), password.text.toString()) }

    // The server decides what is a valid email and password, so the screen only checks that both are filled in.
    val message: StringResource? = when (uiState) {
        AuthUiState.InvalidCredentials -> Res.string.login_invalid_credentials
        AuthUiState.Error -> Res.string.common_error
        else -> null
    }

    Scaffold { innerPadding ->
        Column(
            modifier = Modifier.padding(innerPadding).fillMaxWidth().verticalScroll(rememberScrollState())
                .padding(Spacing.large),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Spacing.medium),
        ) {
            if (message != null) MessageBanner(text = stringResource(message))

            LabeledField(
                label = stringResource(Res.string.login_email),
                value = email,
                onValueChange = { email = it },
                enabled = !busy,
                // Both fields are marked: the message does not say which one was wrong.
                isError = uiState == AuthUiState.InvalidCredentials,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next),
            )

            LabeledPasswordField(
                label = stringResource(Res.string.login_password),
                state = password,
                enabled = !busy,
                isError = uiState == AuthUiState.InvalidCredentials,
                onSubmit = submit,
            )

            PrimaryButton(
                text = stringResource(Res.string.login_submit),
                onClick = submit,
                modifier = Modifier.fillMaxWidth(),
            )

            SecondaryButton(
                text = stringResource(Res.string.login_to_register),
                onClick = onRegister,
                modifier = Modifier.fillMaxWidth(),
            )

            if (busy) CircularProgressIndicator()
        }
    }

    // After a login on a device with a fingerprint (US-14). It lives in the state of the ViewModel, so it is still
    // there after a rotation.
    if (uiState == AuthUiState.OfferingFingerprint) {
        FingerprintOfferDialog(onAccept = onAcceptFingerprint, onDecline = onDeclineFingerprint)
    }
}

// The question after the first login or registration (FTD §5.7). A dialog takes the focus and a screen reader reads its
// title first. Closing it in another way than the two buttons (back, a tap outside) is "no", like leaving the screen:
// nothing is kept on the device. The buttons are the two of the app, so both are at least 48 dp high (NFR-A7). Not
// private: the register screen asks the same question.
@Composable
internal fun FingerprintOfferDialog(onAccept: () -> Unit, onDecline: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDecline,
        title = {
            Text(
                text = stringResource(Res.string.biometric_offer_title),
                modifier = Modifier.semantics { heading() },
            )
        },
        text = { Text(text = stringResource(Res.string.biometric_offer_text)) },
        confirmButton = {
            PrimaryButton(text = stringResource(Res.string.biometric_offer_accept), onClick = onAccept)
        },
        dismissButton = {
            SecondaryButton(text = stringResource(Res.string.biometric_offer_decline), onClick = onDecline)
        },
    )
}

// The pink box of the design: a message above the form, in the colours of the theme for an error (errorContainer).
// A polite live region: a screen reader reads the message when it appears.
@Composable
internal fun MessageBanner(text: String) {
    Surface(
        color = MaterialTheme.colorScheme.errorContainer,
        contentColor = MaterialTheme.colorScheme.onErrorContainer,
        shape = MaterialTheme.shapes.small,
        modifier = Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite },
    ) {
        Text(text = text, modifier = Modifier.padding(Spacing.medium))
    }
}

// A field with its label above it and a white background, as in the design. Material's own label floats inside the
// border, so the label is a separate text. A screen reader gets the label from the field (contentDescription), so the
// visible text is hidden from it and nothing is read twice (NFR-A7). An [errorText] is shown under the field and is
// read with it, so the error does not depend on the red border alone.
@Composable
internal fun LabeledField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    enabled: Boolean,
    isError: Boolean,
    keyboardOptions: KeyboardOptions,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    errorText: String? = null,
) {
    val container = MaterialTheme.colorScheme.surface

    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.small / 2)) {
        Text(text = label, modifier = Modifier.clearAndSetSemantics {})

        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            enabled = enabled,
            isError = isError || errorText != null,
            supportingText = errorText?.let { { Text(it) } },
            keyboardOptions = keyboardOptions,
            keyboardActions = keyboardActions,
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = container,
                unfocusedContainerColor = container,
                errorContainerColor = container,
                disabledContainerColor = container,
            ),
            modifier = Modifier.fillMaxWidth().semantics {
                contentDescription = label
                if (errorText != null) error(errorText)
            },
        )
    }
}

// The password field: the same look as LabeledField, but a SecureTextField, which hides the text itself and works
// with a TextFieldState (VisualTransformation is deprecated since Compose 1.13, #225). Hidden: not even the last typed
// character shows. The keyboard's Done sends the form, like before.
@Composable
internal fun LabeledPasswordField(
    label: String,
    state: TextFieldState,
    enabled: Boolean,
    isError: Boolean,
    onSubmit: () -> Unit,
    errorText: String? = null,
) {
    val container = MaterialTheme.colorScheme.surface
    val bringIntoViewRequester = remember { BringIntoViewRequester() }
    var hasFocus by remember { mutableStateOf(false) }
    val keyboardHeight = WindowInsets.ime.getBottom(LocalDensity.current)

    // Also runs while the keyboard slides in, so the field stays in view when the screen gets smaller.
    LaunchedEffect(hasFocus, keyboardHeight) {
        if (hasFocus) bringIntoViewRequester.bringIntoView()
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .bringIntoViewRequester(bringIntoViewRequester)
            .onFocusChanged { hasFocus = it.hasFocus },
        verticalArrangement = Arrangement.spacedBy(Spacing.small / 2),
    ) {
        Text(text = label, modifier = Modifier.clearAndSetSemantics {})

        OutlinedSecureTextField(
            state = state,
            enabled = enabled,
            isError = isError || errorText != null,
            supportingText = errorText?.let { { Text(it) } },
            textObfuscationMode = TextObfuscationMode.Hidden,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
            onKeyboardAction = KeyboardActionHandler { onSubmit() },
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = container,
                unfocusedContainerColor = container,
                errorContainerColor = container,
                disabledContainerColor = container,
            ),
            modifier = Modifier.fillMaxWidth().semantics {
                contentDescription = label
                if (errorText != null) error(errorText)
            },
        )
    }
}
