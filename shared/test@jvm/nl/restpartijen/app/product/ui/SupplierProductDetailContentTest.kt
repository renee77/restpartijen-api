package nl.restpartijen.app.product.ui

import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.test.hasProgressBarRangeInfo
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import nl.restpartijen.app.core.error.ErrorMessage
import org.jetbrains.compose.resources.getString
import shared.generated.resources.Res
import shared.generated.resources.common_back
import shared.generated.resources.common_retry
import shared.generated.resources.error_network
import shared.generated.resources.error_not_found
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
        setContent {
            SupplierProductDetailContent(
                uiState = SupplierProductDetailUiState.Loading,
                onRetry = {},
                onDelete = {},
                onBack = {},
            )
        }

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
        setContent { SupplierProductDetailContent(uiState = error, onRetry = {}, onDelete = {}, onBack = {}) }

        // Assert
        onNodeWithText(message).assertExists()
        onNodeWithText(retry).assertExists()
    }

    @Test
    fun tappingRetryCallsOnRetry() = runComposeUiTest {
        // Arrange
        var retries = 0
        val error = SupplierProductDetailUiState.Error(ErrorMessage(Res.string.error_network), canRetry = true)
        setContent {
            SupplierProductDetailContent(uiState = error, onRetry = { retries++ }, onDelete = {}, onBack = {})
        }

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
        setContent { SupplierProductDetailContent(uiState = error, onRetry = {}, onDelete = {}, onBack = {}) }

        // Assert
        onNodeWithText(message).assertExists()
        onNodeWithText(retry).assertDoesNotExist()
    }

    @Test
    fun tappingBackGoesBack() = runComposeUiTest {
        // Arrange: a product that is gone (404), where going back is the only way out.
        var backs = 0
        val error = SupplierProductDetailUiState.Error(ErrorMessage(Res.string.error_not_found), canRetry = false)
        setContent { SupplierProductDetailContent(uiState = error, onRetry = {}, onDelete = {}, onBack = { backs++ }) }

        // Act: substring, because the button also has an arrow in front of the word.
        onNodeWithText(getString(Res.string.common_back), substring = true).performClick()

        // Assert
        assertEquals(1, backs)
    }
}
