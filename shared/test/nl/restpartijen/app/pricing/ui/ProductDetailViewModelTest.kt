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
import nl.restpartijen.app.core.network.ApiError
import nl.restpartijen.app.core.network.ApiResult
import nl.restpartijen.app.pricing.data.ProductDetail
import nl.restpartijen.app.pricing.data.ProductDetailRepository
import nl.restpartijen.app.pricing.data.ProductStatus
import shared.generated.resources.Res
import shared.generated.resources.common_error
import shared.generated.resources.error_forbidden
import shared.generated.resources.error_network
import shared.generated.resources.error_not_found
import shared.generated.resources.error_server
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

// The ViewModel test of Productdetail (US-07): the ViewModel with a fake repository, so the test only checks what the
// ViewModel adds: which state the screen gets for each answer. The texts come from toErrorMessage() (FTD §11.2).
@OptIn(ExperimentalCoroutinesApi::class)
class ProductDetailViewModelTest {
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
    ) = ProductDetail("Brood", 250, discountPercentage, currentPriceCents, status)

    private fun viewModelFor(result: ApiResult<ProductDetail>) =
        ProductDetailViewModel(42, FakeProductDetailRepository(result))

    private fun assertError(expected: ErrorMessage, canRetry: Boolean, actual: ProductDetailUiState) {
        val error = assertIs<ProductDetailUiState.Error>(actual)
        assertErrorMessage(expected, error.message)
        assertEquals(canRetry, error.canRetry)
    }

    @Test
    fun showsThePricesWhenLoadingSucceeds() = runTest {
        val viewModel = viewModelFor(ApiResult.Success(product()))

        assertEquals(ProductDetailUiState.Available("Brood", 250, 30, 175), viewModel.uiState.value)
    }

    // US-07: an expired product shows "niet meer beschikbaar" and no prices; the API sends none (B-18).
    @Test
    fun showsNotAvailableForAnExpiredProduct() = runTest {
        val expired = product(ProductStatus.EXPIRED, discountPercentage = null, currentPriceCents = null)
        val viewModel = viewModelFor(ApiResult.Success(expired))

        assertEquals(ProductDetailUiState.Expired("Brood"), viewModel.uiState.value)
    }

    // The API promises prices for every product that is not expired. When one is missing, the app and the server do
    // not fit together: the screen shows the general error and no half-filled price, and trying again cannot help.
    @Test
    fun showsAGeneralErrorWhenAnAvailableProductHasNoCurrentPrice() = runTest {
        val viewModel = viewModelFor(ApiResult.Success(product(currentPriceCents = null)))

        assertError(ErrorMessage(Res.string.common_error), canRetry = false, actual = viewModel.uiState.value)
    }

    @Test
    fun showsAGeneralErrorWhenAnAvailableProductHasNoDiscount() = runTest {
        val viewModel = viewModelFor(ApiResult.Success(product(discountPercentage = null)))

        assertError(ErrorMessage(Res.string.common_error), canRetry = false, actual = viewModel.uiState.value)
    }

    // #166 gives only EXPIRED its own state. A reserved or collected product is shown with its prices; reserving it
    // gives a 409, which US-05 handles.
    @Test
    fun showsAReservedProductWithItsPrices() = runTest {
        val viewModel = viewModelFor(ApiResult.Success(product(ProductStatus.RESERVED)))

        assertEquals(ProductDetailUiState.Available("Brood", 250, 30, 175), viewModel.uiState.value)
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
        val viewModel = ProductDetailViewModel(42, repository)
        assertIs<ProductDetailUiState.Error>(viewModel.uiState.value)

        repository.result = ApiResult.Success(product())
        viewModel.load()

        assertEquals(ProductDetailUiState.Available("Brood", 250, 30, 175), viewModel.uiState.value)
    }

    @Test
    fun showsLoadingWhileTheProductIsLoading() = runTest {
        val repository = GatedProductDetailRepository(product())
        val viewModel = ProductDetailViewModel(42, repository)

        assertEquals(ProductDetailUiState.Loading, viewModel.uiState.value)

        repository.release()

        assertEquals(ProductDetailUiState.Available("Brood", 250, 30, 175), viewModel.uiState.value)
    }

    // K-A1: the screen gets only the id of the route, so the ViewModel must load that product.
    @Test
    fun asksTheRepositoryForTheProductOfTheRoute() = runTest {
        val repository = FakeProductDetailRepository(ApiResult.Success(product()))

        ProductDetailViewModel(42, repository)

        assertEquals(listOf(42L), repository.requested)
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
