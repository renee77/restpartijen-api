package nl.restpartijen.app.navigation

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.v2.runComposeUiTest
import nl.restpartijen.app.core.theme.RestpartijenTheme
import nl.restpartijen.app.core.theme.snackbar
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * UI tests of [AppSnackbar] (#162, #208): a failure must not look like a success. In test@jvm, like the other UI tests,
 * because runComposeUiTest does not run as an Android unit test.
 */
class AppSnackbarTest {
    private var green = Color.Unspecified
    private var red = Color.Unspecified

    @Test
    fun aMessageIsGreen() = runComposeUiTest {
        // Act
        showSnackbar { it.showSnackbar("Saved") }

        // Assert
        assertEquals(green, backgroundOf("Saved"))
    }

    @Test
    fun anErrorIsRed() = runComposeUiTest {
        // Act
        showSnackbar { it.showSnackbar(ErrorSnackbarVisuals("Failed")) }

        // Assert
        assertEquals(red, backgroundOf("Failed"))
    }

    private fun ComposeUiTest.showSnackbar(show: suspend (SnackbarHostState) -> Unit) {
        // The clock stands still, so the snackbar cannot disappear before the test has looked at it.
        mainClock.autoAdvance = false
        setContent {
            RestpartijenTheme(darkTheme = false) {
                green = MaterialTheme.colorScheme.snackbar
                red = MaterialTheme.colorScheme.error
                val hostState = remember { SnackbarHostState() }
                LaunchedEffect(Unit) { show(hostState) }
                SnackbarHost(hostState) { AppSnackbar(it.visuals) }
            }
        }
        // Long enough for the fade-in, shorter than the four seconds of a short snackbar.
        mainClock.advanceTimeBy(1_000)
    }

    // The text is as wide as the bar and centred, so its top left corner shows only the colour of the bar.
    private fun ComposeUiTest.backgroundOf(text: String): Color =
        onNodeWithText(text).captureToImage().toPixelMap()[0, 0]
}
