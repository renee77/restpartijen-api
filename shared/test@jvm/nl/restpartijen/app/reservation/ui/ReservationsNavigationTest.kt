package nl.restpartijen.app.reservation.ui

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.navigation3.runtime.NavKey
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import nl.restpartijen.app.core.model.Session
import nl.restpartijen.app.core.route.LoginRoute
import nl.restpartijen.app.core.route.ReservationsRoute
import nl.restpartijen.app.core.session.FakeSessionStore
import nl.restpartijen.app.navigation.TabNavigator
import nl.restpartijen.app.navigation.TopLevelTab
import nl.restpartijen.app.reservation.data.FakeOwnReservationsRepository
import nl.restpartijen.app.reservation.data.ownReservation
import nl.restpartijen.app.reservation.data.reservedProduct
import nl.restpartijen.app.reservation.data.unauthorized
import nl.restpartijen.core.Role
import org.jetbrains.compose.resources.getString
import org.koin.compose.KoinIsolatedContext
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.koinApplication
import org.koin.dsl.module
import shared.generated.resources.Res
import shared.generated.resources.common_retry
import shared.generated.resources.error_login_required
import shared.generated.resources.reservations_cancel
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Navigation test of My reservations (US-06, #170) and the "expired token" scenario of #191: a 401 puts the login on
 * top, and after logging in the action still goes through. The real [ReservationsScreen] and ViewModel, with a fake
 * repository; the wiring is repeated from AppNavigation.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class ReservationsNavigationTest {
    private val session = Session("test-token", Role.COLLECTOR, supplierId = null)
    private val sessionStore = FakeSessionStore()
    private val repository = FakeOwnReservationsRepository(
        sessionStore,
        listOf(ownReservation(id = 5, product = reservedProduct(name = "Goudse kaas"))),
    )

    // Its own Koin, only for this composition: nothing is registered globally, so other tests do not notice it.
    private val koin = koinApplication {
        modules(module { viewModel { ReservationsViewModel(repository, sessionStore) } })
    }

    // Stands in for the entry on the back stack, which keeps the ViewModel while the login lies on top.
    private val owner = object : ViewModelStoreOwner {
        override val viewModelStore = ViewModelStore()
    }

    // Snapshot lists, as in the app, so the composition follows them.
    private val backStacks: Map<TopLevelTab, MutableList<NavKey>> =
        TopLevelTab.entries.associateWith { mutableStateListOf(it.root) }
    private val navigator = TabNavigator(backStacks, mutableStateOf(TopLevelTab.RESERVATIONS))
    private val stack get() = backStacks.getValue(TopLevelTab.RESERVATIONS).toList()

    private val listOnTop = listOf<NavKey>(ReservationsRoute)
    private val loginOnTop = listOf<NavKey>(ReservationsRoute, LoginRoute)

    @BeforeTest
    fun setMainDispatcher() {
        // viewModelScope runs on Main, which a JVM test does not have.
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @AfterTest
    fun cleanUp() {
        owner.viewModelStore.clear()
        koin.close()
        Dispatchers.resetMain()
    }

    // Like NavDisplay: the screen leaves the composition while the login lies on top, and comes back after it.
    private fun ComposeUiTest.openReservations() {
        setContent {
            KoinIsolatedContext(koin) {
                CompositionLocalProvider(LocalViewModelStoreOwner provides owner) {
                    if (navigator.currentRoute == ReservationsRoute) {
                        ReservationsScreen(onLoginRequired = { navigator.navigate(LoginRoute) })
                    }
                }
            }
        }
        waitForIdle()
    }

    // What the login screen does: save the session, and then close itself.
    private suspend fun ComposeUiTest.logIn() {
        sessionStore.save(session)
        navigator.closeLogin()
        waitForIdle()
    }

    @Test
    fun openingTheTabWithoutALoginOpensTheLoginAndThenTheList() = runComposeUiTest {
        // Act
        openReservations()

        // Assert
        assertEquals(loginOnTop, stack)

        // Act
        logIn()

        // Assert
        assertEquals(listOnTop, stack)
        onNodeWithText("Goudse kaas").assertIsDisplayed()
    }

    // The plugin clears the session before the 401 reaches the ViewModel (A-30).
    @Test
    fun anExpiredTokenWhileCancellingOpensTheLoginAndThenCancels() = runComposeUiTest {
        // Arrange
        val cancel = getString(Res.string.reservations_cancel)
        sessionStore.save(session)
        openReservations()
        onNodeWithText("Goudse kaas").assertIsDisplayed()
        repository.nextCancel {
            sessionStore.clear()
            unauthorized
        }

        // Act
        onNodeWithText(cancel).performClick()
        onNode(hasText(cancel) and hasClickAction() and hasAnyAncestor(isDialog())).performClick()
        waitForIdle()

        // Assert
        assertEquals(loginOnTop, stack)
        assertEquals(listOf(5L), repository.cancelRequests)

        // Act
        logIn()

        // Assert: cancelled without asking again.
        assertEquals(listOnTop, stack)
        assertEquals(listOf(5L, 5L), repository.cancelRequests)
        onNodeWithText("Goudse kaas").assertDoesNotExist()
    }

    // Back must not open the login again at once, or the user could never leave it. "Opnieuw" does open it.
    @Test
    fun goingBackFromTheLoginStaysOnTheListUntilRetry() = runComposeUiTest {
        // Arrange
        val loginRequired = getString(Res.string.error_login_required)
        val retry = getString(Res.string.common_retry)
        openReservations()
        assertEquals(loginOnTop, stack)

        // Act
        navigator.goBack()
        waitForIdle()

        // Assert
        assertEquals(listOnTop, stack)
        onNodeWithText(loginRequired).assertIsDisplayed()

        // Act
        onNodeWithText(retry).performClick()
        waitForIdle()

        // Assert
        assertEquals(loginOnTop, stack)
    }
}
