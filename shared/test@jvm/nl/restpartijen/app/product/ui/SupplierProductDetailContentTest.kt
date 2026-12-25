package nl.restpartijen.app.product.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasProgressBarRangeInfo
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.width
import androidx.navigationevent.DirectNavigationEventInput
import androidx.navigationevent.compose.LocalNavigationEventDispatcherOwner
import nl.restpartijen.app.core.error.ErrorMessage
import nl.restpartijen.app.core.ui.formatBestBefore
import nl.restpartijen.app.core.ui.formatPrice
import nl.restpartijen.core.Allergen
import nl.restpartijen.core.ProductStatus
import org.jetbrains.compose.resources.getString
import shared.generated.resources.Res
import shared.generated.resources.allergen_celery
import shared.generated.resources.allergen_milk
import shared.generated.resources.common_back
import shared.generated.resources.common_cancel
import shared.generated.resources.common_retry
import shared.generated.resources.error_network
import shared.generated.resources.error_not_found
import shared.generated.resources.supplier_detail_allergens
import shared.generated.resources.supplier_detail_barcode
import shared.generated.resources.supplier_detail_best_before
import shared.generated.resources.supplier_detail_change
import shared.generated.resources.supplier_detail_collected
import shared.generated.resources.supplier_detail_current_price
import shared.generated.resources.supplier_detail_delete
import shared.generated.resources.supplier_detail_delete_text
import shared.generated.resources.supplier_detail_delete_title
import shared.generated.resources.supplier_detail_expired
import shared.generated.resources.supplier_detail_none_given
import shared.generated.resources.supplier_detail_original_price
import shared.generated.resources.supplier_detail_quantity
import shared.generated.resources.supplier_detail_reserved_explanation
import shared.generated.resources.supplier_detail_whole_batch
import shared.generated.resources.supplier_offer_status_listed
import shared.generated.resources.supplier_offer_status_reserved
import java.util.Locale
import kotlin.math.absoluteValue
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * UI tests of [SupplierProductDetailContent] (US-03, #161, FTD §5.2), drawn headless on the JVM (#186). The content is
 * stateless, so each test passes in one [SupplierProductDetailUiState] and checks what the screen shows.
 *
 * The expected texts come from getString, so the tests pass in every language the JVM runs in. Lives in test@jvm, like
 * the other UI tests, because runComposeUiTest does not run as an Android unit test.
 */
class SupplierProductDetailContentTest {
    @Test
    fun loadingShowsAProgressIndicator() = runComposeUiTest {
        // Act
        showContent(SupplierProductDetailUiState.Loading)

        // Assert: CircularProgressIndicator without a progress value reports itself as indeterminate.
        onNode(hasProgressBarRangeInfo(ProgressBarRangeInfo.Indeterminate)).assertExists()
    }

    @Test
    fun anErrorThatAllowsRetryShowsTheMessageAndRetry() = runComposeUiTest {
        // Arrange
        val message = getString(Res.string.error_network)
        val retry = getString(Res.string.common_retry)
        val error = SupplierProductDetailUiState.Error(ErrorMessage(Res.string.error_network), canRetry = true)

        // Act
        showContent(error)

        // Assert
        onNodeWithText(message).assertExists()
        onNodeWithText(retry).assertExists()
    }

    @Test
    fun tappingRetryCallsOnRetry() = runComposeUiTest {
        // Arrange
        var retries = 0
        val error = SupplierProductDetailUiState.Error(ErrorMessage(Res.string.error_network), canRetry = true)
        showContent(error, onRetry = { retries++ })

        // Act
        onNodeWithText(getString(Res.string.common_retry)).performClick()

        // Assert
        assertEquals(1, retries)
    }

    @Test
    fun anErrorWithoutRetryShowsOnlyTheMessage() = runComposeUiTest {
        // Arrange: a product that is gone (404), where trying again does not help.
        val message = getString(Res.string.error_not_found)
        val retry = getString(Res.string.common_retry)
        val error = SupplierProductDetailUiState.Error(ErrorMessage(Res.string.error_not_found), canRetry = false)

        // Act
        showContent(error)

        // Assert
        onNodeWithText(message).assertExists()
        onNodeWithText(retry).assertDoesNotExist()
    }

    @Test
    fun tappingBackGoesBack() = runComposeUiTest {
        // Arrange: a product that is gone (404), where going back is the only way out.
        var backs = 0
        val error = SupplierProductDetailUiState.Error(ErrorMessage(Res.string.error_not_found), canRetry = false)
        showContent(error, onBack = { backs++ })

        // Act: substring, because the button also has an arrow in front of the word.
        onNodeWithText(getString(Res.string.common_back), substring = true).performClick()

        // Assert
        assertEquals(1, backs)
    }

    @Test
    fun aListedProductShowsItsNameStatusAndBothPrices() = runComposeUiTest {
        // Arrange: the formatting itself is tested in PriceFormatTest; this test checks that the screen passes it the
        // right values. On the JVM, LocalLocale follows the default Locale.
        val languageTag = Locale.getDefault().toLanguageTag()
        val available = getString(Res.string.supplier_offer_status_listed)
        val originalPrice = getString(Res.string.supplier_detail_original_price)
        val currentPrice = getString(Res.string.supplier_detail_current_price)
        val product = supplierProductDetail(status = ProductStatus.LISTED)
        val state = SupplierProductDetailUiState.ShowProduct(product, canChange = true, deleting = false)

        // Act
        showContent(state)

        // Assert
        onNodeWithText("Goudse kaas").assertExists()
        onNodeWithText(available).assertExists()
        onRow(originalPrice, formatPrice(498, languageTag)).assertExists()
        onRow(currentPrice, formatPrice(249, languageTag)).assertExists()
    }

    @Test
    fun aReservedProductIsLabelledReserved() = runComposeUiTest {
        // Arrange
        val reserved = getString(Res.string.supplier_offer_status_reserved)
        val product = supplierProductDetail(status = ProductStatus.RESERVED)
        val state = SupplierProductDetailUiState.ShowProduct(product, canChange = false, deleting = false)

        // Act
        showContent(state)

        // Assert
        onNodeWithText(reserved).assertExists()
    }

    @Test
    fun saysThatThePricesAreForTheWholeBatch() = runComposeUiTest {
        // Arrange: the card in My offer leaves this out, so the detail screen explains it (decision Eva, 15 Dec).
        val wholeBatch = getString(Res.string.supplier_detail_whole_batch)
        val product = supplierProductDetail(status = ProductStatus.LISTED)
        val state = SupplierProductDetailUiState.ShowProduct(product, canChange = true, deleting = false)

        // Act
        showContent(state)

        // Assert
        onNodeWithText(wholeBatch).assertExists()
    }

    @Test
    fun showsTheQuantityAndTheBestBeforeDate() = runComposeUiTest {
        // Arrange: the formatting itself is tested in BestBeforeFormatTest.
        val languageTag = Locale.getDefault().toLanguageTag()
        val quantity = getString(Res.string.supplier_detail_quantity)
        val bestBefore = getString(Res.string.supplier_detail_best_before)
        val product = supplierProductDetail(status = ProductStatus.LISTED)
        val state = SupplierProductDetailUiState.ShowProduct(product, canChange = true, deleting = false)

        // Act
        showContent(state)

        // Assert
        onRow(quantity, "3").assertExists()
        onRow(bestBefore, formatBestBefore(product.bestBeforeAt, languageTag)).assertExists()
    }

    @Test
    fun showsTheAllergensInTheOrderOfTheEuList() = runComposeUiTest {
        // Arrange: celery comes first in the set, but milk comes first in the list.
        val label = getString(Res.string.supplier_detail_allergens)
        val milkAndCelery = "${getString(Res.string.allergen_milk)}, ${getString(Res.string.allergen_celery)}"
        val product = supplierProductDetail(allergens = setOf(Allergen.CELERY, Allergen.MILK))
        val state = SupplierProductDetailUiState.ShowProduct(product, canChange = true, deleting = false)

        // Act
        showContent(state)

        // Assert
        onRow(label, milkAndCelery).assertExists()
    }

    // With SpaceBetween, a value that needs more than one line touched its label (found on the emulator, 24 Dec).
    @Test
    fun aLongListOfAllergensKeepsItsDistanceFromTheLabel() = runComposeUiTest {
        // Arrange
        val label = getString(Res.string.supplier_detail_allergens)
        val allAllergens = Allergen.entries.map { getString(it.label()) }.joinToString()
        val product = supplierProductDetail(allergens = Allergen.entries.toSet())

        // Act: as wide as a small phone, or all names would fit on one line.
        val state = SupplierProductDetailUiState.ShowProduct(product, canChange = true, deleting = false)
        showNarrow(state, width = 320.dp, fontScale = 1f)

        // Assert: unmerged, because the row joins its two texts into one node.
        val labelEnd = onNodeWithText(label, useUnmergedTree = true).getUnclippedBoundsInRoot().right
        val valueStart = onNodeWithText(allAllergens, useUnmergedTree = true).getUnclippedBoundsInRoot().left
        assertTrue(valueStart > labelEnd, "The value starts at $valueStart, the label ends at $labelEnd")
    }

    @Test
    fun aLargeFontLeavesRoomForTheValue() = runComposeUiTest {
        // Arrange
        val bestBefore = formatBestBefore("2026-12-14T23:00:00Z", Locale.getDefault().toLanguageTag())

        // Act: the font at 200%, the largest on Android. Narrower than a phone, so the short English label is also
        // too long and the test finds the mistake in both languages.
        showNarrow(listedProduct(), width = 240.dp, fontScale = 2f)

        // Assert: the value keeps its share of the row, whatever the length of the label.
        val value = onNodeWithText(bestBefore, useUnmergedTree = true).getUnclippedBoundsInRoot()
        assertTrue(value.width >= 80.dp, "The value is only ${value.width} wide")
    }

    @Test
    fun saysThatNoAllergensWereGiven() = runComposeUiTest {
        // Arrange
        val label = getString(Res.string.supplier_detail_allergens)
        val noneGiven = getString(Res.string.supplier_detail_none_given)
        val product = supplierProductDetail(allergens = emptySet())
        val state = SupplierProductDetailUiState.ShowProduct(product, canChange = true, deleting = false)

        // Act
        showContent(state)

        // Assert
        onRow(label, noneGiven).assertExists()
    }

    @Test
    fun showsTheBarcode() = runComposeUiTest {
        // Arrange
        val label = getString(Res.string.supplier_detail_barcode)
        val product = supplierProductDetail(barcode = "8712345678901")
        val state = SupplierProductDetailUiState.ShowProduct(product, canChange = true, deleting = false)

        // Act
        showContent(state)

        // Assert
        onRow(label, "8712345678901").assertExists()
    }

    @Test
    fun saysThatNoBarcodeWasGiven() = runComposeUiTest {
        // Arrange
        val label = getString(Res.string.supplier_detail_barcode)
        val noneGiven = getString(Res.string.supplier_detail_none_given)
        val product = supplierProductDetail(barcode = null)
        val state = SupplierProductDetailUiState.ShowProduct(product, canChange = true, deleting = false)

        // Act
        showContent(state)

        // Assert
        onRow(label, noneGiven).assertExists()
    }

    @Test
    fun anExpiredProductShowsOnlyItsNameAndThatItExpired() = runComposeUiTest {
        // Arrange: it expired after My offer was loaded; the API then gives no current price.
        val expired = getString(Res.string.supplier_detail_expired)
        val originalPrice = getString(Res.string.supplier_detail_original_price)
        val quantity = getString(Res.string.supplier_detail_quantity)
        val product = supplierProductDetail(status = ProductStatus.EXPIRED, currentPriceCents = null)
        val state = SupplierProductDetailUiState.ShowProduct(product, canChange = false, deleting = false)

        // Act
        showContent(state)

        // Assert
        onNodeWithText("Goudse kaas").assertExists()
        onNodeWithText(expired).assertExists()
        onNodeWithText(originalPrice, useUnmergedTree = true).assertDoesNotExist()
        onNodeWithText(quantity, useUnmergedTree = true).assertDoesNotExist()
    }

    @Test
    fun aCollectedProductShowsOnlyItsNameAndThatItWasCollected() = runComposeUiTest {
        // Arrange: it was collected after My offer was loaded. The API can still give its prices.
        val collected = getString(Res.string.supplier_detail_collected)
        val originalPrice = getString(Res.string.supplier_detail_original_price)
        val quantity = getString(Res.string.supplier_detail_quantity)
        val product = supplierProductDetail(status = ProductStatus.COLLECTED)
        val state = SupplierProductDetailUiState.ShowProduct(product, canChange = false, deleting = false)

        // Act
        showContent(state)

        // Assert
        onNodeWithText("Goudse kaas").assertExists()
        onNodeWithText(collected).assertExists()
        onNodeWithText(originalPrice, useUnmergedTree = true).assertDoesNotExist()
        onNodeWithText(quantity, useUnmergedTree = true).assertDoesNotExist()
    }

    @Test
    fun aListedProductCanBeChangedAndDeleted() = runComposeUiTest {
        // Arrange
        val change = getString(Res.string.supplier_detail_change)
        val delete = getString(Res.string.supplier_detail_delete)
        val explanation = getString(Res.string.supplier_detail_reserved_explanation)

        // Act
        showContent(listedProduct())

        // Assert
        onNodeWithText(change).assertIsEnabled()
        onNodeWithText(delete).assertIsEnabled()
        onNodeWithText(explanation).assertDoesNotExist()
    }

    @Test
    fun aReservedProductHasItsButtonsOffAndSaysWhy() = runComposeUiTest {
        // Arrange
        val change = getString(Res.string.supplier_detail_change)
        val delete = getString(Res.string.supplier_detail_delete)
        val explanation = getString(Res.string.supplier_detail_reserved_explanation)
        val product = supplierProductDetail(status = ProductStatus.RESERVED)

        // Act
        showContent(SupplierProductDetailUiState.ShowProduct(product, canChange = false, deleting = false))

        // Assert
        onNodeWithText(change).assertIsNotEnabled()
        onNodeWithText(delete).assertIsNotEnabled()
        onNodeWithText(explanation).assertExists()
    }

    @Test
    fun theButtonsAreOffWhileADeleteRuns() = runComposeUiTest {
        // Arrange
        val change = getString(Res.string.supplier_detail_change)
        val delete = getString(Res.string.supplier_detail_delete)
        val explanation = getString(Res.string.supplier_detail_reserved_explanation)

        // Act
        showContent(listedProduct(deleting = true))

        // Assert: no explanation, because the product is not reserved.
        onNodeWithText(change).assertIsNotEnabled()
        onNodeWithText(delete).assertIsNotEnabled()
        onNodeWithText(explanation).assertDoesNotExist()
    }

    // One test per status, because setContent can be called only once in a test.
    @Test
    fun anExpiredProductHasNoButtons() = hasNoButtons(ProductStatus.EXPIRED)

    @Test
    fun aCollectedProductHasNoButtons() = hasNoButtons(ProductStatus.COLLECTED)

    @Test
    fun tappingChangeCallsOnChange() = runComposeUiTest {
        // Arrange
        var changes = 0
        showContent(listedProduct(), onChange = { changes++ })

        // Act
        onNodeWithText(getString(Res.string.supplier_detail_change)).performClick()

        // Assert
        assertEquals(1, changes)
    }

    @Test
    fun tappingDeleteAsksForConfirmationFirst() = runComposeUiTest {
        // Arrange
        var deletes = 0
        val title = getString(Res.string.supplier_detail_delete_title)
        val warning = getString(Res.string.supplier_detail_delete_text)
        showContent(listedProduct(), onDelete = { deletes++ })

        // Act
        onNodeWithText(getString(Res.string.supplier_detail_delete)).performClick()

        // Assert
        onNodeWithText(title).assertExists()
        onNodeWithText(warning).assertExists()
        assertEquals(0, deletes)
    }

    // Material puts the buttons of a dialog at the end; here they stand in the middle, as a pair.
    @Test
    fun theDialogShowsItsButtonsInACenteredRow() = runComposeUiTest {
        // Arrange
        val delete = getString(Res.string.supplier_detail_delete)
        showContent(listedProduct())

        // Act
        onNodeWithText(delete).performClick()

        // Assert
        val dialog = onNode(isDialog()).getUnclippedBoundsInRoot()
        val cancelButton = onNodeWithText(getString(Res.string.common_cancel)).getUnclippedBoundsInRoot()
        val deleteButton = onNode(hasText(delete) and hasAnyAncestor(isDialog())).getUnclippedBoundsInRoot()
        assertEquals(cancelButton.top, deleteButton.top)
        assertTrue(cancelButton.right < deleteButton.left)
        val spaceLeft = cancelButton.left - dialog.left
        val spaceRight = dialog.right - deleteButton.right
        // An odd number of pixels cannot be split in two equal halves, so 1 dp of difference is still centered.
        assertTrue((spaceLeft - spaceRight).value.absoluteValue <= 1f, "left $spaceLeft, right $spaceRight")
    }

    @Test
    fun confirmingTheDialogDeletesOnceAndClosesIt() = runComposeUiTest {
        // Arrange
        var deletes = 0
        val title = getString(Res.string.supplier_detail_delete_title)
        val delete = getString(Res.string.supplier_detail_delete)
        showContent(listedProduct(), onDelete = { deletes++ })
        onNodeWithText(delete).performClick()

        // Act: the button behind the dialog has the same text, so look inside the dialog only.
        onNode(hasText(delete) and hasAnyAncestor(isDialog())).performClick()

        // Assert
        assertEquals(1, deletes)
        onNodeWithText(title).assertDoesNotExist()
    }

    @Test
    fun cancellingTheDialogDeletesNothingAndClosesIt() = runComposeUiTest {
        // Arrange
        var deletes = 0
        val title = getString(Res.string.supplier_detail_delete_title)
        showContent(listedProduct(), onDelete = { deletes++ })
        onNodeWithText(getString(Res.string.supplier_detail_delete)).performClick()

        // Act
        onNodeWithText(getString(Res.string.common_cancel)).performClick()

        // Assert
        assertEquals(0, deletes)
        onNodeWithText(title).assertDoesNotExist()
    }

    // Back counts as cancel. DirectNavigationEventInput stands in for the back button of the phone.
    @Test
    fun goingBackFromTheDialogDeletesNothing() = runComposeUiTest {
        // Arrange
        var deletes = 0
        val title = getString(Res.string.supplier_detail_delete_title)
        val backButton = DirectNavigationEventInput()
        setContent {
            val owner = LocalNavigationEventDispatcherOwner.current
            LaunchedEffect(owner) { owner?.navigationEventDispatcher?.addInput(backButton) }
            SupplierProductDetailContent(
                uiState = listedProduct(),
                onRetry = {},
                onChange = {},
                onDelete = { deletes++ },
                onBack = {},
            )
        }
        onNodeWithText(getString(Res.string.supplier_detail_delete)).performClick()
        onNodeWithText(title).assertExists()

        // Act
        runOnIdle { backButton.backCompleted() }
        waitForIdle()

        // Assert
        assertEquals(0, deletes)
        onNodeWithText(title).assertDoesNotExist()
    }

    // The open dialog is remembered when Android stops the app; by the time it is back, the product can be reserved.
    @Test
    fun theDialogClosesWhenTheProductMayNoLongerBeDeleted() = runComposeUiTest {
        // Arrange
        val title = getString(Res.string.supplier_detail_delete_title)
        var uiState by mutableStateOf(listedProduct())
        setContent {
            SupplierProductDetailContent(uiState = uiState, onRetry = {}, onChange = {}, onDelete = {}, onBack = {})
        }
        onNodeWithText(getString(Res.string.supplier_detail_delete)).performClick()
        onNodeWithText(title).assertExists()

        // Act
        val reserved = supplierProductDetail(status = ProductStatus.RESERVED)
        uiState = SupplierProductDetailUiState.ShowProduct(reserved, canChange = false, deleting = false)

        // Assert
        onNodeWithText(title).assertDoesNotExist()
    }

    private fun hasNoButtons(status: ProductStatus) = runComposeUiTest {
        // Arrange
        val change = getString(Res.string.supplier_detail_change)
        val delete = getString(Res.string.supplier_detail_delete)
        val product = supplierProductDetail(status = status)

        // Act
        showContent(SupplierProductDetailUiState.ShowProduct(product, canChange = false, deleting = false))

        // Assert
        onNodeWithText(change).assertDoesNotExist()
        onNodeWithText(delete).assertDoesNotExist()
    }

    private fun listedProduct(deleting: Boolean = false) = SupplierProductDetailUiState.ShowProduct(
        product = supplierProductDetail(status = ProductStatus.LISTED),
        canChange = true,
        deleting = deleting,
    )

    // The row with both texts. Looking for them one by one would also pass with a value next to the wrong label. The
    // row being one node also means that a screen reader reads the two as one thing (NFR-A7).
    private fun ComposeUiTest.onRow(label: String, value: String) = onNode(hasText(label) and hasText(value))

    // Draws the content at a given width and font size, for the tests about space.
    private fun ComposeUiTest.showNarrow(uiState: SupplierProductDetailUiState, width: Dp, fontScale: Float) =
        setContent {
            CompositionLocalProvider(LocalDensity provides Density(density = 1f, fontScale = fontScale)) {
                Box(modifier = Modifier.width(width)) {
                    SupplierProductDetailContent(
                        uiState = uiState,
                        onRetry = {},
                        onChange = {},
                        onDelete = {},
                        onBack = {},
                    )
                }
            }
        }

    // Draws the content; a test passes in only the callbacks it checks.
    private fun ComposeUiTest.showContent(
        uiState: SupplierProductDetailUiState,
        onRetry: () -> Unit = {},
        onChange: () -> Unit = {},
        onDelete: () -> Unit = {},
        onBack: () -> Unit = {},
    ) = setContent {
        SupplierProductDetailContent(
            uiState = uiState,
            onRetry = onRetry,
            onChange = onChange,
            onDelete = onDelete,
            onBack = onBack,
        )
    }
}
