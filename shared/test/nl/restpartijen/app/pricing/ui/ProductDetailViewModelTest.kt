package nl.restpartijen.app.pricing.ui

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import nl.restpartijen.app.core.error.ErrorMessage
import nl.restpartijen.app.core.error.assertErrorMessage
import nl.restpartijen.app.core.model.Reservation
import nl.restpartijen.app.core.model.Session
import nl.restpartijen.app.core.network.ApiError
import nl.restpartijen.app.core.network.ApiResult
import nl.restpartijen.app.core.reservation.ReservationRepository
import nl.restpartijen.app.core.session.FakeSessionStore
import nl.restpartijen.app.pricing.data.ProductDetail
import nl.restpartijen.app.pricing.data.ProductDetailRepository
import nl.restpartijen.core.ProductStatus
import nl.restpartijen.core.Role
import shared.generated.resources.Res
import shared.generated.resources.error_conflict
import shared.generated.resources.error_forbidden
import shared.generated.resources.error_login_required
import shared.generated.resources.error_network
import shared.generated.resources.error_not_found
import shared.generated.resources.error_server
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

// The ViewModel test of Productdetail (US-07, US-05): the ViewModel with fake repositories, so the test only checks
// what the ViewModel adds: which state the screen gets for each answer. The texts come from toErrorMessage()
// (FTD §11.2).
@OptIn(ExperimentalCoroutinesApi::class)
class ProductDetailViewModelTest {
    private val session = Session("test-token", Role.COLLECTOR, supplierId = null)
    private val reservation = Reservation(1, 42, 175, "2026-12-17T18:00:00Z")
    private val success = ApiResult.Success(reservation)
    private val conflict = ApiResult.Failure(ApiError.Http(409, "Conflict"))
    private val unauthorized = ApiResult.Failure(ApiError.Http(401, "Unauthorized"))

    private val available = ProductDetailUiState.Available(
        "Brood",
        250,
        30,
        175,
        "2026-12-10T16:00:00Z",
        "2026-12-10T18:00:00Z",
    )

