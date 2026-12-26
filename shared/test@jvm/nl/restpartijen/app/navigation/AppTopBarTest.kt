package nl.restpartijen.app.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.ColorPainter
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import org.jetbrains.compose.resources.getString
import shared.generated.resources.Res
import shared.generated.resources.app_name
import shared.generated.resources.common_back
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * UI tests of [AppTopBar], the top app bar in the Scaffold of AppNavigation (A-23, #206). The bar is stateless: line 1
 * has the logo and the actions, line 2 the back arrow and the title of the screen. Each test passes in its own title,
 * onBack and actions. The theme icon (#205) and the logout button (#208) are not tested here.
 *
 * The icon in the actions is a ColorPainter, because the app has no icon library; Icon gives a painter without its own
 * size the default icon size, like a real icon. The descriptions of the logo and the arrow come from getString, so the
 * tests pass in every language the JVM runs in.
 *
 * Lives in test@jvm, like the other UI tests, because runComposeUiTest does not run as an Android unit test.
 */
class AppTopBarTest {
    @Test
    fun showsTheLogoWithItsDescription() = runComposeUiTest {
        // Arrange
        val appName = getString(Res.string.app_name)

        // Act
        setContent { AppTopBar(title = null, onBack = null) }

        // Assert
        onNodeWithContentDescription(appName).assertIsDisplayed()
    }

    @Test
    fun showsTheTitle() = runComposeUiTest {
        // Arrange and act
        setContent { AppTopBar(title = "Reserveringen", onBack = null) }

        // Assert
        onNodeWithText("Reserveringen").assertIsDisplayed()
    }

    // A screen reader can jump from heading to heading, so the title of the screen must be one.
    @Test
    fun marksTheTitleAsAHeading() = runComposeUiTest {
        // Arrange and act
        setContent { AppTopBar(title = "Reserveringen", onBack = null) }

        // Assert
        onNodeWithText("Reserveringen").assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading))
    }

    // What the group agreed on in #206: the title is below the logo, with the arrow on its left.
    @Test
    fun putsTheArrowLeftOfTheTitleAndBothBelowTheLogo() = runComposeUiTest {
        // Arrange
        val appName = getString(Res.string.app_name)
        val back = getString(Res.string.common_back)

        // Act
        setContent { AppTopBar(title = "Reserveringen", onBack = {}) }

        // Assert
        val logo = onNodeWithContentDescription(appName).getUnclippedBoundsInRoot()
        val arrow = onNodeWithContentDescription(back).getUnclippedBoundsInRoot()
        val title = onNodeWithText("Reserveringen").getUnclippedBoundsInRoot()
        assertTrue(title.top >= logo.bottom, "The title $title is not below the logo $logo")
        assertTrue(arrow.top >= logo.bottom, "The arrow $arrow is not below the logo $logo")
        assertTrue(arrow.right <= title.left, "The arrow $arrow is not left of the title $title")
    }

    // null means that a screen still shows its own title and back button. An arrow in the bar would then be a
    // second one.
    @Test
    fun showsNoArrowWithoutATitleEvenWithOnBack() = runComposeUiTest {
        // Arrange
        val back = getString(Res.string.common_back)

        // Act
        setContent { AppTopBar(title = null, onBack = {}) }

        // Assert
        onNodeWithContentDescription(back).assertDoesNotExist()
    }

    // An empty second line would show no text and no arrow either, but still take up room. The height shows that.
    @Test
    fun takesNoRoomForASecondLineWithoutATitle() = runComposeUiTest {
        // Arrange
        var title by mutableStateOf<String?>("Reserveringen")
        setContent {
            Box(Modifier.testTag("bar")) { AppTopBar(title = title, onBack = {}) }
        }
        val heightWithTitle = onNodeWithTag("bar").getUnclippedBoundsInRoot().height

        // Act
        title = null
        waitForIdle()

        // Assert
        val heightWithoutTitle = onNodeWithTag("bar").getUnclippedBoundsInRoot().height
        onNodeWithText("Reserveringen").assertDoesNotExist()
        assertTrue(
            heightWithoutTitle < heightWithTitle,
            "$heightWithoutTitle without a title is not lower than $heightWithTitle with one",
        )
    }

    @Test
    fun showsNoArrowWithATitleButWithoutOnBack() = runComposeUiTest {
        // Arrange
        val back = getString(Res.string.common_back)

        // Act
        setContent { AppTopBar(title = "Reserveringen", onBack = null) }

        // Assert
        onNodeWithText("Reserveringen").assertIsDisplayed()
        onNodeWithContentDescription(back).assertDoesNotExist()
    }

    @Test
    fun showsTheArrowAndCallsOnBackOncePerTap() = runComposeUiTest {
        // Arrange
        val back = getString(Res.string.common_back)
        var backs = 0
        setContent { AppTopBar(title = "Reserveringen", onBack = { backs++ }) }

        // Act
        onNodeWithContentDescription(back).assertIsDisplayed().performClick()
        waitForIdle()

        // Assert
        assertEquals(1, backs)
    }

    // #205 and #208 each add an IconButton to actions. The bar must show it and pass the tap on to its onClick.
    @Test
    fun showsAnActionAndPassesTheTapOn() = runComposeUiTest {
        // Arrange
        var clicks = 0
        setContent {
            AppTopBar(
                title = null,
                onBack = null,
                actions = {
                    IconButton(onClick = { clicks++ }) {
                        Icon(painter = ColorPainter(Color.Black), contentDescription = "Thema kiezen")
                    }
                },
            )
        }

        // Act
        onNodeWithContentDescription("Thema kiezen").assertIsDisplayed().performClick()
        waitForIdle()

        // Assert
        assertEquals(1, clicks)
    }

    // NFR-A7: every button in the bar is at least 48 dp. A Material 3 IconButton draws 40 dp, but takes up 48 dp in the
    // layout (minimumInteractiveComponentSize), and the bar must not squeeze it below that. The tagged Box is as large
    // as the space the button gets. Do not check touchBoundsInRoot instead: Compose pads that to 48 dp for anything
    // clickable, so it would also pass for a button that is too small.
    @Test
    fun givesAnIconButtonInTheActionsAtLeast48dpOfSpace() = runComposeUiTest {
        // Arrange and act
        setContent {
            AppTopBar(
                title = null,
                onBack = null,
                actions = {
                    Box(Modifier.testTag("action")) {
                        IconButton(onClick = {}) {
                            Icon(painter = ColorPainter(Color.Black), contentDescription = "Uitloggen")
                        }
                    }
                },
            )
        }

        // Assert
        onNodeWithTag("action").assertWidthIsAtLeast(48.dp).assertHeightIsAtLeast(48.dp)
    }

    // NFR-A7, for the arrow. The bar makes this button itself, so the test cannot put a tagged Box around it.
    // layoutInfo gives the size of the button with all its modifiers, so with the 48 dp of
    // minimumInteractiveComponentSize. assertWidthIsAtLeast would only see the 40 dp that is drawn. The click action
    // makes sure that this is the button and not the icon in it.
    @Test
    fun givesTheArrowAtLeast48dpOfSpace() = runComposeUiTest {
        // Arrange
        val back = getString(Res.string.common_back)

        // Act
        setContent { AppTopBar(title = "Reserveringen", onBack = {}) }

        // Assert
        val arrow = onNodeWithContentDescription(back).assertHasClickAction().fetchSemanticsNode().layoutInfo
        val minimum = with(density) { 48.dp.roundToPx() }
        assertTrue(arrow.width >= minimum, "The arrow is ${arrow.width} px wide, the minimum is $minimum px")
        assertTrue(arrow.height >= minimum, "The arrow is ${arrow.height} px high, the minimum is $minimum px")
    }
}
