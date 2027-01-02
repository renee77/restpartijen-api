package nl.restpartijen.app.navigation

import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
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
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import nl.restpartijen.app.core.route.DiscoverRoute
import nl.restpartijen.app.core.route.LoginRoute
import nl.restpartijen.app.core.route.MyOffersRoute
import nl.restpartijen.app.core.route.OpeningHoursRoute
import nl.restpartijen.app.core.route.ProductDetailRoute
import nl.restpartijen.app.core.route.RegisterRoute
import nl.restpartijen.app.core.route.ReservationDetailRoute
import nl.restpartijen.app.core.route.ReservationsRoute
import nl.restpartijen.app.core.route.SupplierProductDetailRoute
import nl.restpartijen.app.core.session.SessionStore
import nl.restpartijen.app.core.theme.ThemeMenu
import nl.restpartijen.app.core.theme.ThemeMode
import nl.restpartijen.app.core.theme.onSelectedTab
import nl.restpartijen.app.core.theme.selectedTab
import nl.restpartijen.app.pricing.ui.ProductDetailScreen
import nl.restpartijen.app.product.ui.OpeningHoursScreen
import nl.restpartijen.app.product.ui.SupplierOfferScreen
import nl.restpartijen.app.product.ui.SupplierProductDetailScreen
import nl.restpartijen.app.reservation.ui.DiscoverScreen
import nl.restpartijen.app.reservation.ui.LocationPermission
import nl.restpartijen.app.reservation.ui.ReservationDetailScreen
import nl.restpartijen.app.reservation.ui.ReservationsScreen
import nl.restpartijen.app.security.ui.AuthScreen
import nl.restpartijen.app.security.ui.AuthUiState
import nl.restpartijen.app.security.ui.AuthViewModel
import nl.restpartijen.app.security.ui.LogoutButton
import nl.restpartijen.app.security.ui.RegisterScreen
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import shared.generated.resources.Res
import shared.generated.resources.common_error
import shared.generated.resources.discover_refresh_failed
import shared.generated.resources.opening_hours_saved
import shared.generated.resources.reservations_refresh_failed

/**
 * Connects every route to its screen (A-23): the only place that knows all features. Each tab has its own back stack
 * (FTD §8.4); [TabNavigator] decides what selecting a tab and going back do.
 *
 * @param themeMode the current theme choice, for the menu in the top app bar (US-15)
 * @param onThemeModeChange called when the user chooses another theme
 * @param locationPermission the location permission of the platform, for Discover (US-04)
 */
