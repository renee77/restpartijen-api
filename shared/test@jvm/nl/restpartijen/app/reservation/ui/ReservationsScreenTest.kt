package nl.restpartijen.app.reservation.ui

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import nl.restpartijen.app.core.model.Session
import nl.restpartijen.app.core.network.ApiError
import nl.restpartijen.app.core.network.ApiResult
import nl.restpartijen.app.core.session.FakeSessionStore
import nl.restpartijen.app.reservation.data.FakeOwnReservationsRepository
import nl.restpartijen.app.reservation.data.ownReservation
import nl.restpartijen.app.reservation.data.reservedProduct
import nl.restpartijen.core.Role
import org.jetbrains.compose.resources.getString
import org.koin.compose.KoinIsolatedContext
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.koinApplication
import org.koin.dsl.module
import shared.generated.resources.Res
import shared.generated.resources.error_network
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * UI test of [ReservationsScreen] itself (US-06, #170), with the real ViewModel and a fake repository: when it reports
 * a failed refresh. The login is tested in [ReservationsNavigationTest].
 */
@OptIn(ExperimentalCoroutinesApi::class)
class ReservationsScreenTest {
    private val sessionStore = FakeSessionStore(Session("test-token", Role.COLLECTOR, supplierId = null))
    private val repository = FakeOwnReservationsRepository(
        sessionStore,
        listOf(ownReservation(product = reservedProduct(name = "Goudse kaas"))),
    )

    // Its own Koin, only for this composition: nothing is registered globally, so other tests do not notice it.
    private val koin = koinApplication {
        modules(module { viewModel { ReservationsViewModel(repository, sessionStore) } })
    }

    // Stands in for the entry on the back stack, which keeps the ViewModel while the screen is away.
    private val owner = object : ViewModelStoreOwner {
        override val viewModelStore = ViewModelStore()
    }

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

    private fun ComposeUiTest.showScreen(isShown: () -> Boolean = { true }, onRefreshFailed: () -> Unit) {
        setContent {
            KoinIsolatedContext(koin) {
                CompositionLocalProvider(LocalViewModelStoreOwner provides owner) {
                    if (isShown()) ReservationsScreen(onLoginRequired = {}, onRefreshFailed = onRefreshFailed)
                }
            }
        }
        waitForIdle()
    }

    // Each time the user comes back without network: the old list stays, so the user must hear every time that it may be
    // out of date, but only once per visit.
    @Test
    fun everyFailedRefreshIsReportedOnce() = runComposeUiTest {
        // Arrange
        var reported = 0
        var isShown by mutableStateOf(true)
        showScreen(isShown = { isShown }, onRefreshFailed = { reported++ })
        onNodeWithText("Goudse kaas").assertIsDisplayed()
        assertEquals(0, reported)

        repeat(2) { visit ->
            // Act
            repository.nextLoad { ApiResult.Failure(ApiError.Network) }
            isShown = false
            waitForIdle()
            isShown = true
            waitForIdle()

            // Assert: the first load, and one for each time the screen came back.
            assertEquals(visit + 2, repository.loads)
            assertEquals(visit + 1, reported)
            onNodeWithText("Goudse kaas").assertIsDisplayed()
        }
    }

    // There is no list yet, so the screen itself shows the error.
    @Test
    fun aFirstLoadThatFailsIsNotReportedAsAFailedRefresh() = runComposeUiTest {
        // Arrange
        var reported = 0
        val message = getString(Res.string.error_network)
        repository.nextLoad { ApiResult.Failure(ApiError.Network) }

        // Act
        showScreen(onRefreshFailed = { reported++ })

        // Assert
        onNodeWithText(message).assertIsDisplayed()
        assertEquals(0, reported)
    }
}
