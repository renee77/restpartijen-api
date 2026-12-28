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

// The ViewModel test of Discover (US-04, #164), with a fake repository that filters like the server. It checks when the
// ViewModel searches, with which filter, and which state the screen gets for each answer.
@OptIn(ExperimentalCoroutinesApi::class)
class DiscoverViewModelTest {
    private val cheese = foundProduct(id = 1, name = "Goudse kaas", category = ProductCategory.FRESH)
    private val peas = foundProduct(id = 2, name = "Doperwten", category = ProductCategory.FROZEN)
    private val repository = FakeSearchRepository(listOf(cheese, peas))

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
        val viewModel = DiscoverViewModel(repository)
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
}
