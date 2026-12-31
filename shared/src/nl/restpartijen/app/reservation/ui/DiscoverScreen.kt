package nl.restpartijen.app.reservation.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import nl.restpartijen.app.core.theme.Spacing
import nl.restpartijen.app.core.ui.ErrorNotice
import nl.restpartijen.app.core.ui.LoadingIndicator
import nl.restpartijen.app.core.ui.formatDistance
import nl.restpartijen.app.core.ui.formatPrice
import nl.restpartijen.app.core.ui.label
import nl.restpartijen.app.reservation.data.Coordinates
import nl.restpartijen.app.reservation.data.FoundProduct
import nl.restpartijen.app.reservation.data.SearchFilter
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import shared.generated.resources.Res
import shared.generated.resources.discover_days_left
import shared.generated.resources.discover_discount
import shared.generated.resources.discover_distance
import shared.generated.resources.discover_distance_below_1_km
import shared.generated.resources.discover_empty
import shared.generated.resources.discover_hours_left
import shared.generated.resources.discover_original_price
import shared.generated.resources.discover_show_list
import shared.generated.resources.discover_show_map
import shared.generated.resources.list
import shared.generated.resources.map

internal const val HOURS_PER_DAY = 24

// Up to two days the exact number of hours matters; after that whole days are easier to read.
private const val SHOW_DAYS_FROM_HOURS = 2 * HOURS_PER_DAY

private const val METERS_PER_KM = 1000

// Above the line with the names of the map makers, which must stay readable.
internal val ViewButtonBottom = 64.dp

// Landscape on a phone: there the button goes to the bottom, or it would cover the filters above the map. On the map it
// also goes to the side, next to the logo of the map: in the middle it would cover the suppliers.
private val LowScreen = 300.dp
private val MapLogoWidth = 104.dp

// The height of an ExtendedFloatingActionButton in Material 3.
internal val ViewButtonHeight = 56.dp

/**
 * The Discover screen (US-04, FTD §5.3): the products that can be reserved now, in a list or on a map, with filters on
 * category, maximum price and minimum shelf life. Open to everyone, also without a login.
 *
 * @param onProductClick opens Product detail of the product with this id (K-A1)
 * @param locationPermission whether the app may use the location, and what to tell the user about it
 * @param onRefreshFailed tells the user that the list may be out of date; the navigation has the snackbar for that
 * @param map draws the suppliers on a map; only a test passes its own
 */
@Composable
fun DiscoverScreen(
    onProductClick: (Long) -> Unit,
    locationPermission: LocationPermission = LocationPermission(isGranted = false),
    onRefreshFailed: () -> Unit = {},
    map: @Composable (
        markers: List<SupplierMarker>,
        userLocation: Coordinates?,
        onMarkerClick: (SupplierMarker) -> Unit,
    ) -> Unit = { markers, userLocation, onMarkerClick -> SupplierMap(markers, userLocation, onMarkerClick) },
) {
    val viewModel = koinViewModel<DiscoverViewModel>()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    // Runs each time the screen is shown: at the start, back from Product detail, and after a rotation.
    LaunchedEffect(viewModel) { viewModel.onShown() }
    val currentOnRefreshFailed by rememberUpdatedState(onRefreshFailed)
    LaunchedEffect(uiState.refreshFailed) {
        if (uiState.refreshFailed) {
            currentOnRefreshFailed()
            viewModel.refreshFailureShown()
        }
    }
    // Also when the user gives the permission, or comes back to the open app: the location may be turned on by then.
    LifecycleResumeEffect(viewModel, locationPermission.isGranted) {
        if (locationPermission.isGranted) viewModel.onLocationAllowed()
        onPauseOrDispose {}
    }

    DiscoverContent(
        uiState = uiState,
        onFilterChange = viewModel::changeFilter,
        onRetry = viewModel::load,
        onProductClick = onProductClick,
        locationPermission = locationPermission,
        onViewChange = viewModel::changeView,
        onSupplierSelect = viewModel::selectSupplier,
        map = map,
    )
}

