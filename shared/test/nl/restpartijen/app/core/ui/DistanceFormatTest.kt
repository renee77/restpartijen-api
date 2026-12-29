package nl.restpartijen.app.core.ui

import kotlin.test.Test
import kotlin.test.assertEquals

// The distance on a card of Discover (US-04, #164). Below 1 km the card has its own text, so formatDistance is only
// called from 1000 metres. No test uses an exact half such as 2350: a Double cannot hold every half exactly.
class DistanceFormatTest {
    @Test
    fun usesADecimalCommaInDutch() {
        assertEquals("2,3 km", formatDistance(2300.0, "nl"))
    }

    @Test
    fun usesADecimalPointInEnglish() {
        assertEquals("2.3 km", formatDistance(2300.0, "en"))
    }

    @Test
    fun theRegionDoesNotChangeTheNotation() {
        assertEquals("2,3 km", formatDistance(2300.0, "nl-NL"))
        assertEquals("2.3 km", formatDistance(2300.0, "en-US"))
    }

    // Like formatPrice: every language without its own strings.xml gets the English texts.
    @Test
    fun aGermanDeviceGetsTheEnglishNotation() {
        assertEquals("2.3 km", formatDistance(2300.0, "de"))
    }

    // The lower edge. The zero stays, so the user sees that it is not rounded to whole kilometres.
    @Test
    fun oneKilometerKeepsItsDecimal() {
        assertEquals("1,0 km", formatDistance(1000.0, "nl"))
        assertEquals("1.0 km", formatDistance(1000.0, "en"))
    }

    @Test
    fun roundsToTheNearestDecimalBelow10Kilometers() {
        assertEquals("2.3 km", formatDistance(2349.0, "en"))
        assertEquals("2.4 km", formatDistance(2351.0, "en"))
        assertEquals("9.9 km", formatDistance(9949.0, "en"))
    }

    // Still below 10 km, but one decimal would give "10.0 km".
    @Test
    fun aDistanceThatRoundsTo10KilometersHasNoDecimal() {
        assertEquals("10 km", formatDistance(9951.0, "en"))
        assertEquals("10 km", formatDistance(9999.0, "nl"))
    }

    @Test
    fun showsWholeKilometersFrom10Kilometers() {
        assertEquals("10 km", formatDistance(10_000.0, "nl"))
        assertEquals("10 km", formatDistance(10_000.0, "en"))
    }

    @Test
    fun roundsToTheNearestKilometerFrom10Kilometers() {
        assertEquals("12 km", formatDistance(12_499.0, "en"))
        assertEquals("13 km", formatDistance(12_501.0, "en"))
    }
}
