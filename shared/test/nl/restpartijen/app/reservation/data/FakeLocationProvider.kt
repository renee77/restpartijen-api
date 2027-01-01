package nl.restpartijen.app.reservation.data

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred

/**
 * A fake position of the device for the tests of Discover (US-04). A test can change [location] between two requests;
 * null means that the position is not available, as in the interface.
 *
 * After [hold], requests wait until [release], so a test can look at the state while the position is on its way.
 */
class FakeLocationProvider(var location: Coordinates? = null) : LocationProvider {
    /** How often the position was asked for. */
    var requests = 0
        private set

    /** How many requests were cancelled while they waited. */
    var cancelled = 0
        private set

    private var gate: CompletableDeferred<Unit>? = null

    override suspend fun currentLocation(): Coordinates? {
        requests++
        try {
            gate?.await()
        } catch (e: CancellationException) {
            cancelled++
            throw e
        }
        return location
    }

    fun hold() {
        gate = CompletableDeferred()
    }

    fun release() {
        gate?.complete(Unit)
        gate = null
    }
}

/**
 * The point that lies [meters] north of this one. Straight north every degree is equally long, so a test can choose a
 * distance without repeating the formula of distanceTo.
 */
fun Coordinates.north(meters: Double): Coordinates = copy(latitude = latitude + meters / METERS_PER_DEGREE)

// The circumference of the earth, with a radius of 6371 km, divided by 360.
private const val METERS_PER_DEGREE = 111_194.9266
