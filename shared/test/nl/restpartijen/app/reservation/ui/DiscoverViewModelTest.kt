package nl.restpartijen.app.reservation.ui

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import nl.restpartijen.app.core.error.ErrorMessage
import nl.restpartijen.app.core.error.assertErrorMessage
import nl.restpartijen.app.core.network.ApiError
import nl.restpartijen.app.reservation.data.Coordinates
import nl.restpartijen.app.reservation.data.FakeLocationProvider
import nl.restpartijen.app.reservation.data.FakeSearchRepository
import nl.restpartijen.app.reservation.data.SearchFilter
import nl.restpartijen.app.reservation.data.foundProduct
import nl.restpartijen.core.ProductCategory
import shared.generated.resources.Res
import shared.generated.resources.error_network
import shared.generated.resources.error_server
import shared.generated.resources.error_unexpected
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull

// The ViewModel test of Discover (US-04, #164), with a fake repository that filters like the server and a fake position.
// It checks when the ViewModel searches, with which filter, when it asks for the position, and which state the screen
// gets for each answer.
@OptIn(ExperimentalCoroutinesApi::class)
class DiscoverViewModelTest {
    private val cheese = foundProduct(id = 1, name = "Goudse kaas", category = ProductCategory.FRESH)
    private val peas = foundProduct(id = 2, name = "Doperwten", category = ProductCategory.FROZEN)
    private val repository = FakeSearchRepository(listOf(cheese, peas))

    private val utrecht = Coordinates(latitude = 52.0907, longitude = 5.1214)
    private val amsterdam = Coordinates(latitude = 52.3731, longitude = 4.8922)
    private val locationProvider = FakeLocationProvider(utrecht)

    private val noFilter = SearchFilter()
    private val fresh = SearchFilter(category = ProductCategory.FRESH)
    private val frozen = SearchFilter(category = ProductCategory.FROZEN)

