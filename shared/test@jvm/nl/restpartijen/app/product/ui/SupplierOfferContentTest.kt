package nl.restpartijen.app.product.ui

import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasProgressBarRangeInfo
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import nl.restpartijen.app.core.error.ErrorMessage
import nl.restpartijen.app.core.ui.formatPickupWindow
import nl.restpartijen.app.core.ui.formatPrice
import nl.restpartijen.app.product.data.SupplierProduct
import nl.restpartijen.core.Allergen
import nl.restpartijen.core.ProductStatus
import org.jetbrains.compose.resources.getString
import shared.generated.resources.Res
import shared.generated.resources.common_retry
import shared.generated.resources.error_forbidden
import shared.generated.resources.error_login_required
import shared.generated.resources.supplier_offer_empty
import shared.generated.resources.supplier_offer_pickup_window
import shared.generated.resources.supplier_offer_quantity_price
import shared.generated.resources.supplier_offer_status_listed
import shared.generated.resources.supplier_offer_status_reserved
import java.util.Locale
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * UI tests of [SupplierOfferContent] (US-03, FTD §5.2), drawn headless on the JVM (#186). The content is stateless,
 * so each test passes in one [SupplierOfferUiState] and checks what the screen shows.
 *
 * The expected texts come from getString, so the tests pass in every language the JVM runs in.
 */
@OptIn(ExperimentalTestApi::class) // runComposeUiTest is still experimental in Compose 1.13.
class SupplierOfferContentTest {
    @Test
    fun loadingShowsAProgressIndicator() = runComposeUiTest {
        // Act
        setContent { SupplierOfferContent(uiState = SupplierOfferUiState.Loading, onRetry = {}) }

        // Assert: CircularProgressIndicator without a progress value reports itself as indeterminate.
        onNode(hasProgressBarRangeInfo(ProgressBarRangeInfo.Indeterminate)).assertExists()
    }

    @Test
    fun anEmptyOfferShowsItsOwnText() = runComposeUiTest {
        // Arrange
        val emptyText = getString(Res.string.supplier_offer_empty)

        // Act
        setContent { SupplierOfferContent(uiState = SupplierOfferUiState.ShowOffer(emptyList()), onRetry = {}) }

        // Assert
        onNodeWithText(emptyText).assertExists()
    }

    @Test
    fun aCardShowsNameQuantityPriceAndPickupWindow() = runComposeUiTest {
        // Arrange: the formatting itself is tested in PriceFormatTest and PickupWindowFormatTest; this test checks
        // that the card passes it the right values. On the JVM, LocalLocale follows the default Locale.
        val languageTag = Locale.getDefault().toLanguageTag()
        val quantityAndPrice = getString(Res.string.supplier_offer_quantity_price, 3, formatPrice(249, languageTag))
        val pickupWindow = getString(
            Res.string.supplier_offer_pickup_window,
            formatPickupWindow("2026-12-13T16:00:00Z", "2026-12-13T17:00:00Z", languageTag),
        )

        // Act
        setContent { SupplierOfferContent(uiState = SupplierOfferUiState.ShowOffer(listOf(product())), onRetry = {}) }

        // Assert
        onNodeWithText("Goudse kaas").assertExists()
        onNodeWithText(quantityAndPrice).assertExists()
        onNodeWithText(pickupWindow).assertExists()
    }

    @Test
    fun aListedProductIsLabelledAvailable() = runComposeUiTest {
        // Arrange
        val available = getString(Res.string.supplier_offer_status_listed)

        // Act
        val offer = SupplierOfferUiState.ShowOffer(listOf(product(status = ProductStatus.LISTED)))
        setContent { SupplierOfferContent(uiState = offer, onRetry = {}) }

        // Assert
        onNodeWithText(available).assertExists()
    }

    @Test
    fun aReservedProductIsLabelledReserved() = runComposeUiTest {
        // Arrange
        val reserved = getString(Res.string.supplier_offer_status_reserved)

        // Act
        val offer = SupplierOfferUiState.ShowOffer(listOf(product(status = ProductStatus.RESERVED)))
        setContent { SupplierOfferContent(uiState = offer, onRetry = {}) }

        // Assert
        onNodeWithText(reserved).assertExists()
    }

    @Test
    fun everyProductOfTheOfferGetsACard() = runComposeUiTest {
        // Act
        val products = listOf(product(id = 1, name = "Goudse kaas"), product(id = 2, name = "Brood"))
        setContent { SupplierOfferContent(uiState = SupplierOfferUiState.ShowOffer(products), onRetry = {}) }

        // Assert
        onNodeWithText("Goudse kaas").assertExists()
        onNodeWithText("Brood").assertExists()
    }

    @Test
    fun anErrorThatAllowsRetryShowsTheMessageAndRetry() = runComposeUiTest {
        // Arrange
        val message = getString(Res.string.error_login_required)
        val retry = getString(Res.string.common_retry)

        // Act
        val error = SupplierOfferUiState.Error(ErrorMessage(Res.string.error_login_required), canRetry = true)
        setContent { SupplierOfferContent(uiState = error, onRetry = {}) }

        // Assert
        onNodeWithText(message).assertExists()
        onNodeWithText(retry).assertExists()
    }

    @Test
    fun tappingRetryCallsOnRetry() = runComposeUiTest {
        // Arrange
        var retries = 0
        val error = SupplierOfferUiState.Error(ErrorMessage(Res.string.error_login_required), canRetry = true)
        setContent { SupplierOfferContent(uiState = error, onRetry = { retries++ }) }

        // Act
        onNodeWithText(getString(Res.string.common_retry)).performClick()

        // Assert
        assertEquals(1, retries)
    }

    @Test
    fun anErrorWithoutRetryShowsOnlyTheMessage() = runComposeUiTest {
        // Arrange: a session without supplier, where logging in again does not help (decision Eva, 13 Dec).
        val message = getString(Res.string.error_forbidden)
        val retry = getString(Res.string.common_retry)

        // Act
        val error = SupplierOfferUiState.Error(ErrorMessage(Res.string.error_forbidden), canRetry = false)
        setContent { SupplierOfferContent(uiState = error, onRetry = {}) }

        // Assert
        onNodeWithText(message).assertExists()
        onNodeWithText(retry).assertDoesNotExist()
    }
}

// One product as the API gives it for My offer; the tests change only what they are about.
private fun product(id: Long = 1, name: String = "Goudse kaas", status: ProductStatus = ProductStatus.LISTED) =
    SupplierProduct(
        id = id,
        name = name,
        currentPriceCents = 249,
        allergens = setOf(Allergen.MILK),
        pickupFrom = "2026-12-13T16:00:00Z",
        pickupUntil = "2026-12-13T17:00:00Z",
        status = status,
        quantity = 3,
        bestBeforeAt = "2026-12-14T22:59:59Z",
    )
