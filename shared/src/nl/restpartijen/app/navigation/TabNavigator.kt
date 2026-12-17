package nl.restpartijen.app.navigation

import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.navigation3.runtime.NavKey
import nl.restpartijen.app.core.route.AppRoute

/**
 * Keeps one back stack per tab and decides what selecting a tab and going back do, following the Navigation 3 recipe
 * "multiple back stacks". Discover is the start tab: back on the root of another tab goes there first ("exit through
 * home"), and only back on Discover closes the app.
 */
class TabNavigator(
    private val backStacks: Map<TopLevelTab, MutableList<NavKey>>,
    currentTab: MutableState<TopLevelTab>,
) {
    /** The tab the user is on. A state, so the bottom bar and NavDisplay recompose when it changes. */
    var currentTab: TopLevelTab by currentTab
        private set

    /** The tabs whose screens NavDisplay gets: Discover always, so back on the root of another tab ends there. */
    val tabsInUse: List<TopLevelTab>
        get() = if (currentTab == TopLevelTab.DISCOVER) {
            listOf(TopLevelTab.DISCOVER)
        } else {
            listOf(TopLevelTab.DISCOVER, currentTab)
        }

    /** Shows [tab]. Its back stack stays as the user left it. */
    fun selectTab(tab: TopLevelTab) {
        currentTab = tab
    }

    /**
     * Opens [route] on top of the current tab. It takes an [AppRoute], not any NavKey: a NavKey outside AppRoute would
     * compile, but crash the app as soon as it saves the back stack (appSavedStateConfiguration does not know it).
     */
    fun navigate(route: AppRoute) {
        backStacks.getValue(currentTab).add(route)
    }

    /** Removes the top screen of the current tab; on the root of a tab other than Discover, goes to Discover. */
    fun goBack() {
        val stack = backStacks.getValue(currentTab)
        if (stack.size > 1) {
            stack.removeAt(stack.lastIndex)
        } else if (currentTab != TopLevelTab.DISCOVER) {
            currentTab = TopLevelTab.DISCOVER
        }
    }

    /**
     * Keeps only [visibleTabs] usable (decision 6). A hidden tab loses its back stack, so it starts at its root when it
     * comes back; is the user on it, the app goes to Discover.
     */
    fun showOnly(visibleTabs: List<TopLevelTab>) {
        for ((tab, stack) in backStacks) {
            if (tab !in visibleTabs) {
                while (stack.size > 1) stack.removeAt(stack.lastIndex)
            }
        }
        if (currentTab !in visibleTabs) {
            currentTab = TopLevelTab.DISCOVER
        }
    }
}
