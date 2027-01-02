package nl.restpartijen.app.product.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import nl.restpartijen.app.core.theme.Spacing
import nl.restpartijen.app.core.ui.PrimaryButton
import nl.restpartijen.app.core.ui.SecondaryButton
import nl.restpartijen.core.Allergen
import nl.restpartijen.core.product.MAX_TEXT_LENGTH
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import shared.generated.resources.Res
import shared.generated.resources.add_product_barcode
import shared.generated.resources.add_product_look_up
import shared.generated.resources.add_product_name
import shared.generated.resources.add_product_place
import shared.generated.resources.add_product_price
import shared.generated.resources.add_product_quantity

/**
 * The form Partij toevoegen (US-01, #158, FTD §5.1). The title and the way back are in the top bar (#206).
 */
// TODO(#158): the other fields, the general message, the login (K-A3) and leaving the screen once the product is
//  placed.
@Composable
fun AddProductScreen() {
    val viewModel = koinViewModel<AddProductViewModel>()
    // Collects only while the screen is visible, so a hidden screen does not redraw.
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    AddProductContent(
        uiState = uiState,
        onBarcodeChange = viewModel::setBarcode,
        onLookUp = viewModel::lookUp,
        onNameChange = viewModel::setName,
        onAllergenChange = viewModel::setAllergen,
        onPriceChange = viewModel::setOriginalPrice,
        onQuantityChange = viewModel::setQuantity,
        onPlace = viewModel::place,
    )
}

/**
 * Draws [uiState], so a test or preview can pass in any state (state hoisting). Only the text being typed lives in the
 * field itself, see [FormTextField].
 *
 * @param onBarcodeChange called with the whole barcode as typed after each change
 * @param onLookUp looks up the product with the typed barcode (US-02)
 * @param onNameChange called with the whole product name after each change
 * @param onAllergenChange called with an allergen and true when it is chosen, false when it is taken out
 * @param onPriceChange called with the whole price as typed after each change
 * @param onQuantityChange called with the whole number of units as typed after each change
 * @param onPlace checks the form and sends it to the API
 */
@Composable
fun AddProductContent(
    uiState: AddProductUiState,
    onBarcodeChange: (String) -> Unit,
    onLookUp: () -> Unit,
    onNameChange: (String) -> Unit,
    onAllergenChange: (Allergen, Boolean) -> Unit,
    onPriceChange: (String) -> Unit,
    onQuantityChange: (String) -> Unit,
    onPlace: () -> Unit,
) {
    // A change while the product is being sent would not be saved.
    val enabled = !uiState.sending

    Scaffold { innerPadding ->
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(Spacing.medium),
            verticalArrangement = Arrangement.spacedBy(Spacing.medium),
        ) {
            FormTextField(
                label = stringResource(Res.string.add_product_barcode),
                initialText = uiState.input.barcode,
                onTextChange = onBarcodeChange,
                keyboardType = KeyboardType.Number,
                enabled = enabled,
                errorText = uiState.fieldErrors[ProductField.BARCODE]?.let { stringResource(it) },
            )

            SecondaryButton(
                text = stringResource(Res.string.add_product_look_up),
                onClick = onLookUp,
                modifier = Modifier.fillMaxWidth(),
                enabled = enabled && !uiState.lookingUp,
            )

            FormTextField(
                label = stringResource(Res.string.add_product_name),
                initialText = uiState.input.name,
                onTextChange = onNameChange,
                enabled = enabled,
                // The number is for the message about a name that is too long; the other message has no place for it.
                errorText = uiState.fieldErrors[ProductField.NAME]?.let { stringResource(it, MAX_TEXT_LENGTH) },
            )

            FormTextField(
                label = stringResource(Res.string.add_product_price),
                initialText = uiState.input.originalPrice,
                onTextChange = onPriceChange,
                keyboardType = KeyboardType.Decimal,
                enabled = enabled,
                errorText = uiState.fieldErrors[ProductField.ORIGINAL_PRICE]?.let { stringResource(it) },
            )

            FormTextField(
                label = stringResource(Res.string.add_product_quantity),
                initialText = uiState.input.quantity,
                onTextChange = onQuantityChange,
                keyboardType = KeyboardType.Number,
                enabled = enabled,
                errorText = uiState.fieldErrors[ProductField.QUANTITY]?.let { stringResource(it) },
            )

            // Stays on when something is not right, because a grey button does not say why it is grey.
            PrimaryButton(
                text = stringResource(Res.string.add_product_place),
                onClick = onPlace,
                modifier = Modifier.fillMaxWidth(),
                enabled = enabled && !uiState.lookingUp,
            )
        }
    }
}

/**
 * A text field with its label above it and its message below it, with the look of the fields of the login screen.
 *
 * The field keeps its own text in a TextFieldState and passes each change on. The text does not come back from the
 * ViewModel, because a StateFlow can be a moment behind the keyboard (Android, "Migrate to state-based text fields").
 *
 * @param initialText the text at the start; a later change of it does not change the field
 * @param onTextChange called with the whole text after each change, and once at the start
 * @param errorText the message below the field, or null when it is right
 * @param keyboardType the keyboard to ask for; only a help, because pasted text or another keyboard can still give
 *   anything, so the ViewModel checks the text
 */
@Composable
private fun FormTextField(
    label: String,
    initialText: String,
    onTextChange: (String) -> Unit,
    enabled: Boolean,
    errorText: String?,
    keyboardType: KeyboardType = KeyboardType.Text,
) {
    val state = rememberTextFieldState(initialText)
    // The effect keeps the lambda it started with; rememberUpdatedState gives it the newest onTextChange.
    val currentOnTextChange by rememberUpdatedState(onTextChange)
    LaunchedEffect(state) {
        snapshotFlow { state.text.toString() }.collect { currentOnTextChange(it) }
    }

    val container = MaterialTheme.colorScheme.surface

    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.small / 2)) {
        // TalkBack gets the label from the field below, so it does not read it twice (NFR-A7).
        Text(text = label, modifier = Modifier.clearAndSetSemantics {})

        OutlinedTextField(
            state = state,
            modifier = Modifier
                .fillMaxWidth()
                .semantics {
                    contentDescription = label
                    if (errorText != null) error(errorText)
                },
            enabled = enabled,
            isError = errorText != null,
            supportingText = errorText?.let { { Text(text = it) } },
            keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
            lineLimits = TextFieldLineLimits.SingleLine,
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = container,
                unfocusedContainerColor = container,
                errorContainerColor = container,
                disabledContainerColor = container,
            ),
        )
    }
}
