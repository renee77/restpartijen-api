package nl.restpartijen.app.reservation.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import nl.restpartijen.app.core.theme.Spacing
import nl.restpartijen.app.core.ui.ErrorNotice
import nl.restpartijen.app.reservation.data.Coordinates
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.maplibre.compose.camera.CameraFit
import org.maplibre.compose.camera.CameraPosition
import org.maplibre.compose.camera.DpPadding
import org.maplibre.compose.map.MapState
import org.maplibre.compose.map.MaplibreMap
import org.maplibre.compose.map.rememberMapState
import org.maplibre.compose.overlay.MapOverlay
import org.maplibre.compose.overlay.include
import org.maplibre.compose.style.BaseStyle
import org.maplibre.compose.style.StyleLoadState
import org.maplibre.spatialk.geojson.BoundingBox
import org.maplibre.spatialk.geojson.Position
import shared.generated.resources.Res
import shared.generated.resources.discover_map_unavailable
import shared.generated.resources.discover_your_location
import shared.generated.resources.storefront

// The tile server (O-6): OpenFreeMap, without a key. It sees the IP address and which area the user looks at (FTD §15).
private const val LIGHT_STYLE = "https://tiles.openfreemap.org/styles/liberty"
private const val DARK_STYLE = "https://tiles.openfreemap.org/styles/dark"

// One supplier has no area to fit, so the map shows the streets around it.
private const val SINGLE_SUPPLIER_ZOOM = 14.0

private val ButtonRoom = 48.dp

// The button "List" floats over the bottom of the map; a supplier must not end up under it.
private val ViewButtonRoom = ViewButtonBottom + ViewButtonHeight + 24.dp

private val UserDotSize = 20.dp
private val UserDotBorder = 3.dp

/**
 * The map with a button per supplier (US-04, A-12). The only file that uses MapLibre. The buttons are ordinary Compose
 * buttons that the library keeps at their place on the map, so a screen reader finds them too (NFR-A7).
 *
 * @param markers the suppliers; when others come into the result or leave it, the map shows all of them again
 * @param userLocation where the user is, or null when that is not known: then there is no dot
 * @param onMarkerClick called with the supplier whose button is tapped
 */
@Composable
internal fun SupplierMap(
    markers: List<SupplierMarker>,
    userLocation: Coordinates?,
    onMarkerClick: (SupplierMarker) -> Unit,
) {
    // Saved, because the place on the map is saved per attempt: starting at 0 again would lose it.
    var attempt by rememberSaveable { mutableIntStateOf(0) }
    // MapLibre does not try a failed style again by itself, so a retry starts with a new map.
    key(attempt) { SupplierMap(markers, userLocation, onMarkerClick, onRetry = { attempt++ }) }
}

@Composable
private fun SupplierMap(
    markers: List<SupplierMarker>,
    userLocation: Coordinates?,
    onMarkerClick: (SupplierMarker) -> Unit,
    onRetry: () -> Unit,
) {
    // Follows the choice in the app, not the device (US-15).
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val mapState = rememberMapState(baseStyle = BaseStyle.Uri(if (isDark) DARK_STYLE else LIGHT_STYLE))

    // Saved, so a rotation or a visit to Product detail does not undo what the user did with the map.
    var shownSupplierIds by rememberSaveable { mutableStateOf(emptyList<Long>()) }
    LaunchedEffect(mapState, markers) {
        val supplierIds = markers.map { it.id }.sorted()
        if (markers.isEmpty() || supplierIds == shownSupplierIds) return@LaunchedEffect
        mapState.showAll(markers.map { it.location })
        shownSupplierIds = ArrayList(supplierIds)
    }

    Box(modifier = Modifier.fillMaxSize()) {
        MaplibreMap(state = mapState) {
            if (userLocation != null) {
                UserDot(Modifier.placedAt(userLocation.toPosition()))
            }
            markers.forEach { marker ->
                key(marker.id) {
                    FilledIconButton(
                        onClick = { onMarkerClick(marker) },
                        modifier = Modifier.placedAt(marker.location.toPosition()),
                    ) {
                        Icon(painterResource(Res.drawable.storefront), contentDescription = marker.name)
                    }
                }
            }
            // The names of the map makers, which their licence requires.
            include(MapOverlay.Default)
        }
        // Without suppliers DiscoverMap already shows why, and two errors at once would only confuse.
        if (mapState.style.loadState is StyleLoadState.Failed && markers.isNotEmpty()) {
            Card(
                modifier = Modifier.align(Alignment.Center).padding(Spacing.medium),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            ) {
                ErrorNotice(
                    message = stringResource(Res.string.discover_map_unavailable),
                    onRetry = onRetry,
                    modifier = Modifier.padding(Spacing.medium),
                )
            }
        }
    }
}

@Composable
private fun UserDot(modifier: Modifier) {
    val description = stringResource(Res.string.discover_your_location)
    Box(
        modifier = modifier
            .size(UserDotSize)
            .background(MaterialTheme.colorScheme.tertiary, CircleShape)
            .border(UserDotBorder, MaterialTheme.colorScheme.onTertiary, CircleShape)
            .semantics { contentDescription = description },
    )
}

private suspend fun MapState.showAll(locations: List<Coordinates>) {
    val single = locations.distinct().singleOrNull()
    if (single != null) {
        // Waits for the map, like fitCameraToBounds does by itself.
        awaitViewport()
        moveCamera(CameraPosition(center = single.toPosition(), zoom = SINGLE_SUPPLIER_ZOOM).toCameraUpdate())
        return
    }
    // Room for the buttons, which stick out around their place. In landscape the map is lower than the full room above
    // and below, and then it could not fit anything.
    val height = awaitViewport().size.height
    fitCameraToBounds(
        BoundingBox(
            west = locations.minOf { it.longitude },
            south = locations.minOf { it.latitude },
            east = locations.maxOf { it.longitude },
            north = locations.maxOf { it.latitude },
        ),
        CameraFit(
            margin = DpPadding(
                left = ButtonRoom,
                top = minOf(ButtonRoom, height / 4),
                right = ButtonRoom,
                bottom = minOf(ViewButtonRoom, height / 3),
            ),
        ),
    )
}

private fun Coordinates.toPosition() = Position(longitude = longitude, latitude = latitude)
