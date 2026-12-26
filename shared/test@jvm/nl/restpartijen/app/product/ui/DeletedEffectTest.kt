package nl.restpartijen.app.product.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.v2.runComposeUiTest
import nl.restpartijen.core.ProductStatus
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * UI tests of [DeletedEffect] (US-03, #161). The effect draws nothing, so each test counts how often it goes back. In
 * test@jvm, like the other UI tests, because runComposeUiTest does not run as an Android unit test.
 */
class DeletedEffectTest {
    private val listed = SupplierProductDetailUiState.ShowProduct(
        product = supplierProductDetail(status = ProductStatus.LISTED),
        canChange = true,
        deleting = true,
    )

    @Test
    fun goesBackOnceWhenTheProductIsDeleted() = runComposeUiTest {
        // Arrange
        var backs = 0
        var uiState by mutableStateOf<SupplierProductDetailUiState>(listed)
        setContent { DeletedEffect(uiState = uiState, onBack = { backs++ }) }
        waitForIdle()
        assertEquals(0, backs)

        // Act
        uiState = SupplierProductDetailUiState.Deleted
        waitForIdle()

        // Assert
        assertEquals(1, backs)
    }

    // The delete can finish under the login screen: the screen then comes back while the product is already deleted.
    @Test
    fun goesBackWhenTheProductWasAlreadyDeletedWhenShown() = runComposeUiTest {
        // Arrange
        var backs = 0

        // Act
        setContent { DeletedEffect(uiState = SupplierProductDetailUiState.Deleted, onBack = { backs++ }) }
        waitForIdle()

        // Assert
        assertEquals(1, backs)
    }
}
