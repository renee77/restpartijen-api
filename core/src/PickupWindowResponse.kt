package nl.restpartijen.core

import kotlinx.serialization.Serializable

/**
 * The pickup window in a response, { "from": ..., "until": ... }: the same shape in a product of F1 and in a search
 * result of F2 (FTD §10.1). One class for both, here in the root of core next to the enums, because the features
 * do not import each other (GI-5).
 *
 * The service derives the window from the opening hours, so there is no request counterpart (US-10).
 *
 * @property from the start of the window, as an ISO-8601 instant
 * @property until the end of the window, as an ISO-8601 instant
 */
@Serializable
data class PickupWindowResponse(val from: String, val until: String)
