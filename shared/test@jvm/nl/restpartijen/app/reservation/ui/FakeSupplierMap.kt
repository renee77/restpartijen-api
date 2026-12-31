package nl.restpartijen.app.reservation.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.Modifier
import nl.restpartijen.app.reservation.data.Coordinates

/**
 * A fake map for the tests of Discover (US-04): a text per marker that can be tapped. The real SupplierMap needs a
 * native library that the JVM tests do not have. It remembers what it was drawn with last.
 */
class FakeSupplierMap {
    var markers: List<SupplierMarker> = emptyList()
        private set
    var userLocation: Coordinates? = null
        private set

    /** How often the map came on the screen. More than once means that the real map would load again. */
    var created = 0
        private set

    /** How often the map left the screen. */
    var removed = 0
        private set

    /** The map to pass to the screen. */
    val content: @Composable (
        markers: List<SupplierMarker>,
        userLocation: Coordinates?,
        onMarkerClick: (SupplierMarker) -> Unit,
    ) -> Unit = { newMarkers, newUserLocation, onMarkerClick ->
        SideEffect {
            markers = newMarkers
            userLocation = newUserLocation
        }
        DisposableEffect(Unit) {
            created++
            onDispose { removed++ }
        }
        Column(modifier = Modifier.fillMaxSize()) {
            newMarkers.forEach { marker ->
                Text(markerText(marker.name), modifier = Modifier.clickable { onMarkerClick(marker) })
            }
        }
    }
}

/** The text of a marker on [FakeSupplierMap]. Not only the name, because that is also on the cards and the panel. */
fun markerText(supplierName: String): String = "Marker $supplierName"
