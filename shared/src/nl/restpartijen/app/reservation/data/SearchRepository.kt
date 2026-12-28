package nl.restpartijen.app.reservation.data

import nl.restpartijen.app.core.network.ApiResult

/** Searches the products that can be reserved now (US-04). An interface, so tests can use a fake one. */
interface SearchRepository {
    /** The products that match [filter], in the order of the server: the shortest shelf life first. */
    suspend fun search(filter: SearchFilter): ApiResult<List<FoundProduct>>
}
