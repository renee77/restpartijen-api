package nl.restpartijen.app.security.ui

import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.navigation3.runtime.NavKey
import nl.restpartijen.app.core.route.DiscoverRoute
import nl.restpartijen.app.core.route.LoginRoute
import nl.restpartijen.app.core.route.RegisterRoute
import nl.restpartijen.app.navigation.TabNavigator
import nl.restpartijen.app.navigation.TopLevelTab
import org.jetbrains.compose.resources.getString
import shared.generated.resources.Res
import shared.generated.resources.login_to_register
import java.util.Locale
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Navigation test of the login screen (#172, FTD §13): tapping the register button opens the register screen on top of
 * the login. The wiring of onRegister is the same as in AppNavigation, but repeated here, so this test does not guard
 * AppNavigation itself.
 */
class LoginNavigationTest {
    private val originalLocale = Locale.getDefault()

    @AfterTest
    fun restoreLocale() {
        Locale.setDefault(originalLocale)
    }

    @Test
    fun opensRegisterOnTopOfLoginWhenTheRegisterButtonIsTapped() = runComposeUiTest {
        // Arrange
        Locale.setDefault(Locale.forLanguageTag("nl"))
        val backStacks: Map<TopLevelTab, MutableList<NavKey>> =
            TopLevelTab.entries.associateWith { mutableListOf(it.root) }
        val navigator = TabNavigator(backStacks, mutableStateOf(TopLevelTab.DISCOVER))
        navigator.navigate(LoginRoute)
        setContent {
            AuthContent(
                uiState = AuthUiState.Waiting,
                onLogin = { _, _ -> },
                onRegister = { navigator.navigate(RegisterRoute) },
                onAcceptFingerprint = {},
                onDeclineFingerprint = {},
            )
        }

        // Act
        onNodeWithText(getString(Res.string.login_to_register)).performScrollTo().performClick()
        waitForIdle()

        // Assert
        assertEquals(
            listOf<NavKey>(DiscoverRoute, LoginRoute, RegisterRoute),
            backStacks.getValue(TopLevelTab.DISCOVER),
        )
    }
}
