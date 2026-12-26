package nl.restpartijen.app.pricing.ui

import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasProgressBarRangeInfo
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.v2.runComposeUiTest
import nl.restpartijen.app.core.error.ErrorMessage
import nl.restpartijen.app.core.model.Reservation
import nl.restpartijen.app.core.ui.formatDeadline
import nl.restpartijen.app.core.ui.formatPickupWindow
import nl.restpartijen.app.core.ui.formatPrice
import org.jetbrains.compose.resources.getString
import shared.generated.resources.Res
import shared.generated.resources.error_conflict
import shared.generated.resources.product_detail_pickup_before
import shared.generated.resources.product_detail_pickup_window
import shared.generated.resources.product_detail_reserve
import shared.generated.resources.product_detail_reserved_price
import java.util.Locale
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * UI tests of [ProductDetailContent] (US-07, US-05), drawn headless on the JVM (#186). The content is stateless, so
 * each test passes in one state. On the JVM, LocalLocale follows the default Locale, so a test sets that one.
 */
class ProductDetailContentTest {
    private val originalLocale = Locale.getDefault()
    private val from = "2026-12-10T16:00:00Z"
    private val until = "2026-12-10T18:00:00Z"
    private val available = ProductDetailUiState.Available("Brood", 250, 30, 175, from, until)
    private val reservation = Reservation(id = 1, productId = 42, reservedPriceInCents = 175, expiresAt = until)

    @AfterTest
    fun restoreLocale() {
        Locale.setDefault(originalLocale)
    }

    @Test
    fun showsThePricesInDutchWhenTheLanguageIsDutch() = runComposeUiTest {
        // Arrange
        Locale.setDefault(Locale.forLanguageTag("nl"))

        // Act
        setContent { ProductDetailContent(uiState = available, onRetry = {}, onBack = {}) }

        // Assert
        onNodeWithText(formatPrice(250, "nl")).assertExists()
        onNodeWithText(formatPrice(175, "nl")).assertExists()
    }

    @Test
    fun showsThePricesInEnglishWhenTheLanguageIsEnglish() = runComposeUiTest {
        // Arrange
        Locale.setDefault(Locale.forLanguageTag("en"))

        // Act
        setContent { ProductDetailContent(uiState = available, onRetry = {}, onBack = {}) }

        // Assert
        onNodeWithText(formatPrice(250, "en")).assertExists()
        onNodeWithText(formatPrice(175, "en")).assertExists()
    }

    @Test
    fun reservesWhenTheButtonIsClicked() = runComposeUiTest {
        // Arrange
        Locale.setDefault(Locale.forLanguageTag("en"))
        val reserve = getString(Res.string.product_detail_reserve)
        var clicks = 0
        setContent {
            ProductDetailContent(uiState = available, onRetry = {}, onBack = {}, onReserve = { clicks++ })
        }

        // Act
        onNodeWithText(reserve).performScrollTo().performClick()

        // Assert
        assertEquals(1, clicks)
    }

    @Test
    fun disablesTheButtonWhileReserving() = runComposeUiTest {
        // Arrange
        Locale.setDefault(Locale.forLanguageTag("en"))
        val reserve = getString(Res.string.product_detail_reserve)

        // Act
        setContent {
            ProductDetailContent(uiState = available.copy(isReserving = true), onRetry = {}, onBack = {})
        }

        // Assert
        onNodeWithText(reserve).assertIsNotEnabled()
        onNode(hasProgressBarRangeInfo(ProgressBarRangeInfo.Indeterminate)).assertExists()
    }

    @Test
    fun showsPriceAndPickupWindowAfterReserving() = runComposeUiTest {
        // Arrange
        Locale.setDefault(Locale.forLanguageTag("en"))
        val price = getString(Res.string.product_detail_reserved_price, formatPrice(175, "en"))
        val window = getString(Res.string.product_detail_pickup_window, formatPickupWindow(from, until, "en"))
        val deadline = getString(Res.string.product_detail_pickup_before, formatDeadline(until, "en"))
        val reserve = getString(Res.string.product_detail_reserve)

        // Act
        setContent {
            ProductDetailContent(uiState = available.copy(reservation = reservation), onRetry = {}, onBack = {})
        }

        // Assert
        onNodeWithText(price).assertExists()
        onNodeWithText(window).assertExists()
        onNodeWithText(deadline).assertExists()
        onNodeWithText(reserve).assertDoesNotExist()
    }

    @Test
    fun showsTheConflictMessageWithTheProduct() = runComposeUiTest {
        // Arrange
        Locale.setDefault(Locale.forLanguageTag("en"))
        val message = getString(Res.string.error_conflict)
        val state = available.copy(reserveError = ErrorMessage(Res.string.error_conflict))

        // Act
        setContent { ProductDetailContent(uiState = state, onRetry = {}, onBack = {}) }

        // Assert
        onNodeWithText(message).assertExists()
        onNodeWithText(formatPrice(175, "en")).assertExists()
    }

    @Test
    fun hasNoReserveButtonWhenTheProductCannotBeReserved() = runComposeUiTest {
        // Arrange
        Locale.setDefault(Locale.forLanguageTag("en"))
        val reserve = getString(Res.string.product_detail_reserve)

        // Act
        setContent {
            ProductDetailContent(uiState = available.copy(canReserve = false), onRetry = {}, onBack = {})
        }

        // Assert
        onNodeWithText(reserve).assertDoesNotExist()
    }

    @Test
    fun hasNoReserveButtonWhenExpired() = runComposeUiTest {
        // Arrange
        Locale.setDefault(Locale.forLanguageTag("en"))
        val reserve = getString(Res.string.product_detail_reserve)

        // Act
        setContent {
            ProductDetailContent(uiState = ProductDetailUiState.Expired("Brood"), onRetry = {}, onBack = {})
        }

        // Assert
        onNodeWithText(reserve).assertDoesNotExist()
    }

    @Test
    fun showsTheConflictMessageWhenTheProductTurnsOutToBeExpired() = runComposeUiTest {
        // Arrange
        Locale.setDefault(Locale.forLanguageTag("en"))
        val message = getString(Res.string.error_conflict)
        val state = ProductDetailUiState.Expired("Brood", ErrorMessage(Res.string.error_conflict))

        // Act
        setContent { ProductDetailContent(uiState = state, onRetry = {}, onBack = {}) }

        // Assert
        onNodeWithText(message).assertExists()
    }
}
