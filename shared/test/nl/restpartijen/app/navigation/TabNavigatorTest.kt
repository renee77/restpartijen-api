package nl.restpartijen.app.navigation

import androidx.compose.runtime.mutableStateOf
import androidx.navigation3.runtime.NavKey
import nl.restpartijen.app.core.navigation.DiscoverRoute
import nl.restpartijen.app.core.navigation.MyOfferRoute
import nl.restpartijen.app.core.navigation.ProductDetailRoute
import nl.restpartijen.app.core.navigation.ReservationsRoute
import kotlin.test.Test
import kotlin.test.assertEquals

class TabNavigatorTest {
    private val backStacks: Map<TopLevelTab, MutableList<NavKey>> =
        TopLevelTab.entries.associateWith { mutableListOf(it.root) }
    private val navigator = TabNavigator(backStacks, mutableStateOf(TopLevelTab.DISCOVER))

    @Test
    fun startsOnDiscoverWithOnlyDiscoverInUse() {
        assertEquals(TopLevelTab.DISCOVER, navigator.currentTab)
        assertEquals(listOf(TopLevelTab.DISCOVER), navigator.tabsInUse)
    }

    @Test
    fun keepsDiscoverInUseBelowAnotherTab() {
        navigator.selectTab(TopLevelTab.RESERVATIONS)

        assertEquals(listOf(TopLevelTab.DISCOVER, TopLevelTab.RESERVATIONS), navigator.tabsInUse)
    }

    @Test
    fun opensARouteOnTopOfTheCurrentTabOnly() {
        navigator.navigate(ProductDetailRoute(42))

        assertEquals(listOf<NavKey>(DiscoverRoute, ProductDetailRoute(42)), backStacks.getValue(TopLevelTab.DISCOVER))
        assertEquals(listOf<NavKey>(ReservationsRoute), backStacks.getValue(TopLevelTab.RESERVATIONS))
    }

    @Test
    fun keepsTheBackStackOfATabWhenSwitchingAwayAndBack() {
        navigator.navigate(ProductDetailRoute(42))

        navigator.selectTab(TopLevelTab.RESERVATIONS)
        navigator.selectTab(TopLevelTab.DISCOVER)

        assertEquals(listOf<NavKey>(DiscoverRoute, ProductDetailRoute(42)), backStacks.getValue(TopLevelTab.DISCOVER))
    }

    @Test
    fun removesTheTopScreenOfTheCurrentTabOnBack() {
        navigator.navigate(ProductDetailRoute(42))

        navigator.goBack()

        assertEquals(listOf<NavKey>(DiscoverRoute), backStacks.getValue(TopLevelTab.DISCOVER))
    }

    @Test
    fun goesToDiscoverOnBackOnTheRootOfAnotherTab() {
        navigator.selectTab(TopLevelTab.RESERVATIONS)

        navigator.goBack()

        assertEquals(TopLevelTab.DISCOVER, navigator.currentTab)
        assertEquals(listOf<NavKey>(ReservationsRoute), backStacks.getValue(TopLevelTab.RESERVATIONS))
    }

    @Test
    fun neverRemovesTheRootOfDiscover() {
        navigator.goBack()

        assertEquals(listOf<NavKey>(DiscoverRoute), backStacks.getValue(TopLevelTab.DISCOVER))
    }

    @Test
    fun goesToDiscoverWhenTheCurrentTabIsHidden() {
        navigator.selectTab(TopLevelTab.MY_OFFER)

        navigator.showOnly(listOf(TopLevelTab.DISCOVER, TopLevelTab.RESERVATIONS))

        assertEquals(TopLevelTab.DISCOVER, navigator.currentTab)
    }

    @Test
    fun clearsTheBackStackOfAHiddenTabDownToItsRoot() {
        navigator.selectTab(TopLevelTab.MY_OFFER)
        navigator.navigate(ProductDetailRoute(42))

        navigator.showOnly(listOf(TopLevelTab.DISCOVER, TopLevelTab.RESERVATIONS))

        assertEquals(listOf<NavKey>(MyOfferRoute), backStacks.getValue(TopLevelTab.MY_OFFER))
    }

    @Test
    fun staysOnTheCurrentTabWhenItIsStillVisible() {
        navigator.selectTab(TopLevelTab.RESERVATIONS)
        navigator.navigate(ProductDetailRoute(7))

        navigator.showOnly(listOf(TopLevelTab.DISCOVER, TopLevelTab.RESERVATIONS))

        assertEquals(TopLevelTab.RESERVATIONS, navigator.currentTab)
        val expected = listOf<NavKey>(ReservationsRoute, ProductDetailRoute(7))
        assertEquals(expected, backStacks.getValue(TopLevelTab.RESERVATIONS))
    }
}
