package nl.restpartijen.app.reservation.data

import nl.restpartijen.app.core.network.ApiError
import nl.restpartijen.app.core.network.ApiResult

// The answers of the API that the reservations treat in their own way (FTD §11.2).
internal const val UNAUTHORIZED = 401
internal const val NOT_FOUND = 404
internal const val CONFLICT = 409
internal const val RULE_BROKEN = 422

/** The HTTP status of a failed call; null after a success, and when no answer came at all. */
internal val ApiResult<*>.status: Int?
    get() = ((this as? ApiResult.Failure)?.error as? ApiError.Http)?.status