/**
 * Draws [uiState]; it has no state of the search itself, so a test can pass in any state.
 *
 * @param onFilterChange called with the whole new filter when the user changes one part of it
 * @param onRetry searches again; only offered when the error allows it ([SearchResults.Error.canRetry])
 * @param onProductClick called with the id of the product whose card is tapped
 * @param locationPermission its notice, if any, shows between the filters and the results
 * @param onViewChange called with true for the map and false for the list
 * @param onSupplierSelect called with the supplier whose panel must open on the map, or null to close it
 * @param map draws the suppliers on a map; a parameter, because the real map does not run in the UI tests
 */
@Composable
fun DiscoverContent(
    uiState: DiscoverUiState,
    onFilterChange: (SearchFilter) -> Unit,
    onRetry: () -> Unit,
    onProductClick: (Long) -> Unit,
    locationPermission: LocationPermission = LocationPermission(isGranted = false),
    onViewChange: (showMap: Boolean) -> Unit = {},
    onSupplierSelect: (Long?) -> Unit = {},
    map: @Composable (
        markers: List<SupplierMarker>,
        userLocation: Coordinates?,
        onMarkerClick: (SupplierMarker) -> Unit,
    ) -> Unit = { markers, userLocation, onMarkerClick -> SupplierMap(markers, userLocation, onMarkerClick) },
) {
    // The prices follow the language of the device, like the texts from strings.xml.
    val languageTag = LocalLocale.current.toLanguageTag()

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isLow = maxHeight < LowScreen
        val beside = isLow && uiState.showMap
        val buttonPlace = Modifier
            .align(if (beside) Alignment.BottomStart else Alignment.BottomCenter)
            .padding(
                start = if (beside) MapLogoWidth else 0.dp,
                bottom = if (isLow) Spacing.small else ViewButtonBottom,
            )
        if (uiState.showMap) {
            DiscoverMap(
                uiState = uiState,
                languageTag = languageTag,
                onFilterChange = onFilterChange,
                onRetry = onRetry,
                onProductClick = onProductClick,
                locationPermission = locationPermission,
                onSupplierSelect = onSupplierSelect,
                map = map,
            )
        } else {
            DiscoverList(uiState, languageTag, onFilterChange, onRetry, onProductClick, locationPermission)
        }
        ViewButton(showMap = uiState.showMap, onViewChange = onViewChange, modifier = buttonPlace)
    }
}

/** Switches to the other view. Floats, because a fixed row would cost height that landscape does not have. */
@Composable
private fun ViewButton(showMap: Boolean, onViewChange: (showMap: Boolean) -> Unit, modifier: Modifier) {
    val name = stringResource(if (showMap) Res.string.discover_show_list else Res.string.discover_show_map)
    ExtendedFloatingActionButton(
        text = { Text(name) },
        // The description is on the icon: this button hides its text from screen readers.
        icon = {
            Icon(painterResource(if (showMap) Res.drawable.list else Res.drawable.map), contentDescription = name)
        },
        onClick = { onViewChange(!showMap) },
        modifier = modifier,
    )
}

/**
 * Everything is in one list, with the filters as its first item: in landscape there is little height, and this way the
 * filters scroll away.
 */
@Composable
private fun DiscoverList(
    uiState: DiscoverUiState,
    languageTag: String,
    onFilterChange: (SearchFilter) -> Unit,
    onRetry: () -> Unit,
    onProductClick: (Long) -> Unit,
    locationPermission: LocationPermission,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        // Room at the end, so the last product can scroll out from under the button.
        contentPadding = PaddingValues(
            start = Spacing.medium,
            top = Spacing.medium,
            end = Spacing.medium,
            bottom = ViewButtonBottom + ViewButtonHeight + Spacing.medium,
        ),
        verticalArrangement = Arrangement.spacedBy(Spacing.small),
    ) {
        item { SearchFilters(filter = uiState.filter, languageTag = languageTag, onFilterChange = onFilterChange) }

        locationPermission.notice?.let { kind ->
            item { LocationNotice(kind, locationPermission.onAsk, locationPermission.onNotNow) }
        }

        val products = (uiState.results as? SearchResults.Found)?.products.orEmpty()
        if (products.isEmpty()) item { NoProductsNotice(uiState.results, onRetry) }
        items(products, key = { it.id }) { product ->
            FoundProductCard(product, uiState.userLocation, languageTag, onClick = { onProductClick(product.id) })
        }
    }
}

