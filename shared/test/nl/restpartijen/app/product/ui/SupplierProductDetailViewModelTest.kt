package nl.restpartijen.app.product.ui

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import nl.restpartijen.app.core.error.ErrorMessage
import nl.restpartijen.app.core.error.assertErrorMessage
import nl.restpartijen.app.core.network.ApiError
import nl.restpartijen.app.core.network.ApiResult
import nl.restpartijen.app.core.session.MemorySessionStore
import nl.restpartijen.app.product.data.ProductLookup
import nl.restpartijen.app.product.data.ProductRepository
import nl.restpartijen.app.product.data.SupplierProduct
import nl.restpartijen.app.product.data.SupplierProductDetail
import nl.restpartijen.core.ProductStatus
import shared.generated.resources.Res
import shared.generated.resources.error_network
import shared.generated.resources.error_not_found
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

// The ViewModel test of the detail screen of My offer (US-03, #161): the ViewModel with a fake repository and a session
// in memory, so the test only checks what the ViewModel adds: which product it fetches, whether the buttons are on,
// and which state the screen gets for each answer. Which text belongs to which status is tested in core/error.
@OptIn(ExperimentalCoroutinesApi::class)
class SupplierProductDetailViewModelTest {
    private val sessionStore = MemorySessionStore()

    @BeforeTest
    fun setMainDispatcher() {
        // Unconfined: a launched coroutine runs straight away, so the state is final after each call.
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @AfterTest
    fun resetMainDispatcher() {
        Dispatchers.resetMain()
    }

    // uiState only starts with a collector, as on the screen; an empty one in backgroundScope stands in for the screen
    // and stops when the test ends ("Testing Kotlin flows on Android", Android Developers).
    private fun TestScope.viewModelFor(repository: ProductRepository): SupplierProductDetailViewModel {
        val viewModel = SupplierProductDetailViewModel(repository, sessionStore, productId = 42)
        watch(viewModel)
        return viewModel
    }

    // The screen collecting uiState; cancel the Job to let the screen leave, as when the login screen covers it.
    private fun TestScope.watch(viewModel: SupplierProductDetailViewModel): Job =
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }

    private fun assertError(expected: ErrorMessage, canRetry: Boolean, actual: SupplierProductDetailUiState) {
        val error = assertIs<SupplierProductDetailUiState.Error>(actual)
        assertErrorMessage(expected, error.message)
        assertEquals(canRetry, error.canRetry)
    }

    // No work in init ("State production", Android Developers): nothing is fetched until the screen watches.
    @Test
    fun doesNotFetchBeforeTheScreenWatches() = runTest {
        val repository = FakeDetailRepository(ApiResult.Success(supplierProductDetail()))

        val viewModel = SupplierProductDetailViewModel(repository, sessionStore, productId = 42)

        assertEquals(emptyList(), repository.fetched)
        assertEquals(SupplierProductDetailUiState.Loading, viewModel.uiState.value)
    }

    // The route gives only the productId (K-A1), so the ViewModel fetches that product itself.
    @Test
    fun showsTheProductWithTheButtonsOnWhenItIsListed() = runTest {
        val product = supplierProductDetail(status = ProductStatus.LISTED)
        val repository = FakeDetailRepository(ApiResult.Success(product))

        val viewModel = viewModelFor(repository)

        assertEquals(listOf(42L), repository.fetched)
        assertEquals(
            SupplierProductDetailUiState.ShowProduct(product, canChange = true, deleting = false),
            viewModel.uiState.value,
        )
    }

    // Only a LISTED product can be deleted or changed (#161, FTD v3 §5.3); the screen explains why they are off.
    @Test
    fun turnsTheButtonsOffWhenTheProductIsReserved() = runTest {
        val product = supplierProductDetail(status = ProductStatus.RESERVED)

        val viewModel = viewModelFor(FakeDetailRepository(ApiResult.Success(product)))

        assertEquals(
            SupplierProductDetailUiState.ShowProduct(product, canChange = false, deleting = false),
            viewModel.uiState.value,
        )
    }

    // A product can expire between the list and the tap; the API then sends it as EXPIRED without a current price.
    // That is a normal answer, so the product is shown, with the buttons off like every status but LISTED (#213).
    @Test
    fun showsAnExpiredProductWithoutPriceWithTheButtonsOff() = runTest {
        val product = supplierProductDetail(status = ProductStatus.EXPIRED, currentPriceCents = null)

        val viewModel = viewModelFor(FakeDetailRepository(ApiResult.Success(product)))

        assertEquals(
            SupplierProductDetailUiState.ShowProduct(product, canChange = false, deleting = false),
            viewModel.uiState.value,
        )
    }

    // Deleted in the meantime: fetching again gives the same answer, so no "Opnieuw" (canRetry, FTD §11.2).
    @Test
    fun showsTheNotFoundTextWithoutRetryWhenTheProductIsGone() = runTest {
        val repository = FakeDetailRepository(ApiResult.Failure(ApiError.Http(404, "Product not found")))

        val viewModel = viewModelFor(repository)

        assertError(ErrorMessage(Res.string.error_not_found), canRetry = false, actual = viewModel.uiState.value)
    }

    @Test
    fun offersRetryWhenThereIsNoNetwork() = runTest {
        val viewModel = viewModelFor(FakeDetailRepository(ApiResult.Failure(ApiError.Network)))

        assertError(ErrorMessage(Res.string.error_network), canRetry = true, actual = viewModel.uiState.value)
    }

    // "Opnieuw" fetches the product again (decision Eva, 19 Dec).
    @Test
    fun fetchesTheProductAgainOnRetry() = runTest {
        val repository = FakeDetailRepository(ApiResult.Failure(ApiError.Network))
        val viewModel = viewModelFor(repository)
        val product = supplierProductDetail()
        repository.fetchResult = ApiResult.Success(product)

        viewModel.load()

        assertEquals(listOf(42L, 42L), repository.fetched)
        assertEquals(
            SupplierProductDetailUiState.ShowProduct(product, canChange = true, deleting = false),
            viewModel.uiState.value,
        )
    }

    // Lazily, not WhileSubscribed (decision Eva, 19 Dec): the state keeps running while the login screen covers this
    // one, so coming back does not fetch again. With WhileSubscribed(5_000) a stay of over 5 seconds would fetch again.
    @Test
    fun doesNotFetchAgainWhenTheScreenComesBack() = runTest {
        val repository = FakeDetailRepository(ApiResult.Success(supplierProductDetail()))
        val viewModel = SupplierProductDetailViewModel(repository, sessionStore, productId = 42)
        val screen = watch(viewModel)

        screen.cancel()
        advanceTimeBy(60_000)
        watch(viewModel)

        assertEquals(listOf(42L), repository.fetched)
    }
}

// The repository as the detail screen uses it: answers that a test sets, and the ids it was asked for.
private class FakeDetailRepository(var fetchResult: ApiResult<SupplierProductDetail>) : ProductRepository {
    val fetched = mutableListOf<Long>()

    override suspend fun getProduct(productId: Long): ApiResult<SupplierProductDetail> {
        fetched += productId
        return fetchResult
    }

    // Deleting gets its own tests in the next part.
    override suspend fun deleteProduct(productId: Long): ApiResult<Unit> = error("Not used yet")

    // The detail screen never looks up a barcode or loads the whole offer.
    override suspend fun lookup(barcode: String): ApiResult<ProductLookup> = error("Not used by the detail screen")

    override suspend fun getSupplierProducts(supplierId: Long): ApiResult<List<SupplierProduct>> =
        error("Not used by the detail screen")
}
