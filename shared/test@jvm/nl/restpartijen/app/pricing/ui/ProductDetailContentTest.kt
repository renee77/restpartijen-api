package nl.restpartijen.app.pricing.ui

import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.v2.runComposeUiTest
import nl.restpartijen.app.core.ui.formatPrice
import java.util.Locale
import kotlin.test.AfterTest
import kotlin.test.Test

/**
 * UI tests of [ProductDetailContent] (US-07), drawn headless on the JVM (#186). The content is stateless, so each
 * test passes in one [ProductDetailUiState]. On the JVM, LocalLocale follows the default Locale, so a test sets that
 * one. Lives in test@jvm, like the other UI tests, because runComposeUiTest does not run as an Android unit test.
 */
class ProductDetailContentTest {
    private val originalLocale = Locale.getDefault()
    private val available = ProductDetailUiState.Available("Brood", 250, 30, 175)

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

        // Assert: the formatting itself is tested in PriceFormatTest; this checks which language the screen passes.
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
}
