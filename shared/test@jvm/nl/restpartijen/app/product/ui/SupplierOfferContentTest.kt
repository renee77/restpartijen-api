package nl.restpartijen.app.product.ui

import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.test.hasProgressBarRangeInfo
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import nl.restpartijen.app.core.error.ErrorMessage
import nl.restpartijen.app.core.ui.formatPickupWindow
import nl.restpartijen.app.core.ui.formatPrice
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
 *
 * A UI test belongs in test@jvm, not in test/: code in test/ also runs as an Android unit test, where
 * runComposeUiTest fails with "Method getMainLooper in android.os.Looper not mocked". On the JVM, Compose draws with
 * Skiko and needs no Android.
 */
class SupplierOfferContentTest {
    @Test
    fun loadingShowsAProgressIndicator() = runComposeUiTest {
        // Act
        setContent { SupplierOfferContent(uiState = SupplierOfferUiState.Loading, onRetry = {}, onProductClick = {}) }

        // Assert: CircularProgressIndicator without a progress value reports itself as indeterminate.
        onNode(hasProgressBarRangeInfo(ProgressBarRangeInfo.Indeterminate)).assertExists()
    }

    @Test
    fun anEmptyOfferShowsItsOwnText() = runComposeUiTest {
        // Arrange
        val emptyText = getString(Res.string.supplier_offer_empty)

        // Act
        setContent {
            SupplierOfferContent(
                uiState = SupplierOfferUiState.ShowOffer(emptyList()),
                onRetry = {},
                onProductClick = {},
            )
        }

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

        val offer = SupplierOfferUiState.ShowOffer(listOf(supplierProduct()))

        // Act
        setContent { SupplierOfferContent(uiState = offer, onRetry = {}, onProductClick = {}) }

        // Assert
        onNodeWithText("Goudse kaas").assertExists()
        onNodeWithText(quantityAndPrice).assertExists()
        onNodeWithText(pickupWindow).assertExists()
    }

    @Test
    fun aListedProductIsLabelledAvailable() = runComposeUiTest {
        // Arrange
        val available = getString(Res.string.supplier_offer_status_listed)
        val offer = SupplierOfferUiState.ShowOffer(listOf(supplierProduct(status = ProductStatus.LISTED)))

        // Act
        setContent { SupplierOfferContent(uiState = offer, onRetry = {}, onProductClick = {}) }

        // Assert
        onNodeWithText(available).assertExists()
    }

    @Test
    fun aReservedProductIsLabelledReserved() = runComposeUiTest {
        // Arrange
        val reserved = getString(Res.string.supplier_offer_status_reserved)
        val offer = SupplierOfferUiState.ShowOffer(listOf(supplierProduct(status = ProductStatus.RESERVED)))

        // Act
        setContent { SupplierOfferContent(uiState = offer, onRetry = {}, onProductClick = {}) }

        // Assert
        onNodeWithText(reserved).assertExists()
    }

    @Test
    fun everyProductOfTheOfferGetsACard() = runComposeUiTest {
        // Arrange
        val offer = SupplierOfferUiState.ShowOffer(
            listOf(supplierProduct(id = 1, name = "Goudse kaas"), supplierProduct(id = 2, name = "Brood")),
        )

        // Act
        setContent { SupplierOfferContent(uiState = offer, onRetry = {}, onProductClick = {}) }

        // Assert
        onNodeWithText("Goudse kaas").assertExists()
        onNodeWithText("Brood").assertExists()
    }

    @Test
    fun tappingACardOpensThatProduct() = runComposeUiTest {
        // Arrange: two products, so the test also sees that the id belongs to the tapped card.
        var opened: Long? = null
        val offer = SupplierOfferUiState.ShowOffer(
            listOf(supplierProduct(id = 1, name = "Goudse kaas"), supplierProduct(id = 2, name = "Brood")),
        )
        setContent { SupplierOfferContent(uiState = offer, onRetry = {}, onProductClick = { opened = it }) }

        // Act
        onNodeWithText("Brood").performClick()

        // Assert
        assertEquals(2L, opened)
    }

    @Test
    fun anErrorThatAllowsRetryShowsTheMessageAndRetry() = runComposeUiTest {
        // Arrange
        val message = getString(Res.string.error_login_required)
        val retry = getString(Res.string.common_retry)
        val error = SupplierOfferUiState.Error(ErrorMessage(Res.string.error_login_required), canRetry = true)

        // Act
        setContent { SupplierOfferContent(uiState = error, onRetry = {}, onProductClick = {}) }

        // Assert
        onNodeWithText(message).assertExists()
        onNodeWithText(retry).assertExists()
    }

    @Test
    fun tappingRetryCallsOnRetry() = runComposeUiTest {
        // Arrange
        var retries = 0
        val error = SupplierOfferUiState.Error(ErrorMessage(Res.string.error_login_required), canRetry = true)
        setContent { SupplierOfferContent(uiState = error, onRetry = { retries++ }, onProductClick = {}) }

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
        val error = SupplierOfferUiState.Error(ErrorMessage(Res.string.error_forbidden), canRetry = false)

        // Act
        setContent { SupplierOfferContent(uiState = error, onRetry = {}, onProductClick = {}) }

        // Assert
        onNodeWithText(message).assertExists()
        onNodeWithText(retry).assertDoesNotExist()
    }
}