/** Why there are no products to show, on the list and on the map: still loading, an error, or nothing matches. */
@Composable
internal fun NoProductsNotice(results: SearchResults, onRetry: () -> Unit) {
    when (results) {
        SearchResults.Loading -> LoadingIndicator(modifier = Modifier.padding(Spacing.large))

        is SearchResults.Error -> ErrorNotice(
            message = stringResource(results.message.text),
            onRetry = if (results.canRetry) onRetry else null,
            modifier = Modifier.fillMaxWidth().padding(Spacing.medium),
        )

        is SearchResults.Found -> Text(stringResource(Res.string.discover_empty))
    }
}

/** One product: what it is and who offers it on the left, the prices on the right. */
@Composable
internal fun FoundProductCard(
    product: FoundProduct,
    userLocation: Coordinates?,
    languageTag: String,
    onClick: () -> Unit,
) {
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
        Row(
            modifier = Modifier.padding(Spacing.medium),
            horizontalArrangement = Arrangement.spacedBy(Spacing.medium),
        ) {
            // Takes the width the prices leave, so a long name cannot push them off the card.
            Column(modifier = Modifier.weight(1f)) {
                Text(text = product.name, style = MaterialTheme.typography.titleMedium)
                Text(text = stringResource(product.category.label), style = MaterialTheme.typography.bodyMedium)
                Text(text = product.supplierName, style = MaterialTheme.typography.bodyMedium)
                if (userLocation != null) {
                    Text(
                        text = distanceText(userLocation.distanceTo(product.supplierLocation), languageTag),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
                Text(
                    text = shelfLifeText(product.shelfLifeRemainingHours),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            ProductPrices(product, languageTag)
        }
    }
}

/** The current price and, only when there is a discount, the discount and the old price above it. */
@Composable
private fun ProductPrices(product: FoundProduct, languageTag: String) {
    Column(horizontalAlignment = Alignment.End) {
        if (product.discountPercentage > 0) {
            Text(
                text = stringResource(Res.string.discover_discount, product.discountPercentage),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
            )
            val originalPrice = formatPrice(product.originalPriceCents, languageTag)
            val originalPriceDescription = stringResource(Res.string.discover_original_price, originalPrice)
            Text(
                text = originalPrice,
                // A screen reader does not mention the line through the price.
                modifier = Modifier.semantics { contentDescription = originalPriceDescription },
                style = MaterialTheme.typography.bodyMedium,
                textDecoration = TextDecoration.LineThrough,
            )
        }
        Text(
            text = formatPrice(product.currentPriceCents, languageTag),
            style = MaterialTheme.typography.titleMedium,
        )
    }
}

/** How long a product still keeps: in hours below two days, and in whole days, rounded down, from there. */
@Composable
private fun shelfLifeText(remainingHours: Long): String {
    val hours = remainingHours.toInt()
    if (hours < SHOW_DAYS_FROM_HOURS) return pluralStringResource(Res.plurals.discover_hours_left, hours, hours)

    val days = hours / HOURS_PER_DAY
    return pluralStringResource(Res.plurals.discover_days_left, days, days)
}

/** How far away the supplier is. Below one kilometre no number: an approximate position is not that precise. */
@Composable
private fun distanceText(meters: Double, languageTag: String): String = if (meters < METERS_PER_KM) {
    stringResource(Res.string.discover_distance_below_1_km)
} else {
    stringResource(Res.string.discover_distance, formatDistance(meters, languageTag))
}
