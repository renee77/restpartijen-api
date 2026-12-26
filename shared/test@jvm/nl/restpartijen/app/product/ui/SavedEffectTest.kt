package nl.restpartijen.app.product.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.v2.runComposeUiTest
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * UI tests of [SavedEffect] (US-10, #162). The effect draws nothing, so each test counts how often it leaves the
 * screen. In test@jvm, like the other UI tests, because runComposeUiTest does not run as an Android unit test.
 */
class SavedEffectTest {
    @Test
    fun leavesTheScreenOnceWhenTheWeekIsSaved() = runComposeUiTest {
        // Arrange
        var leaves = 0
        var saved by mutableStateOf(false)
        setContent { SavedEffect(saved = saved, onSaved = { leaves++ }) }
        waitForIdle()
        assertEquals(0, leaves)

        // Act
        saved = true
        waitForIdle()

        // Assert
        assertEquals(1, leaves)
    }

    // Compose can draw the screen again before it is gone. That must not go back twice.
    @Test
    fun leavesTheScreenOnceWhenItIsDrawnAgain() = runComposeUiTest {
        // Arrange
        var leaves = 0
        var amount by mutableStateOf(1)
        setContent {
            // Read here and not in the lambda, so a new amount draws SavedEffect again.
            val currentAmount = amount
            SavedEffect(saved = true, onSaved = { leaves += currentAmount })
        }
        waitForIdle()

        // Act
        amount = 10
        waitForIdle()

        // Assert
        assertEquals(1, leaves)
    }

    // The save can finish under the login screen: this screen then comes back while the week is already saved.
    @Test
    fun leavesTheScreenWhenTheWeekWasAlreadySavedWhenShown() = runComposeUiTest {
        // Arrange
        var leaves = 0

        // Act
        setContent { SavedEffect(saved = true, onSaved = { leaves++ }) }
        waitForIdle()

        // Assert
        assertEquals(1, leaves)
    }
}
