package nl.restpartijen.app.navigation

import androidx.compose.runtime.mutableStateOf
import androidx.navigation3.runtime.NavKey
import nl.restpartijen.app.core.route.DiscoverRoute
import nl.restpartijen.app.core.route.LoginRoute
import nl.restpartijen.app.core.route.MyOffersRoute
import nl.restpartijen.app.core.route.ProductDetailRoute
import nl.restpartijen.app.core.route.RegisterRoute
import nl.restpartijen.app.core.route.ReservationsRoute
import nl.restpartijen.app.core.route.SupplierProductDetailRoute
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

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
    fun closesTheScreenThatAsksToGoBack() {
        navigator.selectTab(TopLevelTab.MY_OFFERS)
        navigator.navigate(SupplierProductDetailRoute(42))

        navigator.goBackFrom(SupplierProductDetailRoute(42))

        assertEquals(TopLevelTab.MY_OFFERS, navigator.currentTab)
        assertEquals(listOf<NavKey>(MyOffersRoute), backStacks.getValue(TopLevelTab.MY_OFFERS))
    }

    // A double tap on back: the second one comes from a screen that is already closing, and must not leave My offer.
    @Test
    fun staysOnMyOfferWhenAClosedScreenAsksToGoBackAgain() {
        navigator.selectTab(TopLevelTab.MY_OFFERS)
        navigator.navigate(SupplierProductDetailRoute(42))
        navigator.goBackFrom(SupplierProductDetailRoute(42))

        navigator.goBackFrom(SupplierProductDetailRoute(42))

        assertEquals(TopLevelTab.MY_OFFERS, navigator.currentTab)
    }

    @Test
    fun neverRemovesTheRootOfDiscover() {
        navigator.goBack()

        assertEquals(listOf<NavKey>(DiscoverRoute), backStacks.getValue(TopLevelTab.DISCOVER))
    }

    @Test
    fun goesToDiscoverWhenTheCurrentTabIsHidden() {
        navigator.selectTab(TopLevelTab.MY_OFFERS)

        navigator.showOnly(listOf(TopLevelTab.DISCOVER, TopLevelTab.RESERVATIONS))

        assertEquals(TopLevelTab.DISCOVER, navigator.currentTab)
    }

    @Test
    fun clearsTheBackStackOfAHiddenTabDownToItsRoot() {
        navigator.selectTab(TopLevelTab.MY_OFFERS)
        navigator.navigate(ProductDetailRoute(42))

        navigator.showOnly(listOf(TopLevelTab.DISCOVER, TopLevelTab.RESERVATIONS))

        assertEquals(listOf<NavKey>(MyOffersRoute), backStacks.getValue(TopLevelTab.MY_OFFERS))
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

    // goBack has its own branch for a stack deeper than its root; this keeps it from also changing the tab (S-07).
    @Test
    fun staysOnTheCurrentTabOnBackOnADeeperScreen() {
        navigator.selectTab(TopLevelTab.RESERVATIONS)
        navigator.navigate(ProductDetailRoute(7))

        navigator.goBack()

        assertEquals(listOf<NavKey>(ReservationsRoute), backStacks.getValue(TopLevelTab.RESERVATIONS))
        assertEquals(TopLevelTab.RESERVATIONS, navigator.currentTab)
    }

    @Test
    fun removesOnlyTheLoginScreenWhenClosingLogin() {
        navigator.navigate(ProductDetailRoute(42))
        navigator.navigate(LoginRoute)

        navigator.closeLogin()

        assertEquals(listOf<NavKey>(DiscoverRoute, ProductDetailRoute(42)), backStacks.getValue(TopLevelTab.DISCOVER))
    }

    @Test
    fun removesTheScreensAboveTheLoginScreenWhenClosingLogin() {
        navigator.navigate(ProductDetailRoute(42))
        navigator.navigate(LoginRoute)
        navigator.navigate(RegisterRoute)

        navigator.closeLogin()

        assertEquals(listOf<NavKey>(DiscoverRoute, ProductDetailRoute(42)), backStacks.getValue(TopLevelTab.DISCOVER))
    }

    // S-01: logging in as a collector from My offer hides that tab, so the app is on Discover when the login closes.
    // Closing it must not take the top screen of Discover, as goBack did.
    @Test
    fun keepsTheTopScreenOfDiscoverWhenTheLoginTabWasHidden() {
        navigator.navigate(ProductDetailRoute(42))
        navigator.selectTab(TopLevelTab.MY_OFFERS)
        navigator.navigate(LoginRoute)
        navigator.showOnly(listOf(TopLevelTab.DISCOVER, TopLevelTab.RESERVATIONS))

        navigator.closeLogin()

        assertEquals(listOf<NavKey>(DiscoverRoute, ProductDetailRoute(42)), backStacks.getValue(TopLevelTab.DISCOVER))
        assertEquals(TopLevelTab.DISCOVER, navigator.currentTab)
    }

    @Test
    fun changesNothingWhenClosingLoginWithTheLoginScreenOnAnotherTab() {
        navigator.navigate(LoginRoute)
        navigator.selectTab(TopLevelTab.RESERVATIONS)
        navigator.navigate(ProductDetailRoute(7))

        navigator.closeLogin()

        assertEquals(listOf<NavKey>(DiscoverRoute, LoginRoute), backStacks.getValue(TopLevelTab.DISCOVER))
        val expected = listOf<NavKey>(ReservationsRoute, ProductDetailRoute(7))
        assertEquals(expected, backStacks.getValue(TopLevelTab.RESERVATIONS))
        assertEquals(TopLevelTab.RESERVATIONS, navigator.currentTab)
    }

    // S-01 in the other order: the login closes before the session hides My offer.
    @Test
    fun keepsTheTopScreenOfDiscoverWhenTheLoginClosesBeforeItsTabIsHidden() {
        navigator.navigate(ProductDetailRoute(42))
        navigator.selectTab(TopLevelTab.MY_OFFERS)
        navigator.navigate(LoginRoute)

        navigator.closeLogin()
        navigator.showOnly(listOf(TopLevelTab.DISCOVER, TopLevelTab.RESERVATIONS))

        assertEquals(listOf<NavKey>(MyOffersRoute), backStacks.getValue(TopLevelTab.MY_OFFERS))
        assertEquals(listOf<NavKey>(DiscoverRoute, ProductDetailRoute(42)), backStacks.getValue(TopLevelTab.DISCOVER))
        assertEquals(TopLevelTab.DISCOVER, navigator.currentTab)
    }

    @Test
    fun changesNothingWhenClosingLoginWithoutALoginScreen() {
        navigator.navigate(ProductDetailRoute(1))

        navigator.closeLogin()

        assertEquals(listOf<NavKey>(DiscoverRoute, ProductDetailRoute(1)), backStacks.getValue(TopLevelTab.DISCOVER))
        assertEquals(TopLevelTab.DISCOVER, navigator.currentTab)
    }

    @Test
    fun neverRemovesTheRootWhenClosingLogin() {
        val stacks: Map<TopLevelTab, MutableList<NavKey>> = TopLevelTab.entries.associateWith {
            if (it == TopLevelTab.DISCOVER) mutableListOf(LoginRoute) else mutableListOf(it.root)
        }
        val loginAtRoot = TabNavigator(stacks, mutableStateOf(TopLevelTab.DISCOVER))

        loginAtRoot.closeLogin()

        assertEquals(listOf<NavKey>(LoginRoute), stacks.getValue(TopLevelTab.DISCOVER))
        assertEquals(TopLevelTab.DISCOVER, loginAtRoot.currentTab)
    }

    @Test
    fun isOnTheRootOfDiscoverAtTheStartAndCannotGoBack() {
        assertEquals(DiscoverRoute, navigator.currentRoute)
        assertFalse(navigator.canGoBack)
    }

    @Test
    fun isOnTheOpenedScreenAndCanGoBack() {
        navigator.navigate(ProductDetailRoute(42))

        assertEquals(ProductDetailRoute(42), navigator.currentRoute)
        assertTrue(navigator.canGoBack)
    }

    // With two screens above the root, back shows the first one, and there is still a screen below it.
    @Test
    fun followsEachStepBackDownToTheRoot() {
        navigator.navigate(ProductDetailRoute(42))
        navigator.navigate(LoginRoute)

        navigator.goBack()

        assertEquals(ProductDetailRoute(42), navigator.currentRoute)
        assertTrue(navigator.canGoBack)

        navigator.goBack()

        assertEquals(DiscoverRoute, navigator.currentRoute)
        assertFalse(navigator.canGoBack)
    }

    // System back goes to Discover from here, but the bar shows no arrow: the tab itself has no screen to go back to.
    @Test
    fun cannotGoBackOnTheRootOfAnotherTab() {
        navigator.selectTab(TopLevelTab.RESERVATIONS)
        assertEquals(ReservationsRoute, navigator.currentRoute)
        assertFalse(navigator.canGoBack)

        navigator.selectTab(TopLevelTab.MY_OFFERS)
        assertEquals(MyOffersRoute, navigator.currentRoute)
        assertFalse(navigator.canGoBack)
    }

    // Each tab keeps its own screens, so an open screen on Discover must not give Reservations an arrow.
    @Test
    fun followsTheCurrentTabWhenSwitchingAwayAndBack() {
        navigator.navigate(ProductDetailRoute(42))

        navigator.selectTab(TopLevelTab.RESERVATIONS)

        assertEquals(ReservationsRoute, navigator.currentRoute)
        assertFalse(navigator.canGoBack)

        navigator.selectTab(TopLevelTab.DISCOVER)

        assertEquals(ProductDetailRoute(42), navigator.currentRoute)
        assertTrue(navigator.canGoBack)
    }

    // A double tap: the second one comes before the new screen covers the button.
    @Test
    fun opensTheSameScreenOnlyOnceOnADoubleTap() {
        navigator.selectTab(TopLevelTab.MY_OFFERS)

        navigator.navigate(SupplierProductDetailRoute(42))
        navigator.navigate(SupplierProductDetailRoute(42))

        assertEquals(
            listOf<NavKey>(MyOffersRoute, SupplierProductDetailRoute(42)),
            backStacks.getValue(TopLevelTab.MY_OFFERS),
        )
    }
}
