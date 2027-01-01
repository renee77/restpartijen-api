package nl.restpartijen.app.reservation.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import nl.restpartijen.app.core.theme.Spacing
import nl.restpartijen.app.reservation.data.Coordinates
import nl.restpartijen.app.reservation.data.SearchFilter

/**
 * The map view of Discover (US-04): the same filters and the same result as the list. Messages lie over the map instead
 * of replacing it, because building the map again takes seconds and loses the place the user was looking at.
 *
 * @param onSupplierSelect called with the id of a supplier with several products, and with null to close its panel
 * @param map draws the suppliers; a parameter, because the real map does not run in the UI tests
 */
@Composable
internal fun DiscoverMap(
    uiState: DiscoverUiState,
    languageTag: String,
    onFilterChange: (SearchFilter) -> Unit,
    onRetry: () -> Unit,
    onProductClick: (Long) -> Unit,
    locationPermission: LocationPermission,
    onSupplierSelect: (Long?) -> Unit,
    map: @Composable (List<SupplierMarker>, Coordinates?, (SupplierMarker) -> Unit) -> Unit,
) {
    val markers = remember(uiState.results) { uiState.markers }

    Column {
        SearchFilters(
            filter = uiState.filter,
            languageTag = languageTag,
            onFilterChange = onFilterChange,
            singleRow = true,
        )
        Box(modifier = Modifier.weight(1f)) {
            map(markers, uiState.userLocation) { marker ->
                // With one product there is nothing to choose, so its detail screen opens at once.
                val onlyProduct = marker.products.singleOrNull()
                if (onlyProduct != null) onProductClick(onlyProduct.id) else onSupplierSelect(marker.id)
            }
            // Scrolls, because in landscape the location card can be higher than the map.
            Column(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .verticalScroll(rememberScrollState())
                    .padding(Spacing.small),
                verticalArrangement = Arrangement.spacedBy(Spacing.small),
            ) {
                locationPermission.notice?.let { kind ->
                    LocationNotice(kind, locationPermission.onAsk, locationPermission.onNotNow)
                }
                if (markers.isEmpty()) {
                    Card(
                        modifier = Modifier.align(Alignment.CenterHorizontally),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    ) {
                        Box(modifier = Modifier.padding(Spacing.medium)) { NoProductsNotice(uiState.results, onRetry) }
                    }
                }
            }
        }
    }

    uiState.selectedSupplier?.let { supplier ->
        SupplierPanel(supplier, uiState.userLocation, languageTag, onProductClick, onClose = { onSupplierSelect(null) })
    }
}

/** What one supplier offers, in a sheet over the map. Swiping it down, a tap beside it and back all close it. */
@OptIn(ExperimentalMaterial3Api::class) // ModalBottomSheet
@Composable
private fun SupplierPanel(
    supplier: SupplierMarker,
    userLocation: Coordinates?,
    languageTag: String,
    onProductClick: (Long) -> Unit,
    onClose: () -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onClose,
        // Opens as high as its content: half open would cut off the first products in landscape.
        sheetState = rememberBottomSheetState(
            initialValue = SheetValue.Hidden,
            enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
        ),
        containerColor = MaterialTheme.colorScheme.background,
    ) {
        Text(
            text = supplier.name,
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.fillMaxWidth().padding(horizontal = Spacing.medium).semantics { heading() },
        )
        LazyColumn(
            contentPadding = PaddingValues(Spacing.medium),
            verticalArrangement = Arrangement.spacedBy(Spacing.small),
        ) {
            items(supplier.products, key = { it.id }) { product ->
                FoundProductCard(product, userLocation, languageTag, onClick = { onProductClick(product.id) })
            }
        }
    }
}
