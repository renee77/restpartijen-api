package nl.restpartijen.app.navigation

import nl.restpartijen.core.Role
import kotlin.test.Test
import kotlin.test.assertEquals

class TopLevelTabTest {
    private val allTabs = listOf(TopLevelTab.DISCOVER, TopLevelTab.RESERVATIONS, TopLevelTab.MY_OFFERS)

    @Test
    fun showsAllTabsWhenNobodyIsLoggedIn() {
        assertEquals(allTabs, visibleTabs(role = null))
    }

    @Test
    fun showsAllTabsForASupplier() {
        assertEquals(allTabs, visibleTabs(Role.SUPPLIER))
    }

    @Test
    fun showsAllTabsForAnAdmin() {
        assertEquals(allTabs, visibleTabs(Role.ADMIN))
    }

    @Test
    fun hidesMyOffersForACollector() {
        assertEquals(listOf(TopLevelTab.DISCOVER, TopLevelTab.RESERVATIONS), visibleTabs(Role.COLLECTOR))
    }
}