    @BeforeTest
    fun setMainDispatcher() {
        // Unconfined: a launched coroutine runs straight away, so the state is final after each call.
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @AfterTest
    fun resetMainDispatcher() {
        Dispatchers.resetMain()
    }

    private fun product(
        status: ProductStatus = ProductStatus.LISTED,
        discountPercentage: Int? = 30,
        currentPriceCents: Long? = 175,
    ) = ProductDetail(
        "Brood",
        250,
        discountPercentage,
        currentPriceCents,
        status,
        "2026-12-10T16:00:00Z",
        "2026-12-10T18:00:00Z",
    )

    private fun viewModelWith(
        repository: ProductDetailRepository = FakeProductDetailRepository(ApiResult.Success(product())),
        reservations: ReservationRepository = SequenceReservationRepository(success),
        store: FakeSessionStore = FakeSessionStore(),
    ) = ProductDetailViewModel(42, repository, reservations, store)

    private fun viewModelFor(result: ApiResult<ProductDetail>) = viewModelWith(FakeProductDetailRepository(result))

    private fun ProductDetailViewModel.shown() = assertIs<ProductDetailUiState.Available>(uiState.value)

    private fun assertError(expected: ErrorMessage, canRetry: Boolean, actual: ProductDetailUiState) {
        val error = assertIs<ProductDetailUiState.Error>(actual)
        assertErrorMessage(expected, error.message)
        assertEquals(canRetry, error.canRetry)
    }

    @Test
    fun showsThePricesWhenLoadingSucceeds() = runTest {
        val viewModel = viewModelFor(ApiResult.Success(product()))

        assertEquals(available, viewModel.uiState.value)
    }

    // US-07: an expired product shows "niet meer beschikbaar" and no prices; the API sends none (B-18).
    @Test
    fun showsNotAvailableForAnExpiredProduct() = runTest {
        val expired = product(ProductStatus.EXPIRED, discountPercentage = null, currentPriceCents = null)
        val viewModel = viewModelFor(ApiResult.Success(expired))

        assertEquals(ProductDetailUiState.Expired("Brood"), viewModel.uiState.value)
    }

    // #213: a collected product past its best-before has no prices; for the collector it is no longer available.
    @Test
    fun showsNotAvailableForACollectedProductWithoutPrices() = runTest {
        val collected = product(ProductStatus.COLLECTED, discountPercentage = null, currentPriceCents = null)
        val viewModel = viewModelFor(ApiResult.Success(collected))

        assertEquals(ProductDetailUiState.Expired("Brood"), viewModel.uiState.value)
    }

    // A reserved product is shown with its prices, but it cannot be reserved (US-05).
    @Test
    fun showsAReservedProductWithItsPrices() = runTest {
        val viewModel = viewModelFor(ApiResult.Success(product(ProductStatus.RESERVED)))

        assertEquals(available.copy(canReserve = false), viewModel.uiState.value)
    }

    // FTD §11.2: a 404 is a message and back to the previous screen; trying again cannot help.
    @Test
    fun showsTheNotFoundTextWithoutRetryForAnUnknownProduct() = runTest {
        val viewModel = viewModelFor(ApiResult.Failure(ApiError.Http(404, "Product not found")))

        assertError(ErrorMessage(Res.string.error_not_found), canRetry = false, actual = viewModel.uiState.value)
    }

    @Test
    fun showsNoRetryAfterAClientError() = runTest {
        val viewModel = viewModelFor(ApiResult.Failure(ApiError.Http(403, "Forbidden")))

        assertError(ErrorMessage(Res.string.error_forbidden), canRetry = false, actual = viewModel.uiState.value)
    }

    @Test
    fun offersRetryAfterAServerError() = runTest {
        val viewModel = viewModelFor(ApiResult.Failure(ApiError.Http(500, "Internal server error")))

        assertError(ErrorMessage(Res.string.error_server), canRetry = true, actual = viewModel.uiState.value)
    }

    @Test
    fun offersRetryWhenThereIsNoNetwork() = runTest {
        val viewModel = viewModelFor(ApiResult.Failure(ApiError.Network))

        assertError(ErrorMessage(Res.string.error_network), canRetry = true, actual = viewModel.uiState.value)
    }

    @Test
    fun showsTheProductAfterTryingAgain() = runTest {
        val repository = FakeProductDetailRepository(ApiResult.Failure(ApiError.Network))
        val viewModel = viewModelWith(repository)
        assertIs<ProductDetailUiState.Error>(viewModel.uiState.value)

        repository.result = ApiResult.Success(product())
        viewModel.load()

        assertEquals(available, viewModel.uiState.value)
    }

    @Test
    fun showsLoadingWhileTheProductIsLoading() = runTest {
        val repository = GatedProductDetailRepository(product())
        val viewModel = viewModelWith(repository)

        assertEquals(ProductDetailUiState.Loading, viewModel.uiState.value)

        repository.release()

        assertEquals(available, viewModel.uiState.value)
    }

    // K-A1: the screen gets only the id of the route, so the ViewModel must load that product.
    @Test
    fun asksTheRepositoryForTheProductOfTheRoute() = runTest {
        val repository = FakeProductDetailRepository(ApiResult.Success(product()))

        viewModelWith(repository)

        assertEquals(listOf(42L), repository.requested)
    }

    // US-05: after a 201 the screen gets the reservation with its fixed price.
    @Test
    fun showsTheReservationAfterReserving() = runTest {
        val viewModel = viewModelWith()

        viewModel.reserve()

        assertEquals(reservation, viewModel.shown().reservation)
    }

    @Test
    fun doesNotReserveTwiceWhileReserving() = runTest {
        val reservations = GatedReservationRepository(success)
        val viewModel = viewModelWith(reservations = reservations)

        viewModel.reserve()
        viewModel.reserve()

        assertTrue(viewModel.shown().isReserving)
        assertEquals(1, reservations.calls)

        reservations.release()

        assertEquals(reservation, viewModel.shown().reservation)
    }

    @Test
    fun showsAMessageWhenTheProductIsNoLongerAvailable() = runTest {
        val viewModel = viewModelWith(reservations = SequenceReservationRepository(conflict))

        viewModel.reserve()

        val message = assertNotNull(viewModel.shown().reserveError)
        assertErrorMessage(ErrorMessage(Res.string.error_conflict), message)
    }

    @Test
    fun reloadsTheProductAfterAConflict() = runTest {
        val repository = FakeProductDetailRepository(ApiResult.Success(product()))
        val viewModel = viewModelWith(repository, SequenceReservationRepository(conflict))

        viewModel.reserve()

        assertEquals(listOf(42L, 42L), repository.requested)
    }

    @Test
    fun offersNoReservationWhenSomeoneElseWasFirst() = runTest {
        val repository = FakeProductDetailRepository(ApiResult.Success(product()))
        val viewModel = viewModelWith(repository, SequenceReservationRepository(conflict))
        repository.result = ApiResult.Success(product(ProductStatus.RESERVED))

        viewModel.reserve()

        assertEquals(false, viewModel.shown().canReserve)
        val message = assertNotNull(viewModel.shown().reserveError)
        assertErrorMessage(ErrorMessage(Res.string.error_conflict), message)
    }

    @Test
    fun keepsTheMessageWhenTheProductTurnsOutToBeExpired() = runTest {
        val repository = FakeProductDetailRepository(ApiResult.Success(product()))
        val viewModel = viewModelWith(repository, SequenceReservationRepository(conflict))
        repository.result = ApiResult.Success(product(ProductStatus.EXPIRED, null, null))

        viewModel.reserve()

        val expired = assertIs<ProductDetailUiState.Expired>(viewModel.uiState.value)
        assertErrorMessage(ErrorMessage(Res.string.error_conflict), assertNotNull(expired.reserveError))
    }

    @Test
    fun showsAnErrorWhenReservingFails() = runTest {
        val failure = ApiResult.Failure(ApiError.Network)
        val viewModel = viewModelWith(reservations = SequenceReservationRepository(failure))

        viewModel.reserve()

        val message = assertNotNull(viewModel.shown().reserveError)
        assertErrorMessage(ErrorMessage(Res.string.error_network), message)
    }

    @Test
    fun asksForALoginAfterA401WithoutSession() = runTest {
        val viewModel = viewModelWith(reservations = SequenceReservationRepository(unauthorized))

        viewModel.reserve()

        assertTrue(viewModel.loginRequired.value)
    }

    @Test
    fun reservesAfterLoggingIn() = runTest {
        val store = FakeSessionStore()
        val viewModel = viewModelWith(
            reservations = SequenceReservationRepository(unauthorized, success),
            store = store,
        )

        viewModel.reserve()
        viewModel.loginHandled()
        store.save(session)

        assertEquals(reservation, viewModel.shown().reservation)
    }

    @Test
    fun retriesOnceAfterA401WithSession() = runTest {
        val reservations = SequenceReservationRepository(unauthorized, success)
        val viewModel = viewModelWith(reservations = reservations, store = FakeSessionStore(session))

        viewModel.reserve()

        assertEquals(2, reservations.calls)
        assertEquals(reservation, viewModel.shown().reservation)
    }

    @Test
    fun showsAnErrorWhenTheRetryAlsoGets401() = runTest {
        val reservations = SequenceReservationRepository(unauthorized)
        val viewModel = viewModelWith(reservations = reservations, store = FakeSessionStore(session))

        viewModel.reserve()

        assertEquals(2, reservations.calls)
        val message = assertNotNull(viewModel.shown().reserveError)
        assertErrorMessage(ErrorMessage(Res.string.error_login_required), message)
    }

    @Test
    fun doesNotReserveWhenTheUserGoesBackFromLogin() = runTest {
        val store = FakeSessionStore()
        val reservations = SequenceReservationRepository(unauthorized, success)
        val viewModel = viewModelWith(reservations = reservations, store = store)

        viewModel.reserve()
        viewModel.loginHandled()
        viewModel.onShown()
        store.save(session)

        assertEquals(1, reservations.calls)
        assertNull(viewModel.shown().reservation)
    }
}

/** Answers with [result], which a test can change, and remembers which products were asked for. */
private class FakeProductDetailRepository(var result: ApiResult<ProductDetail>) : ProductDetailRepository {
    val requested = mutableListOf<Long>()

