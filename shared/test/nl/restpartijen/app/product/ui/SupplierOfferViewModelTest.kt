package nl.restpartijen.app.product.ui

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.flow.update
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
import nl.restpartijen.app.core.session.SessionStore
import nl.restpartijen.app.product.data.NewProduct
import nl.restpartijen.app.product.data.ProductLookup
import nl.restpartijen.app.product.data.ProductRepository
import nl.restpartijen.app.product.data.SupplierProduct
import nl.restpartijen.app.product.data.SupplierProductDetail
import nl.restpartijen.core.ProductStatus
import nl.restpartijen.core.Role
import shared.generated.resources.Res
import shared.generated.resources.error_forbidden
import shared.generated.resources.error_login_required
import shared.generated.resources.error_network
import shared.generated.resources.error_not_found
import shared.generated.resources.error_server
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

// The ViewModel test of the list on My offer (US-03): the ViewModel with a fake repository and a session in memory,
// so the test only checks what the ViewModel adds: whose offer it asks for, and which state the screen gets for each
// answer. Which text belongs to which status is tested in core/error; here only that the ViewModel uses it.
@OptIn(ExperimentalCoroutinesApi::class)
class SupplierOfferViewModelTest {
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

    // A logged-in supplier with id 7 (K-A4: the ViewModel reads the supplierId from the session).
    private suspend fun logInAsSupplier() = sessionStore.save(Session("test-token", Role.SUPPLIER, supplierId = 7))

    // uiState only starts with a collector (Lazily), as on the screen; an empty one in backgroundScope stands
    // in for the screen and stops when the test ends ("Testing Kotlin flows on Android", Android Developers).
    private fun TestScope.viewModelFor(repository: ProductRepository): SupplierOfferViewModel {
        val viewModel = SupplierOfferViewModel(repository, sessionStore)
        watch(viewModel)
        return viewModel
    }

