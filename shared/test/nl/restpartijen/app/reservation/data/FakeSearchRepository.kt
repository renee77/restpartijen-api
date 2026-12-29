package nl.restpartijen.app.reservation.data

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import nl.restpartijen.app.core.network.ApiError
import nl.restpartijen.app.core.network.ApiResult
import nl.restpartijen.core.ProductCategory

/**
 * A fake search for the tests of Discover (US-04). It filters [products] like the server does (ProductSearchService):
 * a product must pass every filter that is set, and the maximum price looks at the current price.
 *
 * A test can change [products] and [error] between two searches. After [hold], searches with that filter wait until
 * [release], so a test can look at the state while a search is running.
 */
class FakeSearchRepository(var products: List<FoundProduct> = emptyList()) : SearchRepository {
    /** The filter of every search, in order. */
    val requested = mutableListOf<SearchFilter>()

    /** The filters of the searches that were cancelled while they waited. */
    val cancelled = mutableListOf<SearchFilter>()

    /** When set, every search fails with this error. */
    var error: ApiError? = null

    private val gates = mutableMapOf<SearchFilter, CompletableDeferred<Unit>>()

    override suspend fun search(filter: SearchFilter): ApiResult<List<FoundProduct>> {
        requested += filter
        try {
            gates[filter]?.await()
        } catch (e: CancellationException) {
            cancelled += filter
            throw e
        }
        return error?.let { ApiResult.Failure(it) } ?: ApiResult.Success(products.filter { it.passes(filter) })
    }

    fun hold(filter: SearchFilter) {
        gates[filter] = CompletableDeferred()
    }

    fun release(filter: SearchFilter) {
        gates.remove(filter)?.complete(Unit)
    }

    private fun FoundProduct.passes(filter: SearchFilter): Boolean {
        val maxPriceCents = filter.maxPriceCents
        val minShelfLifeHours = filter.minShelfLifeHours
        return (filter.category == null || category == filter.category) &&
            (maxPriceCents == null || currentPriceCents <= maxPriceCents) &&
            (minShelfLifeHours == null || shelfLifeRemainingHours >= minShelfLifeHours)
    }
}

/** A product in the search result; a test only fills in what it is about. */
fun foundProduct(
    id: Long = 1,
    name: String = "Goudse kaas",
    category: ProductCategory = ProductCategory.FRESH,
    supplierId: Long = 1,
    supplierName: String = "Bakkerij Jansen",
    originalPriceCents: Long = 356,
    discountPercentage: Int = 30,
    currentPriceCents: Long = 249,
    shelfLifeRemainingHours: Long = 18,
    supplierLocation: Coordinates = Coordinates(latitude = 52.09, longitude = 5.12),
) = FoundProduct(
    id = id,
    name = name,
    category = category,
    supplierId = supplierId,
    supplierName = supplierName,
    originalPriceCents = originalPriceCents,
    discountPercentage = discountPercentage,
    currentPriceCents = currentPriceCents,
    shelfLifeRemainingHours = shelfLifeRemainingHours,
    supplierLocation = supplierLocation,
)
