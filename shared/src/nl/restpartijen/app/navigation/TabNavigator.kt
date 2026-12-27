package nl.restpartijen.app.navigation

import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.navigation3.runtime.NavKey
import nl.restpartijen.app.core.route.AppRoute
import nl.restpartijen.app.core.route.LoginRoute
import nl.restpartijen.app.core.route.RegisterRoute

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

    /**
     * The screen on top of the current tab. Read from the back stacks, which are snapshot state, so the top bar
     * follows it.
     */
    val currentRoute: AppRoute
        // Always an AppRoute: every root is one, and navigate takes nothing else.
        get() = backStacks.getValue(currentTab).last() as AppRoute

    /**
     * Whether the top bar shows a back arrow: only when a screen lies below the current one in this tab. Not on the
     * root of another tab, although [goBack] goes to Discover from there: the bottom bar already does that.
     */
    val canGoBack: Boolean
        get() = backStacks.getValue(currentTab).size > 1

    /** Shows [tab]. Its back stack stays as the user left it. */
    fun selectTab(tab: TopLevelTab) {
        currentTab = tab
    }

    /**
     * Opens [route] on top of the current tab. It takes an [AppRoute], not any NavKey: a NavKey outside AppRoute would
     * compile, but crash the app as soon as it saves the back stack (appSavedStateConfiguration does not know it).
     * Does nothing when that screen is already on top.
     */
    fun navigate(route: AppRoute) {
        val stack = backStacks.getValue(currentTab)
        // Prevents a double tap from opening the same screen twice.
        if (stack.last() != route) stack.add(route)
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
     * Goes back from the screen of [route], and does nothing when that screen is no longer on top of the current tab.
     * A screen that is closing can still ask to go back, such as on a double tap; [goBack] would then also leave the
     * screen below it, and from the root of My offer end on Discover (#161).
     */
    fun goBackFrom(route: AppRoute) {
        if (backStacks.getValue(currentTab).last() == route) goBack()
    }

    /**
     * Removes [LoginRoute] and the screens above it ([RegisterRoute]) from the current tab, so the user is back on the
     * screen that asked for the login (K-A3). Never changes the tab, and never removes a root: without a [LoginRoute]
     * above the root of the current tab, nothing changes.
     *
     * Not [goBack]: a login can hide the tab it was opened on (a collector logging in from My offer), and then
     * [showOnly] has already cleared that stack. One step back would take the top screen off Discover (S-01). Only the
     * current tab, because another tab can hold a login of its own that is still waiting. One exception: when
     * [showOnly] has already moved to Discover, a login waiting there closes too. The user is logged in by then, so
     * the screen below it still gets its retry ([nl.restpartijen.app.core.route.LoginRetry]).
     */
    fun closeLogin() {
        val stack = backStacks.getValue(currentTab)
        val login = stack.lastIndexOf(LoginRoute)
        if (login < 1) return
        while (stack.size > login) stack.removeAt(stack.lastIndex)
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
