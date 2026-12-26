package nl.restpartijen.app.core.theme

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.getString
import shared.generated.resources.Res
import shared.generated.resources.theme_choose
import shared.generated.resources.theme_dark
import shared.generated.resources.theme_light
import shared.generated.resources.theme_system
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * UI tests of [ThemeMenu], the theme icon in the top app bar with its menu (US-15, #205). The menu is stateless: each
 * test passes in the current choice. The texts come from getString, so the tests pass in every language the JVM runs in.
 *
 * Lives in test@jvm, like the other UI tests, because runComposeUiTest does not run as an Android unit test.
 */
class ThemeMenuTest {
    // The text of each choice in the menu.
    private suspend fun labels(): Map<ThemeMode, String> = mapOf(
        ThemeMode.SYSTEM to getString(Res.string.theme_system),
        ThemeMode.LIGHT to getString(Res.string.theme_light),
        ThemeMode.DARK to getString(Res.string.theme_dark),
    )

    private suspend fun ComposeUiTest.openMenu() {
        onNodeWithContentDescription(getString(Res.string.theme_choose)).performClick()
        waitForIdle()
    }

    @Test
    fun showsOnlyTheIconAtFirst() = runComposeUiTest {
        // Arrange
        val choose = getString(Res.string.theme_choose)
        val labels = labels()

        // Act
        setContent { ThemeMenu(themeMode = ThemeMode.SYSTEM, onThemeModeChange = {}) }

        // Assert
        onNodeWithContentDescription(choose).assertIsDisplayed()
        labels.values.forEach { onNodeWithText(it).assertDoesNotExist() }
    }

    @Test
    fun aTapOnTheIconShowsTheThreeChoices() = runComposeUiTest {
        // Arrange
        val labels = labels()
        setContent { ThemeMenu(themeMode = ThemeMode.SYSTEM, onThemeModeChange = {}) }

        // Act
        openMenu()

        // Assert
        labels.values.forEach { onNodeWithText(it).assertIsDisplayed().assertHasClickAction() }
    }

    // A screen reader cannot see the check mark, so it needs the selected property. assertIsNotSelected also fails
    // when an item does not have the property at all.
    @Test
    fun onlyTheCurrentChoiceIsSelected() = runComposeUiTest {
        // Arrange
        val labels = labels()
        var current by mutableStateOf(ThemeMode.SYSTEM)
        setContent { ThemeMenu(themeMode = current, onThemeModeChange = {}) }
        openMenu()

        ThemeMode.entries.forEach { mode ->
            // Act
            current = mode
            waitForIdle()

            // Assert
            labels.forEach { (choice, label) ->
                if (choice == mode) {
                    onNodeWithText(label).assertIsSelected()
                } else {
                    onNodeWithText(label).assertIsNotSelected()
                }
            }
        }
    }

    @Test
    fun choosingCallsTheCallbackOnceAndClosesTheMenu() = runComposeUiTest {
        // Arrange
        val labels = labels()
        val chosen = mutableListOf<ThemeMode>()
        setContent { ThemeMenu(themeMode = ThemeMode.SYSTEM, onThemeModeChange = { chosen += it }) }

        labels.forEach { (mode, label) ->
            // Act
            chosen.clear()
            openMenu()
            onNodeWithText(label).performClick()
            waitForIdle()

            // Assert
            assertEquals(listOf(mode), chosen)
            labels.values.forEach { onNodeWithText(it).assertDoesNotExist() }
        }
    }

    // NFR-A7. layoutInfo gives the size of the button with all its modifiers, so with the 48 dp of
    // minimumInteractiveComponentSize. assertWidthIsAtLeast would only see the 40 dp that is drawn. The click action
    // makes sure that this is the button and not the icon in it.
    @Test
    fun givesTheIconAtLeast48dpOfSpace() = runComposeUiTest {
        // Arrange
        val choose = getString(Res.string.theme_choose)

        // Act
        setContent { ThemeMenu(themeMode = ThemeMode.SYSTEM, onThemeModeChange = {}) }

        // Assert
        val button = onNodeWithContentDescription(choose).assertHasClickAction().fetchSemanticsNode().layoutInfo
        val minimum = with(density) { 48.dp.roundToPx() }
        assertTrue(button.width >= minimum, "The button is ${button.width} px wide, the minimum is $minimum px")
        assertTrue(button.height >= minimum, "The button is ${button.height} px high, the minimum is $minimum px")
    }
}
