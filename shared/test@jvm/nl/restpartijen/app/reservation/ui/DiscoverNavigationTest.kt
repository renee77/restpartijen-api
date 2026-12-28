package nl.restpartijen.app.reservation.ui

import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.navigation3.runtime.NavKey
import nl.restpartijen.app.core.route.DiscoverRoute
import nl.restpartijen.app.core.route.ProductDetailRoute
import nl.restpartijen.app.navigation.TabNavigator
import nl.restpartijen.app.navigation.TopLevelTab
import nl.restpartijen.app.reservation.data.foundProduct
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Navigation test of Discover (epic #163, FTD §13): a tap on a product opens its detail screen on top of Discover
 * (K-A1). The wiring is repeated from AppNavigation.
 */
class DiscoverNavigationTest {
    @Test
    fun aTapOnAProductOpensItsDetailScreen() = runComposeUiTest {
        // Arrange
        val backStacks: Map<TopLevelTab, MutableList<NavKey>> =
            TopLevelTab.entries.associateWith { mutableListOf(it.root) }
        val navigator = TabNavigator(backStacks, mutableStateOf(TopLevelTab.DISCOVER))
        val products = listOf(foundProduct(id = 1, name = "Goudse kaas"), foundProduct(id = 42, name = "Brood"))
        setContent {
            DiscoverContent(
                uiState = DiscoverUiState(results = SearchResults.Found(products)),
                onFilterChange = {},
                onRetry = {},
                onProductClick = { productId -> navigator.navigate(ProductDetailRoute(productId)) },
            )
        }

        // Act
        onNodeWithText("Brood").performClick()
        waitForIdle()

        // Assert
        val stack = backStacks.getValue(TopLevelTab.DISCOVER)
        assertEquals(listOf<NavKey>(DiscoverRoute, ProductDetailRoute(42)), stack)
    }
}
