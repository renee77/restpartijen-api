package nl.restpartijen.app.product.ui

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import nl.restpartijen.app.core.error.ErrorMessage
import nl.restpartijen.app.core.error.assertErrorMessage
import nl.restpartijen.app.core.model.Session
import nl.restpartijen.app.core.network.ApiError
import nl.restpartijen.app.core.network.ApiResult
import nl.restpartijen.app.core.session.MemorySessionStore
import nl.restpartijen.app.product.data.NewProduct
import nl.restpartijen.app.product.data.ProductLookup
import nl.restpartijen.app.product.data.ProductRepository
import nl.restpartijen.app.product.data.SupplierProduct
import nl.restpartijen.app.product.data.SupplierProductDetail
import nl.restpartijen.core.ProductStatus
import nl.restpartijen.core.Role
import shared.generated.resources.Res
import shared.generated.resources.error_conflict
import shared.generated.resources.error_login_required
import shared.generated.resources.error_network
import shared.generated.resources.error_not_found
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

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

    // A logged-in supplier; deleting needs a token, fetching does not (GET /products/{id} is public).
    private suspend fun logInAsSupplier() = sessionStore.save(Session("test-token", Role.SUPPLIER, supplierId = 7))

    // The detail screen showing a LISTED product, ready to delete.
    private fun TestScope.listedProductOnScreen(repository: FakeDetailRepository): SupplierProductDetailViewModel {
        repository.fetchResult = ApiResult.Success(supplierProductDetail(status = ProductStatus.LISTED))
        return viewModelFor(repository)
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

    // On a slow network the old error must not stay, or "Opnieuw" would seem to do nothing.
    @Test
    fun showsLoadingAgainWhileTryingAgain() = runTest {
        val repository = FakeDetailRepository(ApiResult.Failure(ApiError.Network))
        val viewModel = viewModelFor(repository)
        repository.holdFetch()

        viewModel.load()

        assertEquals(SupplierProductDetailUiState.Loading, viewModel.uiState.value)
        repository.releaseFetch()
    }

    // The product changed after My offer was loaded, so the list there still shows the old state (FTD §11.2).
    @Test
    fun refreshesMyOfferWhenTheProductIsNoLongerListed() = runTest {
        logInAsSupplier()
        val expired = supplierProductDetail(status = ProductStatus.EXPIRED, currentPriceCents = null)
        val repository = FakeDetailRepository(ApiResult.Success(expired))

        viewModelFor(repository)

        assertEquals(listOf(7L), repository.refreshed)
    }

    @Test
    fun refreshesMyOfferWhenTheProductIsGone() = runTest {
        logInAsSupplier()
        val repository = FakeDetailRepository(ApiResult.Failure(ApiError.Http(404, "Product not found")))

        viewModelFor(repository)

        assertEquals(listOf(7L), repository.refreshed)
    }

    // A listed product is what My offer already shows, and a network error says nothing about the product.
    @Test
    fun doesNotRefreshMyOfferWithoutNews() = runTest {
        logInAsSupplier()
        val repository = FakeDetailRepository(ApiResult.Failure(ApiError.Network))
        val viewModel = viewModelFor(repository)
        repository.fetchResult = ApiResult.Success(supplierProductDetail(status = ProductStatus.LISTED))

        viewModel.load()

        assertEquals(emptyList(), repository.refreshed)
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

    // Deleted is a state, not an event: the screen reacts to it by going back to My offer (UI events, Android
    // Developers).
    @Test
    fun endsInDeletedWhenDeletingSucceeds() = runTest {
        logInAsSupplier()
        val repository = FakeDetailRepository()
        val viewModel = listedProductOnScreen(repository)

        viewModel.delete()

        assertEquals(listOf(42L), repository.deleted)
        assertEquals(SupplierProductDetailUiState.Deleted, viewModel.uiState.value)
    }

    // The screen turns its buttons off with this, so the supplier sees that the tap was heard.
    @Test
    fun turnsTheButtonsOffWhileDeleting() = runTest {
        logInAsSupplier()
        val repository = FakeDetailRepository()
        val viewModel = listedProductOnScreen(repository)
        repository.holdDelete()

        viewModel.delete()

        assertEquals(
            SupplierProductDetailUiState.ShowProduct(supplierProductDetail(), canChange = true, deleting = true),
            viewModel.uiState.value,
        )
        repository.releaseDelete()
        assertEquals(SupplierProductDetailUiState.Deleted, viewModel.uiState.value)
    }

    // Two quick taps on the confirm button: the second can come before the screen has drawn it as off.
    @Test
    fun deletesOnlyOnceWhenAskedTwice() = runTest {
        logInAsSupplier()
        val repository = FakeDetailRepository()
        val viewModel = listedProductOnScreen(repository)
        repository.holdDelete()

        viewModel.delete()
        viewModel.delete()

        assertEquals(listOf(42L), repository.deleted)
        repository.releaseDelete()
    }

    // The rule of canChange holds in the ViewModel too, not only in the buttons of the screen.
    @Test
    fun doesNotDeleteAReservedProduct() = runTest {
        logInAsSupplier()
        val product = supplierProductDetail(status = ProductStatus.RESERVED)
        val repository = FakeDetailRepository(ApiResult.Success(product))
        val viewModel = viewModelFor(repository)

        viewModel.delete()

        assertEquals(emptyList(), repository.deleted)
    }

    // Reserved between the fetch and the tap: the API refuses with 409. A failed delete goes to Error, like a failed
    // fetch (decision Eva, 19 Dec); canRetry() gives no "Opnieuw" for a 409 (FTD §11.2).
    @Test
    fun showsTheConflictTextWhenTheProductWasReservedInTheMeantime() = runTest {
        logInAsSupplier()
        val repository = FakeDetailRepository()
        val viewModel = listedProductOnScreen(repository)
        repository.deleteResult = ApiResult.Failure(ApiError.Http(409, "Product is not listed"))

        viewModel.delete()

        assertError(ErrorMessage(Res.string.error_conflict), canRetry = false, actual = viewModel.uiState.value)
    }

    // "Its own message, then refresh the data" (FTD §11.2): back in My offer, the product is shown as reserved.
    @Test
    fun refreshesMyOfferWhenTheDeleteIsRefused() = runTest {
        logInAsSupplier()
        val repository = FakeDetailRepository()
        val viewModel = listedProductOnScreen(repository)
        repository.deleteResult = ApiResult.Failure(ApiError.Http(409, "Product is not listed"))

        viewModel.delete()

        assertEquals(listOf(7L), repository.refreshed)
    }

    @Test
    fun refreshesMyOfferWhenTheProductToDeleteIsAlreadyGone() = runTest {
        logInAsSupplier()
        val repository = FakeDetailRepository()
        val viewModel = listedProductOnScreen(repository)
        repository.deleteResult = ApiResult.Failure(ApiError.Http(404, "Product not found"))

        viewModel.delete()

        assertEquals(listOf(7L), repository.refreshed)
    }

    @Test
    fun showsTheNotFoundTextWhenTheProductIsAlreadyGone() = runTest {
        logInAsSupplier()
        val repository = FakeDetailRepository()
        val viewModel = listedProductOnScreen(repository)
        repository.deleteResult = ApiResult.Failure(ApiError.Http(404, "Product not found"))

        viewModel.delete()

        assertError(ErrorMessage(Res.string.error_not_found), canRetry = false, actual = viewModel.uiState.value)
    }

    // "Opnieuw" after a failed delete fetches the product again, not the delete; the supplier can then tap Delete
    // once more (decision Eva, 19 Dec).
    @Test
    fun fetchesTheProductAgainOnRetryAfterDeletingFailedWithoutNetwork() = runTest {
        logInAsSupplier()
        val repository = FakeDetailRepository()
        val viewModel = listedProductOnScreen(repository)
        repository.deleteResult = ApiResult.Failure(ApiError.Network)

        viewModel.delete()
        assertError(ErrorMessage(Res.string.error_network), canRetry = true, actual = viewModel.uiState.value)

        viewModel.load()

        assertEquals(listOf(42L, 42L), repository.fetched)
        assertEquals(listOf(42L), repository.deleted)
        assertIs<SupplierProductDetailUiState.ShowProduct>(viewModel.uiState.value)
    }

    // An expired token: the plugin clears the session before the 401 reaches the ViewModel (A-30), so LoginRetry asks
    // for the login, and the delete goes on after it (K-A3, FTD §8.5).
    @Test
    fun deletesAfterLoginWhenTheTokenHasExpired() = runTest {
        logInAsSupplier()
        val repository = FakeDetailRepository()
        val viewModel = listedProductOnScreen(repository)
        repository.deleteResult = ApiResult.Failure(ApiError.Http(401, "Token expired"))
        repository.beforeDelete = { sessionStore.clear() }

        viewModel.delete()
        assertTrue(viewModel.loginRequired.value)

        repository.deleteResult = ApiResult.Success(Unit)
        repository.beforeDelete = {}
        viewModel.loginHandled()
        logInAsSupplier()

        assertEquals(listOf(42L, 42L), repository.deleted)
        assertEquals(SupplierProductDetailUiState.Deleted, viewModel.uiState.value)
    }

    // A 401 while the session stays: LoginRetry tries once more; a second 401 shows the error instead of asking again,
    // so the screen cannot keep trying forever (#151, S-02).
    @Test
    fun showsTheLoginTextWithoutRetryAfterASecond401() = runTest {
        logInAsSupplier()
        val repository = FakeDetailRepository()
        val viewModel = listedProductOnScreen(repository)
        repository.deleteResult = ApiResult.Failure(ApiError.Http(401, "Token refused"))

        viewModel.delete()

        assertEquals(listOf(42L, 42L), repository.deleted)
        assertFalse(viewModel.loginRequired.value)
        assertError(ErrorMessage(Res.string.error_login_required), canRetry = false, actual = viewModel.uiState.value)
    }

    // Back from the login without logging in (step 4 of K-A3, #106): the waiting delete is dropped, so a later
    // login deletes nothing, and Delete is on again.
    @Test
    fun turnsDeleteOnAgainWhenComingBackWithoutLoggingIn() = runTest {
        logInAsSupplier()
        val repository = FakeDetailRepository()
        val viewModel = listedProductOnScreen(repository)
        repository.deleteResult = ApiResult.Failure(ApiError.Http(401, "Token expired"))
        repository.beforeDelete = { sessionStore.clear() }
        viewModel.delete()
        viewModel.loginHandled()

        viewModel.onShown()
        repository.deleteResult = ApiResult.Success(Unit)
        repository.beforeDelete = {}
        logInAsSupplier()

        assertEquals(listOf(42L), repository.deleted)
        assertEquals(
            SupplierProductDetailUiState.ShowProduct(supplierProductDetail(), canChange = true, deleting = false),
            viewModel.uiState.value,
        )
    }

    // Shown again while the delete still runs, such as after a rotation: nothing waits for a login.
    @Test
    fun keepsDeleteOffWhenShownAgainWhileDeleting() = runTest {
        logInAsSupplier()
        val repository = FakeDetailRepository()
        val viewModel = listedProductOnScreen(repository)
        repository.holdDelete()
        viewModel.delete()

        viewModel.onShown()

        assertEquals(
            SupplierProductDetailUiState.ShowProduct(supplierProductDetail(), canChange = true, deleting = true),
            viewModel.uiState.value,
        )
        repository.releaseDelete()
    }

    // Why Lazily (decision Eva, 19 Dec): the delete finishes under the login screen, long after this screen left. With
    // WhileSubscribed(5_000) coming back would fetch again, get a 404 and show Error instead of Deleted.
    @Test
    fun staysDeletedWhenComingBackLongAfterTheLogin() = runTest {
        logInAsSupplier()
        val repository = FakeDetailRepository(ApiResult.Success(supplierProductDetail()))
        val viewModel = SupplierProductDetailViewModel(repository, sessionStore, productId = 42)
        val screen = watch(viewModel)
        repository.deleteResult = ApiResult.Failure(ApiError.Http(401, "Token expired"))
        repository.beforeDelete = { sessionStore.clear() }
        viewModel.delete()
        viewModel.loginHandled()

        screen.cancel()
        advanceTimeBy(60_000)
        repository.deleteResult = ApiResult.Success(Unit)
        repository.beforeDelete = {}
        repository.fetchResult = ApiResult.Failure(ApiError.Http(404, "Product not found"))
        logInAsSupplier()
        watch(viewModel)

        assertEquals(listOf(42L), repository.fetched)
        assertEquals(SupplierProductDetailUiState.Deleted, viewModel.uiState.value)
    }
}

// The repository as the detail screen uses it: answers that a test sets, and the ids it was asked for.
private class FakeDetailRepository(
    var fetchResult: ApiResult<SupplierProductDetail> = ApiResult.Success(supplierProductDetail()),
) : ProductRepository {
    val fetched = mutableListOf<Long>()
    val deleted = mutableListOf<Long>()

    // The supplierIds whose offer was refreshed.
    val refreshed = mutableListOf<Long>()
    var deleteResult: ApiResult<Unit> = ApiResult.Success(Unit)

    // Runs before each delete answer, such as clearing the session the way the plugin does on a 401 (A-30).
    var beforeDelete: suspend () -> Unit = {}
    private var deleteGate: CompletableDeferred<Unit>? = null
    private var fetchGate: CompletableDeferred<Unit>? = null

    override suspend fun getProduct(productId: Long): ApiResult<SupplierProductDetail> {
        fetched += productId
        fetchGate?.await()
        return fetchResult
    }

    override suspend fun deleteProduct(productId: Long): ApiResult<Unit> {
        deleted += productId
        deleteGate?.await()
        beforeDelete()
        return deleteResult
    }

    // Keeps the delete waiting, so a test can look at the state while it runs.
    fun holdDelete() {
        deleteGate = CompletableDeferred()
    }

    fun releaseDelete() {
        deleteGate?.complete(Unit)
    }

    // The same for the fetch.
    fun holdFetch() {
        fetchGate = CompletableDeferred()
    }

    fun releaseFetch() {
        fetchGate?.complete(Unit)
    }

    override suspend fun refreshSupplierProducts(supplierId: Long): ApiResult<Unit> {
        refreshed += supplierId
        return ApiResult.Success(Unit)
    }

    // The detail screen never looks up a barcode or reads the whole offer.
    override suspend fun lookup(barcode: String): ApiResult<ProductLookup> = error("Not used by the detail screen")

    override fun getSupplierProductsStream(supplierId: Long): Flow<List<SupplierProduct>> =
        error("Not used by the detail screen")

    // Placing a product is up to the ViewModel of Partij toevoegen (#158).
    override suspend fun addProduct(product: NewProduct): ApiResult<Unit> = error("Not used by the detail screen")
}
