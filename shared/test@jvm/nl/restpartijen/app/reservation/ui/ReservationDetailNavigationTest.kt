package nl.restpartijen.app.reservation.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.isHeading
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
import nl.restpartijen.app.core.network.ApiError
import nl.restpartijen.app.core.network.ApiResult
import nl.restpartijen.app.core.route.LoginRoute
import nl.restpartijen.app.core.route.ReservationDetailRoute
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
import shared.generated.resources.reservation_confirm
import shared.generated.resources.reservations_cancel
import shared.generated.resources.reservations_status_collected
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Navigation test of Reservation detail (US-11, #171): a card of My reservations opens it, and the list knows at once
 * what was confirmed there. The real screens and ViewModels on one fake repository, as in the app; the wiring is
 * repeated from AppNavigation.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class ReservationDetailNavigationTest {
    private val session = Session("test-token", Role.COLLECTOR, supplierId = null)
    private val sessionStore = FakeSessionStore(session)
    private val repository = FakeOwnReservationsRepository(
        sessionStore,
        listOf(
            ownReservation(id = 6, product = reservedProduct(name = "Brood")),
            ownReservation(id = 5, product = reservedProduct(name = "Goudse kaas")),
        ),
    )

    // Its own Koin, only for this composition: nothing is registered globally, so other tests do not notice it.
    private val koin = koinApplication {
        modules(
            module {
                viewModel { ReservationsViewModel(repository, sessionStore) }
                viewModel { (reservationId: Long) ->
                    ReservationDetailViewModel(repository, sessionStore, reservationId)
                }
            },
        )
    }

    // Stand in for the entries on the back stack, which keep the ViewModel of a screen while another lies on top.
    private class Owner : ViewModelStoreOwner {
        override val viewModelStore = ViewModelStore()
    }

    private val listOwner = Owner()
    private val detailOwner = Owner()

    // Snapshot lists, as in the app, so the composition follows them.
    private val backStacks: Map<TopLevelTab, MutableList<NavKey>> =
        TopLevelTab.entries.associateWith { mutableStateListOf(it.root) }
    private val navigator = TabNavigator(backStacks, mutableStateOf(TopLevelTab.RESERVATIONS))
    private val stack get() = backStacks.getValue(TopLevelTab.RESERVATIONS).toList()

    private val listOnTop = listOf<NavKey>(ReservationsRoute)
    private val detailOnTop = listOf<NavKey>(ReservationsRoute, ReservationDetailRoute(5))
    private val loginOnTop = listOf<NavKey>(ReservationsRoute, ReservationDetailRoute(5), LoginRoute)

    @BeforeTest
    fun setMainDispatcher() {
        // viewModelScope runs on Main, which a JVM test does not have.
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @AfterTest
    fun cleanUp() {
        listOwner.viewModelStore.clear()
        detailOwner.viewModelStore.clear()
        koin.close()
        Dispatchers.resetMain()
    }

    @Composable
    private fun CurrentScreen() {
        when (val route = navigator.currentRoute) {
            ReservationsRoute -> CompositionLocalProvider(LocalViewModelStoreOwner provides listOwner) {
                ReservationsScreen(
                    onLoginRequired = { navigator.navigate(LoginRoute) },
                    onReservationClick = { navigator.navigate(ReservationDetailRoute(it)) },
                )
            }

            is ReservationDetailRoute -> CompositionLocalProvider(LocalViewModelStoreOwner provides detailOwner) {
                ReservationDetailScreen(
                    reservationId = route.reservationId,
                    onLoginRequired = { navigator.navigate(LoginRoute) },
                )
            }

            // The login lies on top: like NavDisplay, nothing below it is in the composition.
            else -> Unit
        }
    }

    // The list, and then a tap on the second card. On the name, because the middle of a card can be its cancel button.
    private fun ComposeUiTest.openDetailFromTheList() {
        setContent { KoinIsolatedContext(koin) { CurrentScreen() } }
        waitForIdle()
        onNodeWithText("Goudse kaas", useUnmergedTree = true).performClick()
        waitForIdle()
    }

    private suspend fun ComposeUiTest.confirmThePickup() {
        val confirm = getString(Res.string.reservation_confirm)
        onNodeWithText(confirm).performClick()
        onNode(hasText(confirm) and hasClickAction() and hasAnyAncestor(isDialog())).performClick()
        waitForIdle()
    }

    @Test
    fun aCardOpensItsReservationAndBackReturnsToTheList() = runComposeUiTest {
        // Arrange
        val confirm = getString(Res.string.reservation_confirm)

        // Act
        openDetailFromTheList()

        // Assert
        assertEquals(detailOnTop, stack)
        onNodeWithText("Goudse kaas").assertIsDisplayed()
        onNodeWithText("Brood").assertDoesNotExist()
        onNodeWithText(confirm).assertIsDisplayed()

        // Act
        navigator.goBack()
        waitForIdle()

        // Assert
        assertEquals(listOnTop, stack)
        onNodeWithText("Brood").assertIsDisplayed()
        onNodeWithText(confirm).assertDoesNotExist()
    }

    // The connection is lost right after the confirm, so the list can only know it from the source that both screens
    // share.
    @Test
    fun theListShowsCollectedAfterConfirmingAlsoWithoutAConnection() = runComposeUiTest {
        // Arrange
        val collected = getString(Res.string.reservations_status_collected)
        val cancel = getString(Res.string.reservations_cancel)
        openDetailFromTheList()
        repeat(2) { repository.nextLoad { ApiResult.Failure(ApiError.Network) } }

        // Act
        confirmThePickup()

        // Assert
        assertEquals(listOf(5L), repository.confirmRequests)
        onNode(hasText(collected) and isHeading()).assertIsDisplayed()

        // Act
        navigator.goBack()
        waitForIdle()

        // Assert: one card is collected, and only the other one can still be cancelled.
        assertEquals(listOnTop, stack)
        onNodeWithText("Goudse kaas").assertIsDisplayed()
        onNodeWithText(collected).assertIsDisplayed()
        onNodeWithText(cancel).assertIsDisplayed()
    }

    // The plugin clears the session before the 401 reaches the ViewModel (A-30).
    @Test
    fun anExpiredTokenWhileConfirmingOpensTheLoginAndThenConfirms() = runComposeUiTest {
        // Arrange
        val collected = getString(Res.string.reservations_status_collected)
        openDetailFromTheList()
        repository.nextConfirm {
            sessionStore.clear()
            unauthorized
        }

        // Act
        confirmThePickup()

        // Assert
        assertEquals(loginOnTop, stack)
        assertEquals(listOf(5L), repository.confirmRequests)

        // Act: what the login screen does, save the session and then close itself.
        sessionStore.save(session)
        navigator.closeLogin()
        waitForIdle()

        // Assert: confirmed without asking again.
        assertEquals(detailOnTop, stack)
        assertEquals(listOf(5L, 5L), repository.confirmRequests)
        onNode(hasText(collected) and isHeading()).assertIsDisplayed()
    }
}
