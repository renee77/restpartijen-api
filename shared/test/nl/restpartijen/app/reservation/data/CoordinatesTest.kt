package nl.restpartijen.app.reservation.data

import kotlin.test.Test
import kotlin.test.assertEquals

// The distance on a card of Discover (US-04, #164): in metres, in a straight line over the earth.
class CoordinatesTest {
    private val amsterdam = Coordinates(latitude = 52.3731, longitude = 4.8922)
    private val rotterdam = Coordinates(latitude = 51.9225, longitude = 4.4792)

    // About 57.5 km in a straight line. The margin leaves room for rounding, not for another formula.
    @Test
    fun givesTheDistanceBetweenTwoCities() {
        assertEquals(57_485.0, amsterdam.distanceTo(rotterdam), absoluteTolerance = 10.0)
    }

    @Test
    fun theSamePointIsZeroMetersAway() {
        assertEquals(0.0, amsterdam.distanceTo(amsterdam), absoluteTolerance = 0.001)
    }

    @Test
    fun bothDirectionsAreEquallyFar() {
        assertEquals(amsterdam.distanceTo(rotterdam), rotterdam.distanceTo(amsterdam), absoluteTolerance = 0.001)
    }

    // One degree of latitude is equally long everywhere. This also catches latitude and longitude being swapped,
    // together with the next test.
    @Test
    fun oneDegreeNorthIsAbout111Kilometers() {
        val start = Coordinates(latitude = 60.0, longitude = 5.0)

        assertEquals(111_195.0, start.distanceTo(Coordinates(61.0, 5.0)), absoluteTolerance = 1.0)
    }

    // The meridians come together towards the poles: at 60 degrees north a degree east is only half as long.
    @Test
    fun oneDegreeEastIsShorterFarFromTheEquator() {
        val start = Coordinates(latitude = 60.0, longitude = 5.0)

        assertEquals(55_597.0, start.distanceTo(Coordinates(60.0, 6.0)), absoluteTolerance = 1.0)
    }

    // Suppliers are often close by, so a short distance must not disappear in rounding.
    @Test
    fun aShortDistanceIsPrecise() {
        assertEquals(50.0, amsterdam.distanceTo(amsterdam.north(50.0)), absoluteTolerance = 0.1)
    }
}
