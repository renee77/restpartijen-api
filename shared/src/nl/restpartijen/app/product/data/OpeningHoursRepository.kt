package nl.restpartijen.app.product.data

import nl.restpartijen.app.core.network.ApiResult

/**
 * The opening hours of a supplier (US-10). A ViewModel only knows this interface, so its test can use a fake
 * (FTD §8.2).
 */
interface OpeningHoursRepository {
    /**
     * Asks the API for the week of the supplier with [supplierId]: the open days, from Monday to Sunday. A day that is
     * not in the list is closed, so a supplier without opening hours gives an empty list. An unknown supplier, or an
     * error of the API or the network, is a Failure, not an exception (A-22).
     */
    suspend fun getOpeningHours(supplierId: Long): ApiResult<List<OpeningHours>>

    /**
     * Replaces the whole week of the supplier with [supplierId] by [week]. A day that is not in [week] is closed
     * afterwards, so always pass every open day and not only the changed one. The API refuses an empty week and a
     * closing time that is not after the opening time with a 422. That, or an error of the network, is a Failure, not
     * an exception (A-22).
     */
    suspend fun saveOpeningHours(supplierId: Long, week: List<OpeningHours>): ApiResult<Unit>
}
