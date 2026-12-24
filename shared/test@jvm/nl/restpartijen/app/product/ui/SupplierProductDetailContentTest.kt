package nl.restpartijen.app.product.ui

import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasProgressBarRangeInfo
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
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
import kotlin.test.Test
import kotlin.test.assertEquals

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
        onNodeWithText(originalPrice).assertExists()
        onNodeWithText(formatPrice(498, languageTag)).assertExists()
        onNodeWithText(currentPrice).assertExists()
        onNodeWithText(formatPrice(249, languageTag)).assertExists()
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
        onNodeWithText(quantity).assertExists()
        onNodeWithText("3").assertExists()
        onNodeWithText(bestBefore).assertExists()
        onNodeWithText(formatBestBefore(product.bestBeforeAt, languageTag)).assertExists()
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
        onNodeWithText(label).assertExists()
        onNodeWithText(milkAndCelery).assertExists()
    }

    @Test
    fun saysThatNoAllergensWereGiven() = runComposeUiTest {
        // Arrange
        val noneGiven = getString(Res.string.supplier_detail_none_given)
        val product = supplierProductDetail(allergens = emptySet())
        val state = SupplierProductDetailUiState.ShowProduct(product, canChange = true, deleting = false)

        // Act
        showContent(state)

        // Assert
        onNodeWithText(noneGiven).assertExists()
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
        onNodeWithText(label).assertExists()
        onNodeWithText("8712345678901").assertExists()
    }

    @Test
    fun saysThatNoBarcodeWasGiven() = runComposeUiTest {
        // Arrange
        val noneGiven = getString(Res.string.supplier_detail_none_given)
        val product = supplierProductDetail(barcode = null)
        val state = SupplierProductDetailUiState.ShowProduct(product, canChange = true, deleting = false)

        // Act
        showContent(state)

        // Assert
        onNodeWithText(noneGiven).assertExists()
    }

    @Test
    fun anExpiredProductShowsOnlyItsNameAndThatItExpired() = runComposeUiTest {
        // Arrange: it expired after My offer was loaded; the API then gives no current price.
        val expired = getString(Res.string.supplier_detail_expired)
        val originalPrice = getString(Res.string.supplier_detail_original_price)
        val product = supplierProductDetail(status = ProductStatus.EXPIRED, currentPriceCents = null)
        val state = SupplierProductDetailUiState.ShowProduct(product, canChange = false, deleting = false)

        // Act
        showContent(state)

        // Assert
        onNodeWithText("Goudse kaas").assertExists()
        onNodeWithText(expired).assertExists()
        onNodeWithText(originalPrice).assertDoesNotExist()
    }

    @Test
    fun aCollectedProductShowsOnlyItsNameAndThatItWasCollected() = runComposeUiTest {
        // Arrange: it was collected after My offer was loaded. The API can still give its prices.
        val collected = getString(Res.string.supplier_detail_collected)
        val originalPrice = getString(Res.string.supplier_detail_original_price)
        val product = supplierProductDetail(status = ProductStatus.COLLECTED)
        val state = SupplierProductDetailUiState.ShowProduct(product, canChange = false, deleting = false)

        // Act
        showContent(state)

        // Assert
        onNodeWithText("Goudse kaas").assertExists()
        onNodeWithText(collected).assertExists()
        onNodeWithText(originalPrice).assertDoesNotExist()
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
