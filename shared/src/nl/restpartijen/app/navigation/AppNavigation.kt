package nl.restpartijen.app.navigation

import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberDecoratedNavEntries
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import kotlinx.coroutines.launch
import nl.restpartijen.app.TemporaryDiscoverScreen
import nl.restpartijen.app.TemporaryMyOffersScreen
import nl.restpartijen.app.TemporaryReservationsScreen
import nl.restpartijen.app.core.model.Session
import nl.restpartijen.app.core.route.DiscoverRoute
import nl.restpartijen.app.core.route.LoginRoute
import nl.restpartijen.app.core.route.MyOfferRoute
import nl.restpartijen.app.core.route.ProductDetailRoute
import nl.restpartijen.app.core.route.RegisterRoute
import nl.restpartijen.app.core.route.ReservationsRoute
import nl.restpartijen.app.core.session.SessionStore
import nl.restpartijen.app.pricing.ui.ProductDetailScreen
import nl.restpartijen.app.security.ui.AuthScreen
import nl.restpartijen.app.security.ui.AuthUiState
import nl.restpartijen.app.security.ui.AuthViewModel
import nl.restpartijen.app.security.ui.LoginScreen
import nl.restpartijen.app.security.ui.RegisterScreen
import nl.restpartijen.core.Role
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel

/**
 * Connects every route to its screen (A-23): the only place that knows all features. Each tab has its own back stack
 * (FTD §8.4); [TabNavigator] decides what selecting a tab and going back do.
 */
@Composable
fun AppNavigation() {
    // One back stack per tab, each starting at the root of that tab. Saved, so they survive rotation.
    val backStacks = TopLevelTab.entries.associateWith { rememberNavBackStack(it.root) }
    // An enum is saveable, so the selected tab survives rotation too.
    val currentTab = rememberSaveable { mutableStateOf(TopLevelTab.DISCOVER) }
    val navigator = remember { TabNavigator(backStacks, currentTab) }

    // Brings back the session of the last time (US-14). Nothing else reads the ordinary store any more, so without
    // this the user would be logged out at every start. This ViewModel belongs to the activity and not to a screen, so
    // it lives as long as the app. The flags are saved, so a rotation does not ask for the fingerprint again and does
    // not open the login screen a second time.
    val restoreViewModel = koinViewModel<AuthViewModel>()
    val restoreState by restoreViewModel.uiState.collectAsStateWithLifecycle()
    var restoreStarted by rememberSaveable { mutableStateOf(false) }
    var loginOpened by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        if (!restoreStarted) {
            restoreStarted = true
            restoreViewModel.unlockWithFingerprint()
        }
        // Keeps the copies on the device in step with the session in use (O-10); once, however often this runs.
        restoreViewModel.removeKeptCopiesWhenTheSessionEnds()
    }

    // A stored session that cannot be opened with the fingerprint (not recognised, no biometrics left, an invalid key
    // or a failing Keystore) needs the password: the plain login screen opens (FTD §5.7). A closed question does not
    // come here: that user carries on as a visitor. A device that never had a fingerprint restores its ordinary
    // session, or stays a visitor, without a login screen.
    LaunchedEffect(restoreState) {
        if (restoreState == AuthUiState.LoginRequired && !loginOpened) {
            loginOpened = true
            navigator.navigate(LoginRoute)
        }
    }

    // The role decides which tabs the bar shows (decision 6). Until the first session arrives: logged out.
    val sessionStore = koinInject<SessionStore>()
    val session by sessionStore.session.collectAsStateWithLifecycle(initialValue = null)
    val tabs = visibleTabs(session?.role)
    // After drawing, and only when the tabs change: changing state while drawing is not allowed in Compose.
    LaunchedEffect(tabs) { navigator.showOnly(tabs) }
    // save() and clear() are suspend functions, so the temporary login buttons start them in this scope.
    val scope = rememberCoroutineScope()

    val entryProvider = entryProvider<NavKey> {
        entry<DiscoverRoute> {
            TemporaryDiscoverScreen { productId -> navigator.navigate(ProductDetailRoute(productId)) }
        }

        // Both ways off the login screen remove it, so the user is back on the screen that asked for it (K-A3). After
        // a login that screen retries its action; after back it drops it (#106).
        entry<LoginRoute> {
            AuthScreen(
                onLoggedIn = navigator::goBack,
                onRegister = { navigator.navigate(RegisterRoute) },
            )
        }

        entry<RegisterRoute> {
            // Register lies on top of Login, so two steps back remove both and return to the screen that asked for
            // the login (K-A3).
            RegisterScreen(onRegistered = {
                navigator.goBack()
                navigator.goBack()
            })
        }

        entry<ProductDetailRoute> { route ->
            ProductDetailScreen(productId = route.productId, onBack = navigator::goBack)
        }

        entry<ReservationsRoute> {
            TemporaryReservationsScreen { productId -> navigator.navigate(ProductDetailRoute(productId)) }
        }

        entry<MyOfferRoute> {
            val authViewModel = koinViewModel<AuthViewModel>()
            // TEMPORARY: test sessions, like the temporary login screen of Lonneke will make (A-32).
            TemporaryMyOffersScreen(
                onOpenLogin = { navigator.navigate(LoginRoute) },
                onLoginAsCollector = {
                    scope.launch { sessionStore.save(Session("test-token", Role.COLLECTOR, supplierId = null)) }
                },
                onLoginAsSupplier = {
                    scope.launch { sessionStore.save(Session("test-token", Role.SUPPLIER, supplierId = 1)) }
                },
                onLogout = authViewModel::logout,
            )
        }
    }

    // The decorators per tab: a tab that is not shown keeps its screens, their ViewModels and their saved state.
    val entriesPerTab = TopLevelTab.entries.associateWith { tab ->
        rememberDecoratedNavEntries(
            backStack = backStacks.getValue(tab),
            entryDecorators = listOf(
                rememberSaveableStateHolderNavEntryDecorator<NavKey>(),
                rememberViewModelStoreNavEntryDecorator<NavKey>(),
            ),
            entryProvider = entryProvider,
        )
    }

    Scaffold(
        bottomBar = {
            NavigationBar {
                tabs.forEach { tab ->
                    NavigationBarItem(
                        selected = tab == navigator.currentTab,
                        onClick = { navigator.selectTab(tab) },
                        // The label says what the tab is, so the icon needs no description of its own.
                        icon = { Icon(painterResource(tab.icon), contentDescription = null) },
                        label = { Text(stringResource(tab.label)) },
                    )
                }
            }
        },
    ) { innerPadding ->
        NavDisplay(
            // Discover below the current tab: back on the root of another tab ends on Discover.
            entries = navigator.tabsInUse.flatMap { entriesPerTab.getValue(it) },
            onBack = navigator::goBack,
            // The bar takes the bottom inset, so the screens must not add it again.
            modifier = Modifier.padding(innerPadding).consumeWindowInsets(innerPadding),
        )
    }
}
