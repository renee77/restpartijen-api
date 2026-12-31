package nl.restpartijen.app.reservation.ui

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import nl.restpartijen.app.core.network.ApiError
import nl.restpartijen.app.core.ui.formatDistance
import nl.restpartijen.app.reservation.data.Coordinates
import nl.restpartijen.app.reservation.data.FakeLocationProvider
import nl.restpartijen.app.reservation.data.FakeSearchRepository
import nl.restpartijen.app.reservation.data.SearchFilter
import nl.restpartijen.app.reservation.data.foundProduct
import nl.restpartijen.app.reservation.data.north
import org.jetbrains.compose.resources.getString
import org.koin.compose.KoinIsolatedContext
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.koinApplication
import org.koin.dsl.module
import shared.generated.resources.Res
import shared.generated.resources.discover_distance
import shared.generated.resources.discover_location_why
import shared.generated.resources.discover_show_distance
import shared.generated.resources.error_network
import java.util.Locale
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * UI test of [DiscoverScreen] itself (US-04, #164), with the real ViewModel, a fake repository and a fake position. The
 * other tests draw [DiscoverContent] and call onShown() themselves, so only this one sees that the screen does it, and
 * that it asks for the position only with permission.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class DiscoverScreenTest {
    private val user = Coordinates(latitude = 52.09, longitude = 5.12)
    private val repository =
        FakeSearchRepository(listOf(foundProduct(name = "Goudse kaas", supplierLocation = user.north(2300.0))))
    private val locationProvider = FakeLocationProvider(user)

    // Its own Koin, only for this composition: nothing is registered globally, so other tests do not notice it.
    private val koin = koinApplication {
        modules(module { viewModel { DiscoverViewModel(repository, locationProvider) } })
    }

    // Stands in for the entry on the back stack, which keeps the ViewModel in the app.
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

    // The ViewModel does not search by itself (#230), so without onShown() the screen would stay on Loading.
    @Test
    fun showingTheScreenSearchesAndShowsTheProduct() = runComposeUiTest {
        // Act
        setContent {
            KoinIsolatedContext(koin) {
                CompositionLocalProvider(LocalViewModelStoreOwner provides owner) {
                    DiscoverScreen(onProductClick = {})
                }
            }
        }
        waitForIdle()

        // Assert
        assertEquals(listOf(SearchFilter()), repository.requested)
        onNodeWithText("Goudse kaas").assertIsDisplayed()
    }

    // permission and isShown are read inside the composition, so a test can change them while the screen is there.
    // Without its own lifecycleOwner, the screen gets the one of the test window, which stays resumed.
    private fun ComposeUiTest.showScreen(
        isShown: () -> Boolean = { true },
        lifecycleOwner: LifecycleOwner? = null,
        permission: () -> LocationPermission,
    ) = setContent {
        KoinIsolatedContext(koin) {
            CompositionLocalProvider(
                LocalViewModelStoreOwner provides owner,
                LocalLifecycleOwner provides (lifecycleOwner ?: LocalLifecycleOwner.current),
            ) {
                if (isShown()) DiscoverScreen(onProductClick = {}, locationPermission = permission())
            }
        }
    }

    // Stands in for the activity, so a test can leave the app and come back.
    private class FakeActivity : LifecycleOwner {
        // Unsafe: only skips the check that the caller is on the main thread, which a JVM test does not have.
        override val lifecycle = LifecycleRegistry.createUnsafe(this)
    }

    private fun ComposeUiTest.send(event: Lifecycle.Event, activity: FakeActivity) {
        runOnUiThread { activity.lifecycle.handleLifecycleEvent(event) }
        waitForIdle()
    }

    @Test
    fun withPermissionTheDistanceIsOnTheCard() = runComposeUiTest {
        // Arrange
        val languageTag = Locale.getDefault().toLanguageTag()
        val distance = getString(Res.string.discover_distance, formatDistance(2300.0, languageTag))

        // Act
        showScreen { LocationPermission(isGranted = true) }
        waitForIdle()

        // Assert
        assertEquals(1, locationProvider.requests)
        onNodeWithText(distance).assertIsDisplayed()
    }

    // The fake would give a position, so a distance on the card would mean that the screen ignored the refusal.
    @Test
    fun withoutPermissionThePositionIsNeverAskedFor() = runComposeUiTest {
        // Arrange
        val why = getString(Res.string.discover_location_why)

        // Act
        showScreen { LocationPermission(isGranted = false, notice = LocationNoticeKind.CAN_ASK_AGAIN) }
        waitForIdle()

        // Assert
        assertEquals(0, locationProvider.requests)
        onNodeWithText("Goudse kaas").assertIsDisplayed()
        onAllNodesWithText("km", substring = true).assertCountEquals(0)
        // The screen passes the notice on to its content.
        onNodeWithText(why).assertIsDisplayed()
    }

    // The question of Android at the start would close the fingerprint prompt (US-14), so it waits for a tap.
    @Test
    fun onlyATapOnShowDistanceAsksForThePermission() = runComposeUiTest {
        // Arrange
        var asked = 0
        val showDistance = getString(Res.string.discover_show_distance)
        showScreen {
            LocationPermission(
                isGranted = false,
                notice = LocationNoticeKind.NOT_ASKED_YET,
                onAsk = { asked++ },
            )
        }
        waitForIdle()
        assertEquals(0, asked)
        assertEquals(0, locationProvider.requests)

        // Act
        onNodeWithText(showDistance).performClick()
        waitForIdle()

        // Assert: a tap is not a permission yet, so there is still no request for the position.
        assertEquals(1, asked)
        assertEquals(0, locationProvider.requests)
    }

    // The question of Android is open while the list is already there; the answer must not need a new visit.
    @Test
    fun allowingTheLocationWhileTheScreenIsShownAsksForThePosition() = runComposeUiTest {
        // Arrange
        var isGranted by mutableStateOf(false)
        showScreen { LocationPermission(isGranted = isGranted) }
        waitForIdle()
        assertEquals(0, locationProvider.requests)

        // Act
        isGranted = true
        waitForIdle()

        // Assert: only the position is fetched, the list is not searched again.
        assertEquals(1, locationProvider.requests)
        assertEquals(listOf(SearchFilter()), repository.requested)
    }

    // Back from Product detail: the user may have moved.
    @Test
    fun showingTheScreenAgainAsksForThePositionAgain() = runComposeUiTest {
        // Arrange
        var isShown by mutableStateOf(true)
        showScreen(isShown = { isShown }) { LocationPermission(isGranted = true) }
        waitForIdle()

        // Act
        isShown = false
        waitForIdle()
        isShown = true
        waitForIdle()

        // Assert
        assertEquals(2, locationProvider.requests)
    }

    // The location of the phone is off. The user turns it on in the quick settings and comes back to the open screen.
    @Test
    fun comingBackToTheOpenAppFetchesThePositionAgain() = runComposeUiTest {
        // Arrange
        val languageTag = Locale.getDefault().toLanguageTag()
        val distance = getString(Res.string.discover_distance, formatDistance(2300.0, languageTag))
        val activity = FakeActivity()
        locationProvider.location = null
        send(Lifecycle.Event.ON_RESUME, activity)
        showScreen(lifecycleOwner = activity) { LocationPermission(isGranted = true) }
        waitForIdle()
        onNodeWithText("Goudse kaas").assertIsDisplayed()
        onAllNodesWithText("km", substring = true).assertCountEquals(0)

        // Act
        send(Lifecycle.Event.ON_PAUSE, activity)
        locationProvider.location = user
        assertEquals(1, locationProvider.requests, "Leaving the app must not ask for the position")
        send(Lifecycle.Event.ON_RESUME, activity)

        // Assert: only the position is fetched, the list is not searched again.
        assertEquals(2, locationProvider.requests)
        onNodeWithText(distance).assertIsDisplayed()
        assertEquals(listOf(SearchFilter()), repository.requested)
    }

    @Test
    fun comingBackWithoutPermissionNeverAsksForThePosition() = runComposeUiTest {
        // Arrange
        val activity = FakeActivity()
        send(Lifecycle.Event.ON_RESUME, activity)
        showScreen(lifecycleOwner = activity) { LocationPermission(isGranted = false) }
        waitForIdle()

        // Act
        send(Lifecycle.Event.ON_PAUSE, activity)
        send(Lifecycle.Event.ON_RESUME, activity)

        // Assert
        assertEquals(0, locationProvider.requests)
        onNodeWithText("Goudse kaas").assertIsDisplayed()
    }

    // Each time the user comes back without network: the old list stays, so the user must hear every time that it may be
    // out of date, but only once per visit.
    @Test
    fun everyFailedRefreshIsReportedOnce() = runComposeUiTest {
        // Arrange
        var reported = 0
        var isShown by mutableStateOf(true)
        showScreenWithReport(isShown = { isShown }, onRefreshFailed = { reported++ })
        onNodeWithText("Goudse kaas").assertIsDisplayed()
        assertEquals(0, reported)
        repository.error = ApiError.Network

        repeat(2) { visit ->
            // Act
            isShown = false
            waitForIdle()
            isShown = true
            waitForIdle()

            // Assert: the first search, and one for each time the screen came back.
            assertEquals(visit + 2, repository.requested.size)
            assertEquals(visit + 1, reported)
            onNodeWithText("Goudse kaas").assertIsDisplayed()
        }
    }

    // There is no list yet, so the screen itself shows the error.
    @Test
    fun aFirstSearchThatFailsIsNotReportedAsAFailedRefresh() = runComposeUiTest {
        // Arrange
        var reported = 0
        val message = getString(Res.string.error_network)
        repository.error = ApiError.Network

        // Act
        showScreenWithReport(onRefreshFailed = { reported++ })

        // Assert
        onNodeWithText(message).assertIsDisplayed()
        assertEquals(0, reported)
    }

    private fun ComposeUiTest.showScreenWithReport(isShown: () -> Boolean = { true }, onRefreshFailed: () -> Unit) {
        setContent {
            KoinIsolatedContext(koin) {
                CompositionLocalProvider(LocalViewModelStoreOwner provides owner) {
                    if (isShown()) DiscoverScreen(onProductClick = {}, onRefreshFailed = onRefreshFailed)
                }
            }
        }
        waitForIdle()
    }
}
