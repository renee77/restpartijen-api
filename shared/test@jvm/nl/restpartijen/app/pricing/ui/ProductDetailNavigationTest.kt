package nl.restpartijen.app.pricing.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.navigation3.runtime.NavKey
import nl.restpartijen.app.core.route.DiscoverRoute
import nl.restpartijen.app.core.route.LoginRequiredEffect
import nl.restpartijen.app.core.route.LoginRoute
import nl.restpartijen.app.core.route.ProductDetailRoute
import nl.restpartijen.app.navigation.TabNavigator
import nl.restpartijen.app.navigation.TopLevelTab
import org.jetbrains.compose.resources.getString
import shared.generated.resources.Res
import shared.generated.resources.product_detail_reserve
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Navigation test of the product detail screen (US-05, FTD §13): reserving without a session opens the login, and
 * closing it returns to the product. The wiring is repeated from AppNavigation; the 401 itself is covered by the
 * ViewModel test.
 */
class ProductDetailNavigationTest {
    @Test
    fun opensLoginAndReturnsToTheProduct() = runComposeUiTest {
        // Arrange
        val backStacks: Map<TopLevelTab, MutableList<NavKey>> =
            TopLevelTab.entries.associateWith { mutableListOf(it.root) }
        val navigator = TabNavigator(backStacks, mutableStateOf(TopLevelTab.DISCOVER))
        navigator.navigate(ProductDetailRoute(42))
        var loginRequired by mutableStateOf(false)
        setContent {
            LoginRequiredEffect(
                loginRequired = loginRequired,
                onLoginRequired = { navigator.navigate(LoginRoute) },
                loginHandled = { loginRequired = false },
                onShown = {},
            )
            ProductDetailContent(
                uiState = ProductDetailUiState.Available(
                    "Brood",
                    250,
                    30,
                    175,
                    "2026-12-10T16:00:00Z",
                    "2026-12-10T18:00:00Z",
                ),
                onRetry = {},
                onBack = {},
                onReserve = { loginRequired = true },
            )
        }

        // Act
        onNodeWithText(getString(Res.string.product_detail_reserve)).performScrollTo().performClick()
        waitForIdle()

        // Assert
        val stack = backStacks.getValue(TopLevelTab.DISCOVER)
        assertEquals(listOf<NavKey>(DiscoverRoute, ProductDetailRoute(42), LoginRoute), stack)

        // Act
        navigator.closeLogin()

        // Assert
        assertEquals(listOf<NavKey>(DiscoverRoute, ProductDetailRoute(42)), stack)
    }
}
