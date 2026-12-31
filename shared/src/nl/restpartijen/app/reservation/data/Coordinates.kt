package nl.restpartijen.app.reservation.data

import kotlin.math.PI
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

private const val EARTH_RADIUS_METERS = 6_371_000.0

/**
 * A place on earth, in degrees: of a supplier, or of the user. The position of the user stays in the memory of the
 * ViewModel: it is never saved, logged or sent to the API (FTD §15).
 */
data class Coordinates(val latitude: Double, val longitude: Double) {
    /** The distance to [other] in metres, in a straight line: the haversine formula, with the earth as a sphere. */
    fun distanceTo(other: Coordinates): Double {
        val halfLatitudes = radians(other.latitude - latitude) / 2
        val halfLongitudes = radians(other.longitude - longitude) / 2
        val h = sin(halfLatitudes).pow(2) +
            cos(radians(latitude)) * cos(radians(other.latitude)) * sin(halfLongitudes).pow(2)
        // Rounding can make h a fraction more than 1, and asin gives NaN for that.
        return 2 * EARTH_RADIUS_METERS * asin(sqrt(min(1.0, h)))
    }
}

private fun radians(degrees: Double): Double = degrees * PI / 180
