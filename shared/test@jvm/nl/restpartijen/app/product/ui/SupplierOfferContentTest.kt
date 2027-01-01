package nl.restpartijen.app.product.ui

import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.getUnclippedBoundsInRoot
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
import shared.generated.resources.add_product_title
import shared.generated.resources.common_retry
import shared.generated.resources.error_forbidden
import shared.generated.resources.error_login_required
import shared.generated.resources.opening_hours_title
import shared.generated.resources.supplier_offer_empty
import shared.generated.resources.supplier_offer_pickup_window
import shared.generated.resources.supplier_offer_quantity_price
import shared.generated.resources.supplier_offer_status_listed
import shared.generated.resources.supplier_offer_status_reserved
import java.util.Locale
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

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
        showContent(SupplierOfferUiState.Loading)

        // Assert: CircularProgressIndicator without a progress value reports itself as indeterminate.
        onNode(hasProgressBarRangeInfo(ProgressBarRangeInfo.Indeterminate)).assertExists()
    }

    @Test
    fun anEmptyOfferShowsItsOwnText() = runComposeUiTest {
        // Arrange
        val emptyText = getString(Res.string.supplier_offer_empty)

        // Act
        showContent(SupplierOfferUiState.ShowOffer(emptyList()))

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
        showContent(offer)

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
        showContent(offer)

        // Assert
        onNodeWithText(available).assertExists()
    }

    @Test
    fun aReservedProductIsLabelledReserved() = runComposeUiTest {
        // Arrange
        val reserved = getString(Res.string.supplier_offer_status_reserved)
        val offer = SupplierOfferUiState.ShowOffer(listOf(supplierProduct(status = ProductStatus.RESERVED)))

        // Act
        showContent(offer)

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
        showContent(offer)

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
        showContent(offer, onProductClick = { opened = it })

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
        showContent(error)

        // Assert
        onNodeWithText(message).assertExists()
        onNodeWithText(retry).assertExists()
    }

    @Test
    fun tappingRetryCallsOnRetry() = runComposeUiTest {
        // Arrange
        var retries = 0
        val error = SupplierOfferUiState.Error(ErrorMessage(Res.string.error_login_required), canRetry = true)
        showContent(error, onRetry = { retries++ })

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
        showContent(error)

        // Assert
        onNodeWithText(message).assertExists()
        onNodeWithText(retry).assertDoesNotExist()
    }

    @Test
    fun tappingOpeningHoursAboveTheOfferOpensThem() = runComposeUiTest {
        // Arrange
        var opened = 0
        val offer = SupplierOfferUiState.ShowOffer(listOf(supplierProduct()))
        showContent(offer, onOpeningHoursClick = { opened++ })
        val button = onNodeWithText(getString(Res.string.opening_hours_title))

        // Act
        button.performClick()

        // Assert: above the first card, so the supplier does not have to scroll past the whole offer.
        assertEquals(1, opened)
        val buttonBottom = button.getUnclippedBoundsInRoot().bottom
        val cardTop = onNodeWithText(supplierProduct().name).getUnclippedBoundsInRoot().top
        assertTrue(buttonBottom <= cardTop, "the button ends at $buttonBottom, the first card starts at $cardTop")
    }

    // A new supplier has no batches yet, and fills in the opening hours before placing the first one.
    @Test
    fun anEmptyOfferAlsoOpensTheOpeningHours() = runComposeUiTest {
        // Arrange
        var opened = 0
        showContent(SupplierOfferUiState.ShowOffer(emptyList()), onOpeningHoursClick = { opened++ })

        // Act
        onNodeWithText(getString(Res.string.opening_hours_title)).performClick()

        // Assert
        assertEquals(1, opened)
    }

    @Test
    fun tappingAddProductAboveTheOfferOpensTheForm() = runComposeUiTest {
        // Arrange
        var opened = 0
        val offer = SupplierOfferUiState.ShowOffer(listOf(supplierProduct()))
        showContent(offer, onAddProductClick = { opened++ })
        val button = onNodeWithText(getString(Res.string.add_product_title))

        // Act
        button.performClick()

        // Assert: above the first card, so the supplier does not have to scroll past the whole offer.
        assertEquals(1, opened)
        val buttonBottom = button.getUnclippedBoundsInRoot().bottom
        val cardTop = onNodeWithText(supplierProduct().name).getUnclippedBoundsInRoot().top
        assertTrue(buttonBottom <= cardTop, "the button ends at $buttonBottom, the first card starts at $cardTop")
    }

    // A new supplier has no batches yet, so this is where the first one starts.
    @Test
    fun anEmptyOfferAlsoOpensTheForm() = runComposeUiTest {
        // Arrange
        var opened = 0
        showContent(SupplierOfferUiState.ShowOffer(emptyList()), onAddProductClick = { opened++ })

        // Act
        onNodeWithText(getString(Res.string.add_product_title)).performClick()

        // Assert
        assertEquals(1, opened)
    }

    private fun ComposeUiTest.showContent(
        uiState: SupplierOfferUiState,
        onRetry: () -> Unit = {},
        onProductClick: (Long) -> Unit = {},
        onOpeningHoursClick: () -> Unit = {},
        onAddProductClick: () -> Unit = {},
    ) = setContent {
        SupplierOfferContent(
            uiState = uiState,
            onRetry = onRetry,
            onProductClick = onProductClick,
            onOpeningHoursClick = onOpeningHoursClick,
            onAddProductClick = onAddProductClick,
        )
    }
}
