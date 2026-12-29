package nl.restpartijen.app.reservation.data

import android.content.Context
import com.google.android.gms.common.api.ApiException
import com.google.android.gms.location.CurrentLocationRequest
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull

private const val MAX_WAIT_MILLIS = 10_000L
private const val MAX_AGE_MILLIS = 5 * 60 * 1000L

/** [LocationProvider] on the FusedLocationProviderClient of Google Play services (A-12). */
class FusedLocationProvider(context: Context) : LocationProvider {
    private val client = LocationServices.getFusedLocationProviderClient(context)

    // High accuracy, because "balanced" does not use the GPS: a device without location from Wi-Fi then gives nothing.
    // It is one request, so it costs little battery. A position of a few minutes old is good enough for kilometres.
    private val request = CurrentLocationRequest.Builder()
        .setPriority(Priority.PRIORITY_HIGH_ACCURACY)
        .setDurationMillis(MAX_WAIT_MILLIS)
        .setMaxUpdateAgeMillis(MAX_AGE_MILLIS)
        .build()

    @OptIn(ExperimentalCoroutinesApi::class) // await with a token: leaving Discover also stops the request itself.
    override suspend fun currentLocation(): Coordinates? = try {
        val cancellation = CancellationTokenSource()
        // Our own limit as well, for a device on which Play services never answers.
        withTimeoutOrNull(MAX_WAIT_MILLIS) {
            client.getCurrentLocation(request, cancellation.token).await(cancellation)
        }?.let { Coordinates(it.latitude, it.longitude) }
    } catch (_: SecurityException) {
        // No permission, or the user just withdrew it.
        null
    } catch (_: ApiException) {
        // No Google Play services, or they could not give a position.
        null
    } catch (_: UnsupportedOperationException) {
        // Google Play services are too old for this request.
        null
    }
}