    override suspend fun get(productId: Long): ApiResult<ProductDetail> {
        requested += productId
        return result
    }
}

/** A repository that waits until the test releases it, so a test can look at the state while it is loading. */
private class GatedProductDetailRepository(private val product: ProductDetail) : ProductDetailRepository {
    private val gate = CompletableDeferred<Unit>()

    override suspend fun get(productId: Long): ApiResult<ProductDetail> {
        gate.await()
        return ApiResult.Success(product)
    }

    fun release() {
        gate.complete(Unit)
    }
}

/** Gives the [results] one by one, repeats the last one and counts the calls. */
private class SequenceReservationRepository(private vararg val results: ApiResult<Reservation>) :
    ReservationRepository {
    var calls = 0
        private set

    override suspend fun reserve(productId: Long): ApiResult<Reservation> = results[minOf(calls++, results.lastIndex)]
}

/** Waits until the test releases it, so a test can look at the state while reserving. */
private class GatedReservationRepository(private val result: ApiResult<Reservation>) : ReservationRepository {
    private val gate = CompletableDeferred<Unit>()
    var calls = 0
        private set

    override suspend fun reserve(productId: Long): ApiResult<Reservation> {
        calls++
        gate.await()
        return result
    }

    fun release() {
        gate.complete(Unit)
    }
}