    @BeforeTest
    fun setMainDispatcher() {
        // Unconfined: a launched coroutine runs straight away, so the state is final after each call.
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @AfterTest
    fun resetMainDispatcher() {
        Dispatchers.resetMain()
    }

    // An empty collector stands in for the screen that watches uiState; it stops when the test ends.
    private fun TestScope.watchedViewModel(): DiscoverViewModel {
        val viewModel = DiscoverViewModel(repository, locationProvider)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
        return viewModel
    }

    private fun assertError(expected: ErrorMessage, canRetry: Boolean, actual: SearchResults) {
        val error = assertIs<SearchResults.Error>(actual)
        assertErrorMessage(expected, error.message)
        assertEquals(canRetry, error.canRetry)
    }

    // #230: nothing starts in init; the first search waits until the screen is shown.
    @Test
    fun doesNotSearchBeforeTheScreenIsShown() = runTest {
        val viewModel = watchedViewModel()

        assertEquals(emptyList(), repository.requested)
        assertEquals(DiscoverUiState(SearchFilter(), SearchResults.Loading), viewModel.uiState.value)
    }

    @Test
    fun showsAllProductsWhenTheScreenIsShown() = runTest {
        val viewModel = watchedViewModel()

        viewModel.onShown()

        assertEquals(listOf(noFilter), repository.requested)
        assertEquals(DiscoverUiState(noFilter, SearchResults.Found(listOf(cheese, peas))), viewModel.uiState.value)
    }

    @Test
    fun showsLoadingDuringTheFirstSearch() = runTest {
        repository.hold(noFilter)
        val viewModel = watchedViewModel()

        viewModel.onShown()

        assertEquals(SearchResults.Loading, viewModel.uiState.value.results)

        repository.release(noFilter)

        assertEquals(SearchResults.Found(listOf(cheese, peas)), viewModel.uiState.value.results)
    }

    // The server filters, so the whole filter goes to the repository.
    @Test
    fun searchesWithTheNewFilterAfterAChange() = runTest {
        val filter = SearchFilter(category = ProductCategory.FROZEN, maxPriceCents = 500, minShelfLifeHours = 1)
        val viewModel = watchedViewModel()
        viewModel.onShown()

        viewModel.changeFilter(filter)

        assertEquals(listOf(noFilter, filter), repository.requested)
        assertEquals(DiscoverUiState(filter, SearchResults.Found(listOf(peas))), viewModel.uiState.value)
    }

    // The old list does not match the new filter, so it goes at once.
    @Test
    fun showsLoadingWithTheNewFilterAfterAChange() = runTest {
        val viewModel = watchedViewModel()
        viewModel.onShown()
        repository.hold(frozen)

        viewModel.changeFilter(frozen)

        assertEquals(DiscoverUiState(frozen, SearchResults.Loading), viewModel.uiState.value)
        // Lets the waiting search finish, so no coroutine stays open after the test.
        repository.release(frozen)
    }

    // A tap on the chip that is already on: the list fits that filter, so it stays and nothing is searched. The search
    // is held, because otherwise a short Loading would be over before the test can see it.
    @Test
    fun keepsTheListWhenTheSameFilterIsChosenAgain() = runTest {
        val viewModel = watchedViewModel()
        viewModel.onShown()
        viewModel.changeFilter(frozen)
        repository.hold(frozen)

        viewModel.changeFilter(SearchFilter(category = ProductCategory.FROZEN))

        assertEquals(DiscoverUiState(frozen, SearchResults.Found(listOf(peas))), viewModel.uiState.value)
        assertEquals(listOf(noFilter, frozen), repository.requested)
    }

    // Two quick filter changes: the search of the first one stops, and its late answer never replaces the newer list.
    @Test
    fun aSlowAnswerToAnOlderFilterIsIgnored() = runTest {
        val viewModel = watchedViewModel()
        viewModel.onShown()
        repository.hold(fresh)
        viewModel.changeFilter(fresh)

        viewModel.changeFilter(frozen)
        repository.release(fresh)

        assertEquals(listOf(fresh), repository.cancelled)
        assertEquals(DiscoverUiState(frozen, SearchResults.Found(listOf(peas))), viewModel.uiState.value)
    }

    // The same for the search that onShown() started.
    @Test
    fun aFilterChangeCancelsARunningRefresh() = runTest {
        val viewModel = watchedViewModel()
        viewModel.onShown()
        repository.hold(noFilter)
        viewModel.onShown()

        viewModel.changeFilter(frozen)
        repository.release(noFilter)

        assertEquals(listOf(noFilter), repository.cancelled)
        assertEquals(DiscoverUiState(frozen, SearchResults.Found(listOf(peas))), viewModel.uiState.value)
    }

    // Nothing found is no error: the screen has its own text for it.
    @Test
    fun showsAnEmptyListWhenNothingIsFound() = runTest {
        val viewModel = watchedViewModel()
        viewModel.onShown()

        viewModel.changeFilter(SearchFilter(category = ProductCategory.AMBIENT))

        assertEquals(SearchResults.Found(emptyList()), viewModel.uiState.value.results)
    }

    // #191, no network: an error with "Opnieuw", and load() behind that button gives the list once the network is back.
    @Test
    fun showsTheListAfterTryingAgainWithoutNetwork() = runTest {
        repository.error = ApiError.Network
        val viewModel = watchedViewModel()
        viewModel.onShown()
        assertError(ErrorMessage(Res.string.error_network), canRetry = true, actual = viewModel.uiState.value.results)

        repository.error = null
        viewModel.load()

        assertEquals(SearchResults.Found(listOf(cheese, peas)), viewModel.uiState.value.results)
    }

    // FTD §5.8: loading is visible, so the old error goes at once. The filter of the user stays.
    @Test
    fun showsLoadingWhileTryingAgainWithTheSameFilter() = runTest {
        val viewModel = watchedViewModel()
        viewModel.onShown()
        repository.error = ApiError.Network
        viewModel.changeFilter(frozen)
        repository.error = null
        repository.hold(frozen)

        viewModel.load()

        assertEquals(DiscoverUiState(frozen, SearchResults.Loading), viewModel.uiState.value)

        repository.release(frozen)

        assertEquals(listOf(noFilter, frozen, frozen), repository.requested)
        assertEquals(DiscoverUiState(frozen, SearchResults.Found(listOf(peas))), viewModel.uiState.value)
    }

    // The error is about the new filter; the list of the old filter must not stay on screen as if it matched.
    @Test
    fun showsTheErrorWhenAFilterChangeFails() = runTest {
        val viewModel = watchedViewModel()
        viewModel.onShown()
        repository.error = ApiError.Http(500, "Internal error")

        viewModel.changeFilter(frozen)

        assertEquals(frozen, viewModel.uiState.value.filter)
        assertError(ErrorMessage(Res.string.error_server), canRetry = true, actual = viewModel.uiState.value.results)
    }

    // FTD §11.2: only a network error and a 5xx can pass by themselves. A 400 gives the same answer again.
    @Test
    fun offersNoRetryAfterABadRequest() = runTest {
        repository.error = ApiError.Http(400, "Bad request")
        val viewModel = watchedViewModel()

        viewModel.onShown()

        assertError(
            ErrorMessage(Res.string.error_unexpected),
            canRetry = false,
            actual = viewModel.uiState.value.results,
        )
    }

    // Back from Product detail: a product that was just reserved is gone. The old list stays visible meanwhile.
    @Test
    fun refreshesTheListWhenTheScreenIsShownAgain() = runTest {
        val viewModel = watchedViewModel()
        viewModel.onShown()
        repository.products = listOf(peas)
        repository.hold(noFilter)

        viewModel.onShown()

        assertEquals(SearchResults.Found(listOf(cheese, peas)), viewModel.uiState.value.results)

        repository.release(noFilter)

        assertEquals(SearchResults.Found(listOf(peas)), viewModel.uiState.value.results)
    }

    @Test
    fun refreshesWithTheChosenFilter() = runTest {
        val viewModel = watchedViewModel()
        viewModel.onShown()
        viewModel.changeFilter(frozen)

        viewModel.onShown()

        assertEquals(listOf(noFilter, frozen, frozen), repository.requested)
        assertEquals(DiscoverUiState(frozen, SearchResults.Found(listOf(peas))), viewModel.uiState.value)
    }

    // A rotation without network calls onShown() again; the user keeps the list.
    @Test
    fun keepsTheListWhenARefreshFails() = runTest {
        val viewModel = watchedViewModel()
        viewModel.onShown()
        repository.error = ApiError.Network

        viewModel.onShown()

        assertEquals(listOf(noFilter, noFilter), repository.requested)
        assertEquals(SearchResults.Found(listOf(cheese, peas)), viewModel.uiState.value.results)
    }

    // A rotation while a new filter is still loading: there is no list to keep, so a failure must show the error.
    // Otherwise the screen would stay on Loading.
    @Test
    fun showsTheErrorWhenShownAgainDuringAFilterChangeThatFails() = runTest {
        val viewModel = watchedViewModel()
        viewModel.onShown()
        repository.hold(frozen)
        viewModel.changeFilter(frozen)
        repository.error = ApiError.Network

        viewModel.onShown()
        repository.release(frozen)

        assertError(ErrorMessage(Res.string.error_network), canRetry = true, actual = viewModel.uiState.value.results)
    }

    @Test
    fun showsTheListWhenShownAgainAfterAnError() = runTest {
        repository.error = ApiError.Network
        val viewModel = watchedViewModel()
        viewModel.onShown()
        repository.error = null

        viewModel.onShown()

        assertEquals(SearchResults.Found(listOf(cheese, peas)), viewModel.uiState.value.results)
    }

    // --- A failed refresh ---
    // The old list stays, so without refreshFailed nothing would tell the user that it may be out of date.

    @Test
    fun aFailedRefreshIsReportedAndKeepsTheList() = runTest {
        val list = SearchResults.Found(listOf(cheese, peas))
        val viewModel = watchedViewModel()
        viewModel.onShown()
        assertEquals(DiscoverUiState(results = list, refreshFailed = false), viewModel.uiState.value)
        repository.error = ApiError.Network

        viewModel.onShown()

        assertEquals(DiscoverUiState(results = list, refreshFailed = true), viewModel.uiState.value)

        // The screen has told the user.
        viewModel.refreshFailureShown()

        assertEquals(DiscoverUiState(results = list, refreshFailed = false), viewModel.uiState.value)
    }

    @Test
    fun everyFailedRefreshIsReported() = runTest {
        val viewModel = watchedViewModel()
        viewModel.onShown()
        repository.error = ApiError.Network
        viewModel.load()
        assertEquals(true, viewModel.uiState.value.refreshFailed)
        viewModel.refreshFailureShown()

        viewModel.load()

        assertEquals(true, viewModel.uiState.value.refreshFailed)
        assertEquals(SearchResults.Found(listOf(cheese, peas)), viewModel.uiState.value.results)
    }

    // The old failure says nothing about the new search. Not reported by the screen yet, so only the load can reset it.
    @Test
    fun aNewLoadForgetsTheOldFailureAtOnce() = runTest {
        val viewModel = watchedViewModel()
        viewModel.onShown()
        repository.error = ApiError.Network
        viewModel.load()
        assertEquals(true, viewModel.uiState.value.refreshFailed)
        repository.error = null
        repository.hold(noFilter)

        viewModel.load()

        assertEquals(false, viewModel.uiState.value.refreshFailed)

        repository.release(noFilter)

        val list = SearchResults.Found(listOf(cheese, peas))
        assertEquals(DiscoverUiState(results = list, refreshFailed = false), viewModel.uiState.value)
    }

    // Without a list the error itself is on the screen, so a second message is not needed. Also not for "Opnieuw".
    @Test
    fun aFailureWithoutAListIsOnlyAnError() = runTest {
        repository.error = ApiError.Network
        val viewModel = watchedViewModel()

        viewModel.onShown()

        assertError(ErrorMessage(Res.string.error_network), canRetry = true, actual = viewModel.uiState.value.results)
        assertEquals(false, viewModel.uiState.value.refreshFailed)

        viewModel.load()

        assertError(ErrorMessage(Res.string.error_network), canRetry = true, actual = viewModel.uiState.value.results)
        assertEquals(false, viewModel.uiState.value.refreshFailed)
    }

    // The old list does not fit the new filter, so this is not a refresh. An earlier failure must not stay either.
    @Test
    fun aNewFilterThatFailsIsOnlyAnError() = runTest {
        val viewModel = watchedViewModel()
        viewModel.onShown()
        repository.error = ApiError.Network
        viewModel.load()
        assertEquals(true, viewModel.uiState.value.refreshFailed)

        viewModel.changeFilter(frozen)

        assertError(ErrorMessage(Res.string.error_network), canRetry = true, actual = viewModel.uiState.value.results)
        assertEquals(false, viewModel.uiState.value.refreshFailed)
    }

    // --- The position of the user ---

    // Only the screen knows the permission, so the ViewModel must not ask for the position by itself.
    @Test
    fun showingTheScreenDoesNotAskForThePosition() = runTest {
        val viewModel = watchedViewModel()

        viewModel.onShown()

        assertEquals(0, locationProvider.requests)
        assertNull(viewModel.uiState.value.userLocation)
    }

    @Test
    fun givesThePositionWhenTheLocationIsAllowed() = runTest {
        val viewModel = watchedViewModel()
        viewModel.onShown()

        viewModel.onLocationAllowed()

        assertEquals(1, locationProvider.requests)
        val expected = DiscoverUiState(noFilter, SearchResults.Found(listOf(cheese, peas)), utrecht)
        assertEquals(expected, viewModel.uiState.value)
    }

    // #191, no location: the permission is there, but the phone has no position (GPS off). The list works as usual.
    @Test
    fun showsTheListWithoutAPosition() = runTest {
        locationProvider.location = null
        val viewModel = watchedViewModel()

        viewModel.onLocationAllowed()
        viewModel.onShown()

        assertEquals(1, locationProvider.requests)
        val expected = DiscoverUiState(noFilter, SearchResults.Found(listOf(cheese, peas)), userLocation = null)
        assertEquals(expected, viewModel.uiState.value)
    }

    // A first position can take seconds. The question comes before the search here, so waiting for it would show.
    @Test
    fun aSlowPositionDoesNotHoldUpTheList() = runTest {
        locationProvider.hold()
        val viewModel = watchedViewModel()

        viewModel.onLocationAllowed()
        viewModel.onShown()

        val list = SearchResults.Found(listOf(cheese, peas))
        assertEquals(DiscoverUiState(noFilter, list, userLocation = null), viewModel.uiState.value)

        locationProvider.release()

        assertEquals(DiscoverUiState(noFilter, list, utrecht), viewModel.uiState.value)
    }

    // The other way around: the position is first, and the list that comes later must not remove it.
    @Test
    fun aSlowListKeepsThePosition() = runTest {
        repository.hold(noFilter)
        val viewModel = watchedViewModel()
        viewModel.onShown()

        viewModel.onLocationAllowed()

        assertEquals(DiscoverUiState(noFilter, SearchResults.Loading, utrecht), viewModel.uiState.value)

        repository.release(noFilter)

        val expected = DiscoverUiState(noFilter, SearchResults.Found(listOf(cheese, peas)), utrecht)
        assertEquals(expected, viewModel.uiState.value)
    }

    // The user did not move by choosing a filter: the distances are there at once, without a new request.
    @Test
    fun aFilterChangeKeepsThePosition() = runTest {
        val viewModel = watchedViewModel()
        viewModel.onShown()
        viewModel.onLocationAllowed()
        repository.hold(frozen)

        viewModel.changeFilter(frozen)

        assertEquals(DiscoverUiState(frozen, SearchResults.Loading, utrecht), viewModel.uiState.value)

        repository.release(frozen)

        assertEquals(DiscoverUiState(frozen, SearchResults.Found(listOf(peas)), utrecht), viewModel.uiState.value)
        assertEquals(1, locationProvider.requests)
    }

    // A filter change stops the running search, but not the running request for the position.
    @Test
    fun aFilterChangeDoesNotStopARunningRequestForThePosition() = runTest {
        locationProvider.hold()
        val viewModel = watchedViewModel()
        viewModel.onShown()
        viewModel.onLocationAllowed()

        viewModel.changeFilter(frozen)
        locationProvider.release()

        assertEquals(0, locationProvider.cancelled)
        assertEquals(DiscoverUiState(frozen, SearchResults.Found(listOf(peas)), utrecht), viewModel.uiState.value)
    }

    // Each time the screen is shown: the user may have travelled.
    @Test
    fun replacesThePositionWhenItIsFetchedAgain() = runTest {
        val viewModel = watchedViewModel()
        viewModel.onLocationAllowed()
        locationProvider.location = amsterdam

        viewModel.onLocationAllowed()

        assertEquals(amsterdam, viewModel.uiState.value.userLocation)
    }

    // An old position is still about right, so the distances do not disappear when a new one cannot be found.
    @Test
    fun keepsTheOldPositionWhenARefreshGivesNone() = runTest {
        val viewModel = watchedViewModel()
        viewModel.onLocationAllowed()
        locationProvider.location = null

        viewModel.onLocationAllowed()

        assertEquals(2, locationProvider.requests)
        assertEquals(utrecht, viewModel.uiState.value.userLocation)
    }

    // A rotation while the position is on its way: only the last request counts.
    @Test
    fun aNewRequestForThePositionCancelsTheRunningOne() = runTest {
        locationProvider.hold()
        val viewModel = watchedViewModel()
        viewModel.onLocationAllowed()

        viewModel.onLocationAllowed()

        assertEquals(2, locationProvider.requests)
        assertEquals(1, locationProvider.cancelled)

        locationProvider.release()

        assertEquals(utrecht, viewModel.uiState.value.userLocation)
    }

    // --- The map ---

    // Two suppliers: the bakery with two products of different categories, the freezer with one.
    private val bread = foundProduct(id = 11, name = "Brood", supplierId = 7, supplierName = "Bakkerij Jansen")
    private val frozenCake = bread.copy(id = 12, name = "Diepvriestaart", category = ProductCategory.FROZEN)
    private val frozenPeas = foundProduct(
        id = 13,
        name = "Doperwten",
        category = ProductCategory.FROZEN,
        supplierId = 8,
        supplierName = "De Vriezer",
        supplierLocation = amsterdam,
    )

    // The list and the map are two views of the same search, so switching does not search again.
    @Test
    fun switchingTheViewKeepsTheFilterAndTheResults() = runTest {
        val viewModel = watchedViewModel()
        viewModel.onShown()
        viewModel.changeFilter(frozen)
        val list = SearchResults.Found(listOf(peas))

        viewModel.changeView(showMap = true)

        assertEquals(DiscoverUiState(frozen, list, showMap = true), viewModel.uiState.value)

        viewModel.changeView(showMap = false)

        assertEquals(DiscoverUiState(frozen, list, showMap = false), viewModel.uiState.value)
        assertEquals(listOf(noFilter, frozen), repository.requested)
    }

    @Test
    fun aFilterChangeKeepsTheMap() = runTest {
        val viewModel = watchedViewModel()
        viewModel.onShown()
        viewModel.changeView(showMap = true)
        repository.hold(frozen)

        viewModel.changeFilter(frozen)

        assertEquals(DiscoverUiState(frozen, SearchResults.Loading, showMap = true), viewModel.uiState.value)

        repository.release(frozen)

        val expected = DiscoverUiState(frozen, SearchResults.Found(listOf(peas)), showMap = true)
        assertEquals(expected, viewModel.uiState.value)
    }

    @Test
    fun choosingAndClosingASupplier() = runTest {
        repository.products = listOf(bread, frozenPeas, frozenCake)
        val viewModel = watchedViewModel()
        viewModel.onShown()
        viewModel.changeView(showMap = true)
        assertNull(viewModel.uiState.value.selectedSupplier)

        viewModel.selectSupplier(7)

        val bakery = SupplierMarker(7, "Bakkerij Jansen", bread.supplierLocation, listOf(bread, frozenCake))
        assertEquals(7L, viewModel.uiState.value.selectedSupplierId)
        assertEquals(bakery, viewModel.uiState.value.selectedSupplier)

        viewModel.selectSupplier(null)

        assertNull(viewModel.uiState.value.selectedSupplierId)
        assertNull(viewModel.uiState.value.selectedSupplier)
        assertEquals(true, viewModel.uiState.value.showMap)
    }

    // The panel closes for good: it must not open by itself when a later filter finds the supplier again.
    @Test
    fun closesTheSupplierThatLeavesTheResult() = runTest {
        repository.products = listOf(bread, frozenPeas)
        val viewModel = watchedViewModel()
        viewModel.onShown()
        viewModel.changeView(showMap = true)
        viewModel.selectSupplier(7)

        viewModel.changeFilter(frozen)

        assertNull(viewModel.uiState.value.selectedSupplierId)

        viewModel.changeFilter(noFilter)

        assertEquals(listOf(7L, 8L), viewModel.uiState.value.markers.map { it.id })
        assertNull(viewModel.uiState.value.selectedSupplier)
    }

    // The supplier still has something that fits, so the panel shows only that.
    @Test
    fun keepsTheSupplierThatStaysInTheResult() = runTest {
        repository.products = listOf(bread, frozenPeas, frozenCake)
        val viewModel = watchedViewModel()
        viewModel.onShown()
        viewModel.changeView(showMap = true)
        viewModel.selectSupplier(7)

        viewModel.changeFilter(frozen)

        assertEquals(listOf(frozenCake), viewModel.uiState.value.selectedSupplier?.products)
    }

    // Back from Product detail, or a rotation: the user is where they were, also when the refresh fails.
    @Test
    fun keepsTheMapAndTheSupplierWhenTheScreenIsShownAgain() = runTest {
        repository.products = listOf(bread, frozenPeas, frozenCake)
        val viewModel = watchedViewModel()
        viewModel.onShown()
        viewModel.changeView(showMap = true)
        viewModel.selectSupplier(7)
        val expected = DiscoverUiState(
            results = SearchResults.Found(repository.products),
            showMap = true,
            selectedSupplierId = 7,
        )

        viewModel.onShown()

        assertEquals(expected, viewModel.uiState.value)

        repository.error = ApiError.Network
        viewModel.onShown()

        assertEquals(expected.copy(refreshFailed = true), viewModel.uiState.value)
    }
}
