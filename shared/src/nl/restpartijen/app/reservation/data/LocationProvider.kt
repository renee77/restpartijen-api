package nl.restpartijen.app.reservation.data

/** Gives the position of the device (US-04, FTD §10). An interface, so tests can use a fixed position. */
interface LocationProvider {
    /**
     * Where the device is now, or null when that is not available: no permission, location turned off, no GPS, or no
     * answer in time. Never throws for those cases, because Discover works without a position too (FTD §8.7).
     */
    suspend fun currentLocation(): Coordinates?
}