    // The screen collecting uiState; cancel the Job to let the screen leave, as when another screen covers it.
    private fun TestScope.watch(viewModel: SupplierOfferViewModel): Job =
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }

    // The screen leaves for a minute, longer than any stop timeout of a WhileSubscribed, so a test sees whether the
    // state keeps running without a screen (#230).
    private fun TestScope.leaveForAMinute(screen: Job) {
        screen.cancel()
        advanceTimeBy(60_000)
    }

    private fun assertError(expected: ErrorMessage, canRetry: Boolean, actual: SupplierOfferUiState) {
        val error = assertIs<SupplierOfferUiState.Error>(actual)
        assertErrorMessage(expected, error.message)
        assertEquals(canRetry, error.canRetry)
    }

    @Test
    fun showsTheOfferWhenLoadingSucceeds() = runTest {
        logInAsSupplier()
        val offer = listOf(
            supplierProduct(id = 1, status = ProductStatus.LISTED),
            supplierProduct(id = 2, status = ProductStatus.RESERVED),
        )

        val viewModel = viewModelFor(FakeProductRepository(ApiResult.Success(offer)))

        assertEquals(SupplierOfferUiState.ShowOffer(offer), viewModel.uiState.value)
    }

    // A supplier without products is no error: the list is empty and the screen says so.
    @Test
    fun showsAnEmptyOfferForASupplierWithoutProducts() = runTest {
        logInAsSupplier()

        val viewModel = viewModelFor(FakeProductRepository(ApiResult.Success(emptyList())))

        assertEquals(SupplierOfferUiState.ShowOffer(emptyList()), viewModel.uiState.value)
    }

    // K-A4: the offer is the one of the supplier in the session, not a fixed or passed-in id.
    @Test
    fun asksForTheOfferOfTheLoggedInSupplier() = runTest {
        logInAsSupplier()
        val repository = FakeProductRepository(ApiResult.Success(emptyList()))

        viewModelFor(repository)

        assertEquals(listOf(7L), repository.requested)
    }

    @Test
    fun showsLoadingWhileTheOfferIsLoading() = runTest {
        logInAsSupplier()
        val offer = listOf(supplierProduct())
        val repository = FakeProductRepository(ApiResult.Success(offer)).apply { hold() }
        val viewModel = viewModelFor(repository)

        assertEquals(SupplierOfferUiState.Loading, viewModel.uiState.value)

        repository.release()

        assertEquals(SupplierOfferUiState.ShowOffer(offer), viewModel.uiState.value)
    }

    // After an error the screen shows "Opnieuw". A tap must show Loading again straight away, not keep the old
    // error on screen while the offer is fetched again (FTD §5.8: loading is visible).
    @Test
    fun showsLoadingAgainWhileTryingAgain() = runTest {
        logInAsSupplier()
        val repository = FakeProductRepository(ApiResult.Failure(ApiError.Network))
        val viewModel = viewModelFor(repository)
        assertIs<SupplierOfferUiState.Error>(viewModel.uiState.value)

        repository.result = ApiResult.Success(listOf(supplierProduct()))
        repository.hold()
        viewModel.load()

        assertEquals(SupplierOfferUiState.Loading, viewModel.uiState.value)
        // Lets the waiting load finish, so no coroutine stays open after the test.
        repository.release()
    }

    // An unknown supplier gives 404 (ProductService.getSupplierProducts); trying again gives the same answer.
    @Test
    fun showsTheNotFoundTextWithoutRetryForAnUnknownSupplier() = runTest {
        logInAsSupplier()

        val viewModel = viewModelFor(FakeProductRepository(ApiResult.Failure(ApiError.Http(404, "Supplier not found"))))

        assertError(ErrorMessage(Res.string.error_not_found), canRetry = false, actual = viewModel.uiState.value)
    }

    // FTD §11.2: only a network error and a 5xx can pass by themselves, so only those offer "Opnieuw".
    @Test
    fun offersRetryAfterAServerError() = runTest {
        logInAsSupplier()

        val viewModel = viewModelFor(FakeProductRepository(ApiResult.Failure(ApiError.Http(500, "Internal error"))))

        assertError(ErrorMessage(Res.string.error_server), canRetry = true, actual = viewModel.uiState.value)
    }

    @Test
    fun offersRetryWhenThereIsNoNetwork() = runTest {
        logInAsSupplier()

        val viewModel = viewModelFor(FakeProductRepository(ApiResult.Failure(ApiError.Network)))

        assertError(ErrorMessage(Res.string.error_network), canRetry = true, actual = viewModel.uiState.value)
    }

    @Test
    fun showsTheOfferAfterTryingAgain() = runTest {
        logInAsSupplier()
        val repository = FakeProductRepository(ApiResult.Failure(ApiError.Network))
        val viewModel = viewModelFor(repository)
        assertIs<SupplierOfferUiState.Error>(viewModel.uiState.value)

        val offer = listOf(supplierProduct())
        repository.result = ApiResult.Success(offer)
        viewModel.load()

        assertEquals(SupplierOfferUiState.ShowOffer(offer), viewModel.uiState.value)
    }

    // O-19 and K-A3 (A-27, §8.5): without a session there is no supplierId (K-A4), so My offer asks for a login
    // through LoginRetry instead of loading. It is also the way into the login screen from the tab bar.
    @Test
    fun asksForLoginWithoutASession() = runTest {
        val repository = FakeProductRepository(ApiResult.Success(emptyList()))

        val viewModel = viewModelFor(repository)

        assertTrue(viewModel.loginRequired.value)
        assertEquals(emptyList(), repository.requested)
    }

    @Test
    fun doesNotAskForLoginWithASession() = runTest {
        logInAsSupplier()

        val viewModel = viewModelFor(FakeProductRepository(ApiResult.Success(emptyList())))

        assertFalse(viewModel.loginRequired.value)
    }

    // Otherwise the screen would open LoginRoute again every time it sees the state (§8.5).
    @Test
    fun stopsAskingOnceTheScreenHasOpenedTheLogin() = runTest {
        val viewModel = viewModelFor(FakeProductRepository(ApiResult.Success(emptyList())))

        viewModel.loginHandled()

        assertFalse(viewModel.loginRequired.value)
    }

    @Test
    fun loadsTheOfferOfTheSupplierAfterLogin() = runTest {
        val offer = listOf(supplierProduct())
        val repository = FakeProductRepository(ApiResult.Success(offer))
        val viewModel = viewModelFor(repository)
        viewModel.loginHandled()

        logInAsSupplier()

        assertEquals(listOf(7L), repository.requested)
        assertEquals(SupplierOfferUiState.ShowOffer(offer), viewModel.uiState.value)
    }

    // An expired token: the plugin clears the session before the 401 reaches the ViewModel (A-30), so the ViewModel
    // asks for a login and loads the offer again after it.
    @Test
    fun asksForLoginWhenTheTokenHasExpired() = runTest {
        logInAsSupplier()
        val repository = FakeProductRepository(ApiResult.Failure(ApiError.Http(401, "Token expired")))
        repository.beforeAnswer = { sessionStore.clear() }

        val viewModel = viewModelFor(repository)

        assertTrue(viewModel.loginRequired.value)
        // While the login is open the screen waits on Loading, not on the error of the 401.
        assertEquals(SupplierOfferUiState.Loading, viewModel.uiState.value)

        val offer = listOf(supplierProduct())
        repository.result = ApiResult.Success(offer)
        repository.beforeAnswer = {}
        viewModel.loginHandled()
        logInAsSupplier()

        assertEquals(SupplierOfferUiState.ShowOffer(offer), viewModel.uiState.value)
    }

    // A 401 while the session stays: the plugin only clears it for the token of the current session (A-30), so this
    // is a token the server refuses anyway. LoginRetry tries once more; a second 401 shows the error instead of
    // asking again, so the screen cannot keep trying forever.
    @Test
    fun showsTheLoginTextWithoutRetryAfterASecond401() = runTest {
        logInAsSupplier()
        val repository = FakeProductRepository(ApiResult.Failure(ApiError.Http(401, "Token refused")))

        val viewModel = viewModelFor(repository)

        assertEquals(listOf(7L, 7L), repository.requested)
        assertFalse(viewModel.loginRequired.value)
        assertError(ErrorMessage(Res.string.error_login_required), canRetry = false, actual = viewModel.uiState.value)
    }

    // Back from the login without logging in: LoginRetry drops the waiting load (§8.5), so without this the screen
    // would stay on Loading with nothing to tap. The text of an expired login with "Opnieuw", which loads again and
    // so opens the login again (review finding 1; decision Eva, 15 Dec).
    @Test
    fun showsTheLoginTextWithRetryWhenComingBackWithoutLogin() = runTest {
        val repository = FakeProductRepository(ApiResult.Success(emptyList()))
        val viewModel = viewModelFor(repository)
        viewModel.loginHandled()

        viewModel.onShown()

        assertError(ErrorMessage(Res.string.error_login_required), canRetry = true, actual = viewModel.uiState.value)
        assertFalse(viewModel.loginRequired.value)
        assertEquals(emptyList(), repository.requested)
    }

    // The screen is shown while the first load still reads the session (#214). The login has not opened yet, so the
    // login error must not flash. The store's first read waits, so onShown() falls in exactly that moment.
    @Test
    fun doesNotShowTheLoginTextWhenShownBeforeTheLoginOpened() = runTest {
        val slowStore = SlowSessionStore()
        val repository = FakeProductRepository(ApiResult.Success(emptyList()))
        val viewModel = SupplierOfferViewModel(repository, slowStore)
        watch(viewModel)

        viewModel.onShown()
        slowStore.finishReading()

        assertEquals(SupplierOfferUiState.Loading, viewModel.uiState.value)
        assertTrue(viewModel.loginRequired.value)
        assertEquals(emptyList(), repository.requested)
    }

    // The ViewModel of the tab lives as long as the app (AppNavigation keeps the ViewModels per tab), so it has to
    // follow the session: after a login as another supplier, My offer shows that supplier's offer (K-A4, review
    // finding 2).
    @Test
    fun loadsTheOfferOfTheNewSupplierAfterASwitchOfAccount() = runTest {
        logInAsSupplier()
        val repository = FakeProductRepository(ApiResult.Success(listOf(supplierProduct(id = 1))))
        val viewModel = viewModelFor(repository)

        val otherOffer = listOf(supplierProduct(id = 2))
        repository.result = ApiResult.Success(otherOffer)
        sessionStore.save(Session("other-token", Role.SUPPLIER, supplierId = 9))

        assertEquals(listOf(7L, 9L), repository.requested)
        assertEquals(SupplierOfferUiState.ShowOffer(otherOffer), viewModel.uiState.value)
    }

    // After a logout the offer of the previous account must not stay on screen; My offer asks for a login again, as
    // when the tab opens without a session (FTD §5.6, review finding 2).
    @Test
    fun asksForLoginAgainAfterALogout() = runTest {
        logInAsSupplier()
        val repository = FakeProductRepository(ApiResult.Success(listOf(supplierProduct())))
        val viewModel = viewModelFor(repository)

        sessionStore.clear()

        assertEquals(SupplierOfferUiState.Loading, viewModel.uiState.value)
        assertTrue(viewModel.loginRequired.value)
        assertEquals(listOf(7L), repository.requested)
    }

    // An admin also sees the tab, but has no supplierId and so no offer (K-A4). Logging in again does not help, so
    // no login and no "Opnieuw": the same text as a 403 (decision Eva, 13 Dec).
    @Test
    fun showsTheForbiddenTextWithoutRetryForASessionWithoutSupplier() = runTest {
        sessionStore.save(Session("test-token", Role.ADMIN, supplierId = null))
        val repository = FakeProductRepository(ApiResult.Success(emptyList()))

        val viewModel = viewModelFor(repository)

        assertError(ErrorMessage(Res.string.error_forbidden), canRetry = false, actual = viewModel.uiState.value)
        assertFalse(viewModel.loginRequired.value)
        assertEquals(emptyList(), repository.requested)
    }

    // #230: nothing starts in init or the constructor; the offer is only fetched once the screen watches.
    @Test
    fun doesNotLoadBeforeTheScreenWatches() = runTest {
        logInAsSupplier()
        val repository = FakeProductRepository(ApiResult.Success(emptyList()))

        SupplierOfferViewModel(repository, sessionStore)

        assertEquals(emptyList(), repository.requested)
    }

    // SharingStarted.Lazily (decision Eva, 18 Dec): once started, the state keeps running while My offer is an
    // off-screen tab, so coming back shows the same offer without fetching it again.
    @Test
    fun keepsTheOfferWithoutLoadingAgainWhenTheScreenReturns() = runTest {
        logInAsSupplier()
        val offer = listOf(supplierProduct())
        val repository = FakeProductRepository(ApiResult.Success(offer))
        val viewModel = SupplierOfferViewModel(repository, sessionStore)
        leaveForAMinute(watch(viewModel))

        watch(viewModel)

        assertEquals(listOf(7L), repository.requested)
        assertEquals(SupplierOfferUiState.ShowOffer(offer), viewModel.uiState.value)
    }

    // #161: the detail screen deletes a product while My offer waits behind it. My offer follows the source, so the
    // product is gone when the user comes back, without asking the API again.
    @Test
    fun followsTheOfferWhenTheSourceChanges() = runTest {
        logInAsSupplier()
        val remaining = supplierProduct(id = 2)
        val repository = FakeProductRepository(ApiResult.Success(listOf(supplierProduct(id = 1), remaining)))
        val viewModel = viewModelFor(repository)

        repository.changeOffer(supplierId = 7, products = listOf(remaining))

        assertEquals(SupplierOfferUiState.ShowOffer(listOf(remaining)), viewModel.uiState.value)
        assertEquals(listOf(7L), repository.requested)
    }

    // K-A4: the offer belongs to the supplier in the session. The state follows the session also while the screen is
    // away, so the previous supplier's offer is gone as soon as the account changes, not only when the screen returns.
    @Test
    fun loadsTheOfferOfTheNewSupplierAfterASwitchWhileAway() = runTest {
        logInAsSupplier()
        val repository = FakeProductRepository(ApiResult.Success(listOf(supplierProduct(id = 1))))
        val viewModel = SupplierOfferViewModel(repository, sessionStore)
        leaveForAMinute(watch(viewModel))
        val otherOffer = listOf(supplierProduct(id = 2))
        repository.result = ApiResult.Success(otherOffer)

        sessionStore.save(Session("other-token", Role.SUPPLIER, supplierId = 9))

        assertEquals(listOf(7L, 9L), repository.requested)
        assertEquals(SupplierOfferUiState.ShowOffer(otherOffer), viewModel.uiState.value)
    }

    // Review finding 1 (18 Dec): a while on the login screen, then back without logging in. The screen must show the
    // login text with "Opnieuw", as after a short visit, and not open the login again. Same order as
    // SupplierOfferScreen: collecting uiState starts before the LaunchedEffect calls onShown().
    @Test
    fun showsTheLoginTextWithRetryWhenComingBackLateWithoutLogin() = runTest {
        val repository = FakeProductRepository(ApiResult.Success(emptyList()))
        val viewModel = SupplierOfferViewModel(repository, sessionStore)
        val screen = watch(viewModel)
        viewModel.loginHandled()
        leaveForAMinute(screen)

        watch(viewModel)
        viewModel.onShown()

        assertFalse(viewModel.loginRequired.value)
        assertError(ErrorMessage(Res.string.error_login_required), canRetry = true, actual = viewModel.uiState.value)
        assertEquals(emptyList(), repository.requested)
    }
}

