package nl.restpartijen.core

import kotlin.math.roundToLong

/**
 * The one conversion from an amount in euros, as the API sends and receives it, to whole cents (B-25). The server
 * uses it for a request or a query parameter (Money.fromEuros), the app for every price in a response.
 *
 * Rounds to the nearest cent and never cuts off: a Double cannot hold every amount exactly, so 0.29 * 100 is
 * 28.999999999999996, which cutting off would turn into 28 cents. This is another rule than the discount, which the
 * server always rounds down (§9.4).
 *
 * @throws IllegalArgumentException when [euros] is not a finite number
 */
fun eurosToCents(euros: Double): Long {
    require(euros.isFinite()) { "The number must be finite" }
    return (euros * 100).roundToLong()
}
