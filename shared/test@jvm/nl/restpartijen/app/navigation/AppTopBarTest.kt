package nl.restpartijen.app.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.ColorPainter
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * UI tests of [AppTopBar], the top app bar in the Scaffold of AppNavigation (A-23, #206). The bar is stateless and
 * only has two slots, so each test passes in its own content and checks that the bar shows it. What goes in the slots
 * later (the theme icon of #205, the logout button of #208, the left side the group picks) is not tested here.
 *
 * The icon is a ColorPainter, because the app has no icon library; Icon gives a painter without its own size the
 * default icon size, like a real icon.
 *
 * Lives in test@jvm, like the other UI tests, because runComposeUiTest does not run as an Android unit test.
 */
class AppTopBarTest {
    // The left side is still to be agreed (app name, logo or empty). Whatever the group picks goes in the title slot,
    // so the bar must show what is passed there.
    @Test
    fun showsTheTitle() = runComposeUiTest {
        // Arrange and act
        setContent { AppTopBar(title = { Text("Restpartijen") }) }

        // Assert
        onNodeWithText("Restpartijen").assertIsDisplayed()
    }

    // #205 and #208 each add an IconButton to actions. The bar must show it and pass the tap on to its onClick.
    @Test
    fun showsAnActionAndPassesTheTapOn() = runComposeUiTest {
        // Arrange
        var clicks = 0
        setContent {
            AppTopBar(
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
}