/**
 * Answers with [result], which a test can change, and remembers for which suppliers the offer was asked. After
 * [hold], the next answers wait until [release], so a test can look at the state while the offer is loading.
 * [beforeAnswer] lets a test act like the plugin just before the answer arrives. Like the real repository it keeps the
 * offer in a source of its own: a refresh fills it, and [changeOffer] changes it the way a delete does.
 */
private class FakeProductRepository(var result: ApiResult<List<SupplierProduct>>) : ProductRepository {
    val requested = mutableListOf<Long>()
    private var gate: CompletableDeferred<Unit>? = null
    private val offersBySupplier = MutableStateFlow<Map<Long, List<SupplierProduct>>>(emptyMap())

    // Runs before each answer, such as clearing the session the way the plugin does on a 401 (A-30).
    var beforeAnswer: suspend () -> Unit = {}

    override fun getSupplierProductsStream(supplierId: Long): Flow<List<SupplierProduct>> =
        offersBySupplier.mapNotNull { it[supplierId] }

    override suspend fun refreshSupplierProducts(supplierId: Long): ApiResult<Unit> {
        requested += supplierId
        gate?.await()
        beforeAnswer()
        return when (val answer = result) {
            is ApiResult.Success -> {
                changeOffer(supplierId, answer.data)
                ApiResult.Success(Unit)
            }

            is ApiResult.Failure -> answer
        }
    }

