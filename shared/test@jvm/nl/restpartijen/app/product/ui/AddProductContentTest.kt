package nl.restpartijen.app.product.ui

import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.v2.runComposeUiTest
import nl.restpartijen.app.core.theme.RestpartijenTheme
import nl.restpartijen.core.Allergen
import nl.restpartijen.core.product.MAX_TEXT_LENGTH
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.getString
import shared.generated.resources.Res
import shared.generated.resources.add_product_barcode
import shared.generated.resources.add_product_barcode_invalid
import shared.generated.resources.add_product_look_up
import shared.generated.resources.add_product_name
import shared.generated.resources.add_product_name_required
import shared.generated.resources.add_product_name_too_long
import shared.generated.resources.add_product_place
import shared.generated.resources.add_product_price
import shared.generated.resources.add_product_price_invalid
import shared.generated.resources.add_product_quantity
import shared.generated.resources.add_product_quantity_invalid
import kotlin.test.Test
import kotlin.test.assertEquals

/** What the form Partij toevoegen draws and passes on (US-01, #158, FTD §5.1). */
@OptIn(ExperimentalTestApi::class)
class AddProductContentTest {

    @Test
    fun typingTheBarcodePassesItOn() = runComposeUiTest {
        // Arrange
        var barcode = ""
        showContent(AddProductUiState(), onBarcodeChange = { barcode = it })

        // Act
        onNodeWithContentDescription(getString(Res.string.add_product_barcode)).performTextInput("8712345678901")
        waitForIdle()

        // Assert
        assertEquals("8712345678901", barcode)
    }

    @Test
    fun aWrongBarcodeShowsItsMessage() = runComposeUiTest {
        // Arrange and act
        val message = Res.string.add_product_barcode_invalid
        showContent(AddProductUiState(fieldErrors = mapOf(ProductField.BARCODE to message)))

        // Assert
        onNodeWithText(getString(message), useUnmergedTree = true).assertExists()
    }

    @Test
    fun tappingLookUpCallsOnLookUp() = runComposeUiTest {
        // Arrange
        var lookedUp = 0
        showContent(AddProductUiState(), onLookUp = { lookedUp++ })

        // Act
        onNodeWithText(getString(Res.string.add_product_look_up)).performClick()

        // Assert
        assertEquals(1, lookedUp)
    }

    // One thing at a time, see lookUp() and place() in the ViewModel.
    @Test
    fun whileLookingUpBothButtonsAreOff() = runComposeUiTest {
        // Arrange and act
        showContent(AddProductUiState(lookingUp = true))

        // Assert
        onNodeWithText(getString(Res.string.add_product_look_up)).assertIsNotEnabled()
        onNodeWithText(getString(Res.string.add_product_place)).assertIsNotEnabled()
    }

    @Test
    fun typingTheNamePassesItOn() = runComposeUiTest {
        // Arrange
        var name = ""
        showContent(AddProductUiState(), onNameChange = { name = it })

        // Act
        onNodeWithContentDescription(getString(Res.string.add_product_name)).performTextInput("Goudse kaas")
        waitForIdle()

        // Assert
        assertEquals("Goudse kaas", name)
    }

    @Test
    fun tappingPlaceCallsOnPlace() = runComposeUiTest {
        // Arrange
        var placed = 0
        showContent(AddProductUiState(), onPlace = { placed++ })

        // Act
        onNodeWithText(getString(Res.string.add_product_place)).performClick()

        // Assert
        assertEquals(1, placed)
    }

    @Test
    fun anEmptyNameShowsItsMessage() = runComposeUiTest {
        // Arrange and act
        showContent(stateWithNameError(Res.string.add_product_name_required))

        // Assert
        onNodeWithText(getString(Res.string.add_product_name_required), useUnmergedTree = true).assertExists()
    }

    // The text has a place for the number (%1$d), so this also checks that the screen fills it in.
    @Test
    fun aNameThatIsTooLongShowsTheMaximum() = runComposeUiTest {
        // Arrange and act
        showContent(stateWithNameError(Res.string.add_product_name_too_long))

        // Assert
        val message = getString(Res.string.add_product_name_too_long, MAX_TEXT_LENGTH)
        onNodeWithText(message, useUnmergedTree = true).assertExists()
    }

    @Test
    fun whileSendingNothingCanBeChanged() = runComposeUiTest {
        // Arrange and act
        showContent(AddProductUiState(sending = true))

        // Assert
        onNodeWithContentDescription(getString(Res.string.add_product_name)).assertIsNotEnabled()
        onNodeWithText(getString(Res.string.add_product_place)).assertIsNotEnabled()
    }

    @Test
    fun typingThePricePassesItOn() = runComposeUiTest {
        // Arrange
        var price = ""
        showContent(AddProductUiState(), onPriceChange = { price = it })

        // Act
        onNodeWithContentDescription(getString(Res.string.add_product_price)).performTextInput("12,50")
        waitForIdle()

        // Assert
        assertEquals("12,50", price)
    }

    @Test
    fun aWrongPriceShowsItsMessage() = runComposeUiTest {
        // Arrange and act
        val message = Res.string.add_product_price_invalid
        showContent(AddProductUiState(fieldErrors = mapOf(ProductField.ORIGINAL_PRICE to message)))

        // Assert
        onNodeWithText(getString(message), useUnmergedTree = true).assertExists()
    }

    @Test
    fun typingTheQuantityPassesItOn() = runComposeUiTest {
        // Arrange
        var quantity = ""
        showContent(AddProductUiState(), onQuantityChange = { quantity = it })

        // Act
        onNodeWithContentDescription(getString(Res.string.add_product_quantity)).performTextInput("10")
        waitForIdle()

        // Assert
        assertEquals("10", quantity)
    }

    @Test
    fun aWrongQuantityShowsItsMessage() = runComposeUiTest {
        // Arrange and act
        val message = Res.string.add_product_quantity_invalid
        showContent(AddProductUiState(fieldErrors = mapOf(ProductField.QUANTITY to message)))

        // Assert
        onNodeWithText(getString(message), useUnmergedTree = true).assertExists()
    }

    private fun stateWithNameError(message: StringResource) =
        AddProductUiState(fieldErrors = mapOf(ProductField.NAME to message))

    private fun ComposeUiTest.showContent(
        uiState: AddProductUiState,
        onBarcodeChange: (String) -> Unit = {},
        onLookUp: () -> Unit = {},
        onNameChange: (String) -> Unit = {},
        onAllergenChange: (Allergen, Boolean) -> Unit = { _, _ -> },
        onPriceChange: (String) -> Unit = {},
        onQuantityChange: (String) -> Unit = {},
        onPlace: () -> Unit = {},
    ) = setContent {
        RestpartijenTheme {
            AddProductContent(
                uiState = uiState,
                onBarcodeChange = onBarcodeChange,
                onLookUp = onLookUp,
                onNameChange = onNameChange,
                onAllergenChange = onAllergenChange,
                onPriceChange = onPriceChange,
                onQuantityChange = onQuantityChange,
                onPlace = onPlace,
            )
        }
    }
}
