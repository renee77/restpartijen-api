package nl.restpartijen.app.reservation.ui

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasProgressBarRangeInfo
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import nl.restpartijen.app.core.error.ErrorMessage
import nl.restpartijen.app.core.ui.formatDistance
import nl.restpartijen.app.core.ui.formatPrice
import nl.restpartijen.app.reservation.data.Coordinates
import nl.restpartijen.app.reservation.data.FakeLocationProvider
import nl.restpartijen.app.reservation.data.FakeSearchRepository
import nl.restpartijen.app.reservation.data.SearchFilter
import nl.restpartijen.app.reservation.data.foundProduct
import nl.restpartijen.app.reservation.data.north
import nl.restpartijen.core.ProductCategory
import org.jetbrains.compose.resources.getString
import org.koin.compose.KoinIsolatedContext
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.koinApplication
import org.koin.dsl.module
import shared.generated.resources.Res
import shared.generated.resources.category_ambient
import shared.generated.resources.category_fresh
import shared.generated.resources.category_frozen
import shared.generated.resources.common_retry
import shared.generated.resources.discover_category_all
import shared.generated.resources.discover_distance
import shared.generated.resources.discover_empty
import shared.generated.resources.discover_location_why
import shared.generated.resources.discover_max_price
import shared.generated.resources.discover_min_shelf_life
import shared.generated.resources.discover_show_distance
import shared.generated.resources.discover_show_list
import shared.generated.resources.discover_show_map
import shared.generated.resources.error_network
import shared.generated.resources.permission_not_now
import java.util.Locale
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/**
 * UI tests of the map view of Discover (US-04, #164), always with [FakeSupplierMap]: they check everything around the
 * map and what the map gets. The first part draws [DiscoverContent] with one state. The last part draws
 * [DiscoverScreen] with the real ViewModel.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class DiscoverMapTest {
    private val languageTag = Locale.getDefault().toLanguageTag()

    private val user = Coordinates(latitude = 52.09, longitude = 5.12)
    private val bakeryPlace = user.north(2300.0)

    // The bakery has two products, the freezer has one.
    private val bread = foundProduct(
        id = 11,
        name = "Brood",
        supplierId = 7,
        supplierName = "Bakkerij Jansen",
        currentPriceCents = 249,
        supplierLocation = bakeryPlace,
    )
    private val cake = bread.copy(id = 12, name = "Appeltaart", currentPriceCents = 419)
    private val peas = foundProduct(
        id = 13,
        name = "Doperwten",
        category = ProductCategory.FROZEN,
        supplierId = 8,
        supplierName = "De Vriezer",
        supplierLocation = user.north(12_000.0),
    )
    private val products = listOf(bread, peas, cake)
    private val bakery = SupplierMarker(7, "Bakkerij Jansen", bakeryPlace, listOf(bread, cake))
    private val freezer = SupplierMarker(8, "De Vriezer", peas.supplierLocation, listOf(peas))

    private val map = FakeSupplierMap()

    private val repository = FakeSearchRepository(products)
    private val locationProvider = FakeLocationProvider(user)

    // Its own Koin and ViewModel owner, like in DiscoverScreenTest.
    private val koin = koinApplication {
        modules(module { viewModel { DiscoverViewModel(repository, locationProvider) } })
    }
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

    // uiState is read inside the composition, so a test can change it while the map is there.
    private fun ComposeUiTest.showContent(
        locationPermission: LocationPermission = LocationPermission(isGranted = false),
        onFilterChange: (SearchFilter) -> Unit = {},
        onRetry: () -> Unit = {},
        onProductClick: (Long) -> Unit = {},
        onViewChange: (Boolean) -> Unit = {},
        onSupplierSelect: (Long?) -> Unit = {},
        uiState: () -> DiscoverUiState,
    ) = setContent {
        DiscoverContent(
            uiState = uiState(),
            onFilterChange = onFilterChange,
            onRetry = onRetry,
            onProductClick = onProductClick,
            locationPermission = locationPermission,
            onViewChange = onViewChange,
            onSupplierSelect = onSupplierSelect,
            map = map.content,
        )
    }

    private fun mapState(results: SearchResults = SearchResults.Found(products)) =
        DiscoverUiState(results = results, showMap = true)

    // By what a screen reader says: the name can be the text of the button or the description of its icon.
    private fun ComposeUiTest.button(name: String): SemanticsNodeInteraction =
        onNode((hasText(name) or hasContentDescription(name)) and hasClickAction())

    private fun ComposeUiTest.marker(supplierName: String): SemanticsNodeInteraction =
        onNodeWithText(markerText(supplierName))

    // The name above the products in the panel. A product card has the name too, but a card can be tapped.
    private fun ComposeUiTest.panelTitle(supplierName: String): SemanticsNodeInteraction =
        onNode(hasText(supplierName) and !hasClickAction())

    private fun ComposeUiTest.card(productName: String): SemanticsNodeInteraction =
        onNode(hasText(productName) and hasClickAction())

    private fun assertMapWasNeverRebuilt() = assertEquals(1 to 0, map.created to map.removed)

    // --- Switching between the list and the map ---

    // The map contacts the tile server, so it must not be there before the user chooses it.
    @Test
    fun theListHasAButtonToTheMapAndDoesNotLoadTheMap() = runComposeUiTest {
        // Arrange
        val changes = mutableListOf<Boolean>()
        val showMap = getString(Res.string.discover_show_map)
        val showList = getString(Res.string.discover_show_list)
        showContent(onViewChange = { changes += it }) { DiscoverUiState(results = SearchResults.Found(products)) }
        card("Brood").assertIsDisplayed()
        button(showList).assertDoesNotExist()

        // Act
        button(showMap).performClick()

        // Assert
        assertEquals(listOf(true), changes)
        assertEquals(0, map.created)
    }

    @Test
    fun theMapHasAButtonToTheListAndShowsNoCards() = runComposeUiTest {
        // Arrange
        val changes = mutableListOf<Boolean>()
        val showMap = getString(Res.string.discover_show_map)
        val showList = getString(Res.string.discover_show_list)
        showContent(onViewChange = { changes += it }) { mapState() }
        marker("Bakkerij Jansen").assertIsDisplayed()
        card("Brood").assertDoesNotExist()
        button(showMap).assertDoesNotExist()

        // Act
        button(showList).performClick()

        // Assert
        assertEquals(listOf(false), changes)
    }

    // --- What the map gets ---

    @Test
    fun theMapGetsOneMarkerPerSupplier() = runComposeUiTest {
        // Act
        showContent { mapState() }
        waitForIdle()

        // Assert
        assertEquals(listOf(bakery, freezer), map.markers)
    }

    @Test
    fun theMapGetsTheOwnPositionOnlyWhenItIsKnown() = runComposeUiTest {
        // Arrange
        var userLocation by mutableStateOf<Coordinates?>(null)
        showContent { mapState().copy(userLocation = userLocation) }
        waitForIdle()
        assertNull(map.userLocation)
        assertEquals(listOf(bakery, freezer), map.markers)

        // Act
        userLocation = user
        waitForIdle()

        // Assert
        assertEquals(user, map.userLocation)
    }

    // --- A tap on a marker ---

    @Test
    fun aMarkerWithOneProductOpensThatProductDirectly() = runComposeUiTest {
        // Arrange
        val opened = mutableListOf<Long>()
        val selected = mutableListOf<Long?>()
        showContent(onProductClick = { opened += it }, onSupplierSelect = { selected += it }) { mapState() }

        // Act
        marker("De Vriezer").performClick()

        // Assert
        assertEquals(listOf(13L), opened)
        assertEquals(emptyList(), selected)
    }

    @Test
    fun aMarkerWithSeveralProductsSelectsTheSupplier() = runComposeUiTest {
        // Arrange
        val opened = mutableListOf<Long>()
        val selected = mutableListOf<Long?>()
        showContent(onProductClick = { opened += it }, onSupplierSelect = { selected += it }) { mapState() }

        // Act
        marker("Bakkerij Jansen").performClick()

        // Assert
        assertEquals(listOf<Long?>(7), selected)
        assertEquals(emptyList(), opened)
    }

    // The panel has the same cards as the list, so also the price and the distance.
    @Test
    fun thePanelShowsTheProductsOfTheSelectedSupplier() = runComposeUiTest {
        // Arrange
        val opened = mutableListOf<Long>()
        val distance = getString(Res.string.discover_distance, formatDistance(2300.0, languageTag))

        // Act
        showContent(onProductClick = { opened += it }) {
            mapState().copy(userLocation = user, selectedSupplierId = 7)
        }
        waitForIdle()

        // Assert
        panelTitle("Bakkerij Jansen").assertIsDisplayed()
        mapOf("Brood" to 249L, "Appeltaart" to 419L).forEach { (name, cents) ->
            card(name).assertIsDisplayed()
                .assert(hasText(formatPrice(cents, languageTag)))
                .assert(hasText(distance))
        }
        card("Doperwten").assertDoesNotExist()

        card("Appeltaart").performClick()
        assertEquals(listOf(12L), opened)
    }

    @Test
    fun thePanelShowsOnlyOnTheMapWithASelectedSupplier() = runComposeUiTest {
        // Arrange: the freezer (8) is not in the result of the last state.
        val withoutPanel = listOf(
            mapState(),
            mapState().copy(showMap = false, selectedSupplierId = 7),
            mapState(SearchResults.Found(listOf(bread, cake))).copy(selectedSupplierId = 8),
        )
        var uiState by mutableStateOf(mapState())
        showContent { uiState }

        withoutPanel.forEach {
            // Act
            uiState = it
            waitForIdle()

            // Assert
            panelTitle("Bakkerij Jansen").assertDoesNotExist()
            panelTitle("De Vriezer").assertDoesNotExist()
        }
    }

    // Through the action a screen reader uses: unlike the texts of Material, it is the same in every language.
    @Test
    fun closingThePanelSelectsNoSupplierAndOpensNothing() = runComposeUiTest {
        // Arrange
        val opened = mutableListOf<Long>()
        val selected = mutableListOf<Long?>()
        showContent(onProductClick = { opened += it }, onSupplierSelect = { selected += it }) {
            mapState().copy(selectedSupplierId = 7)
        }
        waitForIdle()
        panelTitle("Bakkerij Jansen").assertIsDisplayed()
        assertEquals(emptyList(), selected)

        // Act
        onNode(SemanticsMatcher.keyIsDefined(SemanticsActions.Dismiss))
            .performSemanticsAction(SemanticsActions.Dismiss)
        waitForIdle()

        // Assert
        assertEquals(listOf<Long?>(null), selected)
        assertEquals(emptyList(), opened)
    }

    // --- Messages over the map ---

    // Loading the real map takes seconds and moves it back to its start, so a message must not replace it.
    @Test
    fun loadingEmptyAndErrorsShowWhileTheMapStays() = runComposeUiTest {
        // Arrange
        var retries = 0
        val empty = getString(Res.string.discover_empty)
        val networkError = getString(Res.string.error_network)
        val retry = getString(Res.string.common_retry)
        val spinner = hasProgressBarRangeInfo(ProgressBarRangeInfo.Indeterminate)
        var uiState by mutableStateOf(mapState())
        showContent(onRetry = { retries++ }) { uiState }
        waitForIdle()
        onNode(spinner).assertDoesNotExist()
        onNodeWithText(empty).assertDoesNotExist()

        // Act and assert: loading
        uiState = mapState(SearchResults.Loading)
        waitForIdle()
        onNode(spinner).assertIsDisplayed()

        // Act and assert: nothing found
        uiState = mapState(SearchResults.Found(emptyList()))
        waitForIdle()
        onNode(spinner).assertDoesNotExist()
        onNodeWithText(empty).assertIsDisplayed()

        // Act and assert: an error. The tap only arrives when the message is on top of the map.
        uiState = mapState(SearchResults.Error(ErrorMessage(Res.string.error_network), canRetry = true))
        waitForIdle()
        onNodeWithText(empty).assertDoesNotExist()
        onNodeWithText(networkError).assertIsDisplayed()
        onNodeWithText(retry).performClick()
        assertEquals(1, retries)

        assertMapWasNeverRebuilt()
    }

    @Test
    fun theLocationCardShowsOverTheMap() = runComposeUiTest {
        // Arrange
        var asked = 0
        var notNow = 0
        val why = getString(Res.string.discover_location_why)
        val permission = LocationPermission(
            isGranted = false,
            notice = LocationNoticeKind.NOT_ASKED_YET,
            onAsk = { asked++ },
            onNotNow = { notNow++ },
        )
        showContent(locationPermission = permission) { mapState() }
        onNodeWithText(why).assertIsDisplayed()

        // Act
        onNodeWithText(getString(Res.string.discover_show_distance)).performClick()
        onNodeWithText(getString(Res.string.permission_not_now)).performClick()

        // Assert
        assertEquals(1 to 1, asked to notNow)
        assertMapWasNeverRebuilt()
    }

    // The filters are in a row that can scroll sideways, so not all of them have to be visible at once.
    @Test
    fun theFiltersWorkOnTheMap() = runComposeUiTest {
        // Arrange
        val changes = mutableListOf<SearchFilter>()
        val current = SearchFilter(minShelfLifeHours = 24)
        val frozen = getString(Res.string.category_frozen)
        val controls = listOf(
            getString(Res.string.discover_category_all),
            getString(Res.string.category_fresh),
            frozen,
            getString(Res.string.category_ambient),
            getString(Res.string.discover_max_price),
        )
        showContent(onFilterChange = { changes += it }) { mapState().copy(filter = current) }
        controls.forEach { button(it).assertExists() }

        // Act
        button(frozen).performClick()

        // Assert
        assertEquals(listOf(current.copy(category = ProductCategory.FROZEN)), changes)
    }

    // --- The whole screen, with the real ViewModel ---

    private fun ComposeUiTest.showScreen(isLocationGranted: Boolean = false, onProductClick: (Long) -> Unit = {}) {
        setContent {
            KoinIsolatedContext(koin) {
                CompositionLocalProvider(LocalViewModelStoreOwner provides owner) {
                    DiscoverScreen(
                        onProductClick = onProductClick,
                        locationPermission = LocationPermission(isGranted = isLocationGranted),
                        map = map.content,
                    )
                }
            }
        }
        waitForIdle()
    }

    @Test
    fun fromTheListThroughTheMapToAProduct() = runComposeUiTest {
        // Arrange
        val opened = mutableListOf<Long>()
        showScreen(onProductClick = { opened += it })
        assertEquals(0, map.created)

        // Act
        button(getString(Res.string.discover_show_map)).performClick()
        waitForIdle()
        marker("Bakkerij Jansen").performClick()
        waitForIdle()
        panelTitle("Bakkerij Jansen").assertIsDisplayed()
        card("Brood").performClick()

        // Assert
        assertEquals(listOf(11L), opened)
    }

    @Test
    fun theButtonsGoToTheMapAndBackToTheList() = runComposeUiTest {
        // Arrange
        showScreen()

        // Act and assert
        button(getString(Res.string.discover_show_map)).performClick()
        waitForIdle()
        marker("De Vriezer").assertIsDisplayed()

        button(getString(Res.string.discover_show_list)).performClick()
        waitForIdle()
        marker("De Vriezer").assertDoesNotExist()
        card("Brood").assertIsDisplayed()
        // Both views show the same search.
        assertEquals(listOf(SearchFilter()), repository.requested)
    }

    @Test
    fun theMapStaysWhileANewFilterLoads() = runComposeUiTest {
        // Arrange
        val frozen = SearchFilter(category = ProductCategory.FROZEN)
        val spinner = hasProgressBarRangeInfo(ProgressBarRangeInfo.Indeterminate)
        showScreen()
        button(getString(Res.string.discover_show_map)).performClick()
        waitForIdle()
        repository.hold(frozen)

        // Act
        button(getString(Res.string.category_frozen)).performClick()
        waitForIdle()

        // Assert
        onNode(spinner).assertIsDisplayed()
        button(getString(Res.string.discover_min_shelf_life)).assertExists()
        assertMapWasNeverRebuilt()

        repository.release(frozen)
        waitForIdle()

        onNode(spinner).assertDoesNotExist()
        assertEquals(listOf(freezer), map.markers)
        assertMapWasNeverRebuilt()
    }

    // The fake would give a position, so a dot on the map would mean that the screen ignored the refusal.
    @Test
    fun withoutPermissionTheMapGetsNoOwnPosition() = runComposeUiTest {
        // Arrange
        showScreen(isLocationGranted = false)

        // Act
        button(getString(Res.string.discover_show_map)).performClick()
        waitForIdle()

        // Assert
        assertEquals(listOf(bakery, freezer), map.markers)
        assertNull(map.userLocation)
        assertEquals(0, locationProvider.requests)
    }

    @Test
    fun withPermissionTheMapGetsTheOwnPosition() = runComposeUiTest {
        // Arrange
        showScreen(isLocationGranted = true)

        // Act
        button(getString(Res.string.discover_show_map)).performClick()
        waitForIdle()

        // Assert
        assertEquals(user, map.userLocation)
    }
}