@Composable
fun AppNavigation(
    themeMode: ThemeMode,
    onThemeModeChange: (ThemeMode) -> Unit,
    locationPermission: @Composable () -> LocationPermission,
) {
    // One back stack per tab, each starting at the root of that tab. Saved, so they survive rotation.
    val backStacks = TopLevelTab.entries.associateWith { rememberNavBackStack(appSavedStateConfiguration, it.root) }
    // An enum is saveable, so the selected tab survives rotation too.
    val currentTab = rememberSaveable { mutableStateOf(TopLevelTab.DISCOVER) }
    val navigator = remember { TabNavigator(backStacks, currentTab) }

    // Brings back the session of the last time (US-14). Nothing else reads the ordinary store any more, so without
    // this the user would be logged out at every start. appOpened in the ViewModel prevents a rotation from starting
    // restoration a second time. A new process gets a new ViewModel, so it restores again.
    val restoreViewModel = koinViewModel<AuthViewModel>()
    val restoreState by restoreViewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        restoreViewModel.unlockWithFingerprint()
        // Keeps the copies on the device in step with the session in use (O-10); once, however often this runs.
        restoreViewModel.removeKeptCopiesWhenTheSessionEnds()
    }

    // Here and not in a screen, so a short message stays when the screen that caused it closes. The scope is that of
    // AppNavigation for the same reason: the scope of the screen stops with the screen.
    val snackbarHostState = remember { SnackbarHostState() }
    val snackbarScope = rememberCoroutineScope()

    // Snackbars wait for each other. So a new message about a failed refresh replaces the previous one: otherwise
    // switching tabs without a connection would pile them up.
    var refreshFailedJob by remember { mutableStateOf<Job?>(null) }
    fun showRefreshFailed(text: StringResource) {
        refreshFailedJob?.cancel()
        refreshFailedJob = snackbarScope.launch {
            snackbarHostState.showSnackbar(ErrorSnackbarVisuals(getString(text)))
        }
    }

    val errorText = stringResource(Res.string.common_error)
    // So that only an error after a tap on logout is shown here.
    var logoutRequested by remember { mutableStateOf(false) }

    // A stored session that cannot be opened with the fingerprint needs the password: the plain login screen opens
    // (FTD §5.7). A closed question does not come here: that user carries on as a visitor.
    LaunchedEffect(restoreState) {
        if (restoreState == AuthUiState.LoginRequired) {
            restoreViewModel.loginScreenOpened()
            navigator.navigate(LoginRoute)
        }
        if (restoreState == AuthUiState.Error && logoutRequested) {
            // Waits until the snackbar is gone. Resetting first would restart this effect and remove it.
            snackbarHostState.showSnackbar(ErrorSnackbarVisuals(errorText))
            logoutRequested = false
            restoreViewModel.errorShown()
        }
    }

    // The role decides which tabs the bar shows (decision 6). Null until the session has been read: not "logged out",
    // but "not known yet". Then the bar stays empty, so a collector never sees the My offer tab flash by (S-05).
    val sessionStore = koinInject<SessionStore>()
    val tabs by remember(sessionStore) { sessionStore.session.map { visibleTabs(it?.role) } }
        .collectAsStateWithLifecycle(initialValue = null)
    // After drawing, and only when the tabs change: changing state while drawing is not allowed in Compose. Before the
    // session has been read there is nothing to hide yet.
    LaunchedEffect(tabs) { tabs?.let(navigator::showOnly) }

    val sessionActive by remember(sessionStore) { sessionStore.session.map { it != null } }
        .collectAsStateWithLifecycle(initialValue = false)

    val entryProvider = entryProvider<NavKey> {
        entry<DiscoverRoute> {
            DiscoverScreen(
                onProductClick = { productId -> navigator.navigate(ProductDetailRoute(productId)) },
                locationPermission = locationPermission(),
                onRefreshFailed = { showRefreshFailed(Res.string.discover_refresh_failed) },
            )
        }

        // Both ways off the login screen remove it, so the user is back on the screen that asked for it (K-A3). After
        // a login that screen retries its action; after back it drops it (#106). After a login it calls closeLogin, not
        // goBack: the login can hide the tab it was opened on (S-01).
        entry<LoginRoute> {
            AuthScreen(
                onLoggedIn = navigator::closeLogin,
                onRegister = { navigator.navigate(RegisterRoute) },
            )
        }

        entry<RegisterRoute> {
            // Register lies on top of Login, so closeLogin removes both and returns to the screen that asked for the
            // login (K-A3).
            RegisterScreen(onRegistered = navigator::closeLogin)
        }

        entry<ProductDetailRoute> { route ->
            ProductDetailScreen(
                productId = route.productId,
                onLoginRequired = { navigator.navigate(LoginRoute) },
            )
        }

        entry<ReservationsRoute> {
            ReservationsScreen(
                onLoginRequired = { navigator.navigate(LoginRoute) },
                onRefreshFailed = { showRefreshFailed(Res.string.reservations_refresh_failed) },
                onReservationClick = { navigator.navigate(ReservationDetailRoute(it)) },
            )
        }

        entry<ReservationDetailRoute> { route ->
            ReservationDetailScreen(
                reservationId = route.reservationId,
                onLoginRequired = { navigator.navigate(LoginRoute) },
            )
        }

        entry<MyOffersRoute> {
            SupplierOfferScreen(
                onLoginRequired = { navigator.navigate(LoginRoute) },
                onProductClick = { navigator.navigate(SupplierProductDetailRoute(it)) },
                onOpeningHoursClick = { navigator.navigate(OpeningHoursRoute) },
            )
        }

        entry<OpeningHoursRoute> {
            OpeningHoursScreen(
                onSaved = {
                    navigator.goBackFrom(OpeningHoursRoute)
                    // In a coroutine, because showSnackbar waits until the message has gone.
                    snackbarScope.launch { snackbarHostState.showSnackbar(getString(Res.string.opening_hours_saved)) }
                },
                onLoginRequired = { navigator.navigate(LoginRoute) },
            )
        }

        entry<SupplierProductDetailRoute> { route ->
            SupplierProductDetailScreen(
                productId = route.productId,
                onBack = { navigator.goBackFrom(route) },
                onLoginRequired = { navigator.navigate(LoginRoute) },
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
        topBar = {
            AppTopBar(
                title = navigator.currentRoute.title?.let { stringResource(it) },
                onBack = if (navigator.canGoBack) navigator::goBack else null,
                actions = {
                    ThemeMenu(themeMode, onThemeModeChange)
                    LogoutButton(
                        sessionActive = sessionActive,
                        onLogout = {
                            logoutRequested = true
                            restoreViewModel.logout()
                        },
                    )
                },
            )
        },
        bottomBar = {
            NavigationBar {
                // Empty but full height while the session is read, so the screen above does not move.
                tabs.orEmpty().forEach { tab ->
                    NavigationBarItem(
                        selected = tab == navigator.currentTab,
                        onClick = { navigator.selectTab(tab) },
                        // The label says what the tab is, so the icon needs no description of its own.
                        icon = { Icon(painterResource(tab.icon), contentDescription = null) },
                        label = { Text(stringResource(tab.label)) },
                        colors = NavigationBarItemDefaults.colors(
                            indicatorColor = MaterialTheme.colorScheme.selectedTab,
                            selectedIconColor = MaterialTheme.colorScheme.onSelectedTab,
                        ),
                    )
                }
            }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) { AppSnackbar(it.visuals) } },
    ) { innerPadding ->
        NavDisplay(
            // Discover below the current tab: back on the root of another tab ends on Discover.
            entries = navigator.tabsInUse.flatMap { entriesPerTab.getValue(it) },
            onBack = navigator::goBack,
            // The bars take the top and bottom insets, so the screens must not add them again.
            // imePadding ends the screens above the keyboard, so a form can scroll to what is behind it.
            modifier = Modifier.padding(innerPadding).consumeWindowInsets(innerPadding).imePadding(),
        )
    }
}