    fun changeOffer(supplierId: Long, products: List<SupplierProduct>) {
        offersBySupplier.update { it + (supplierId to products) }
    }

    // The list of My offer never looks up a barcode; that is Partij toevoegen (US-02).
    override suspend fun lookup(barcode: String): ApiResult<ProductLookup> = error("Not used by My offer")

    // The list only opens the detail screen; fetching and deleting one product is up to the ViewModel of the detail.
    override suspend fun getProduct(productId: Long): ApiResult<SupplierProductDetail> = error("Not used by My offer")

    override suspend fun deleteProduct(productId: Long): ApiResult<Unit> = error("Not used by My offer")

    // Placing a product is up to the ViewModel of Partij toevoegen (#158).
    override suspend fun addProduct(product: NewProduct): ApiResult<Unit> = error("Not used by My offer")

    fun hold() {
        gate = CompletableDeferred()
    }

    fun release() {
        gate?.complete(Unit)
    }
}

/**
 * A [SessionStore] without a session whose first read waits until [finishReading], like the DataStore session that
 * reads its file first. Lets a test call the ViewModel while its first load still waits for the session.
 */
private class SlowSessionStore : SessionStore {
    private val current = MutableStateFlow<Session?>(null)
    private val read = CompletableDeferred<Unit>()

    override val session: Flow<Session?> = flow {
        read.await()
        emitAll(current)
    }

    override suspend fun save(session: Session) {
        current.value = session
    }

    override suspend fun clear() {
        current.value = null
    }

    fun finishReading() {
        read.complete(Unit)
    }
}
