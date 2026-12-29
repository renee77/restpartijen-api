package nl.restpartijen.app.reservation.ui

import nl.restpartijen.app.core.error.ErrorMessage
import nl.restpartijen.app.reservation.data.Coordinates
import nl.restpartijen.app.reservation.data.FoundProduct
import nl.restpartijen.app.reservation.data.foundProduct
import shared.generated.resources.Res
import shared.generated.resources.error_network
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

// How the products of a search become the markers on the map of Discover (US-04, #164): one per supplier.
class SupplierMarkerTest {
    private val utrecht = Coordinates(latitude = 52.0907, longitude = 5.1214)
    private val amsterdam = Coordinates(latitude = 52.3731, longitude = 4.8922)

    // The products of the bakery are not next to each other in the list, and its id is the higher one. So this also sees
    // that the suppliers and the products keep the order of the list.
    @Test
    fun givesOneMarkerPerSupplierWithAllItsProducts() {
        // Arrange
        val bread = foundProduct(
            id = 5,
            name = "Brood",
            supplierId = 8,
            supplierName = "Bakkerij Jansen",
            supplierLocation = utrecht,
        )
        val peas = foundProduct(
            id = 3,
            name = "Doperwten",
            supplierId = 7,
            supplierName = "De Vriezer",
            supplierLocation = amsterdam,
        )
        val cake = bread.copy(id = 1, name = "Appeltaart")

        // Act
        val markers = listOf(bread, peas, cake).toSupplierMarkers()

        // Assert
        val expected = listOf(
            SupplierMarker(id = 8, name = "Bakkerij Jansen", location = utrecht, products = listOf(bread, cake)),
            SupplierMarker(id = 7, name = "De Vriezer", location = amsterdam, products = listOf(peas)),
        )
        assertEquals(expected, markers)
    }

    // Two branches of one shop can have the same name, so the name does not say which supplier it is.
    @Test
    fun suppliersWithTheSameNameStayApart() {
        // Arrange
        val inUtrecht = foundProduct(id = 1, supplierId = 7, supplierName = "Jansen", supplierLocation = utrecht)
        val inAmsterdam = foundProduct(id = 2, supplierId = 8, supplierName = "Jansen", supplierLocation = amsterdam)

        // Act
        val markers = listOf(inUtrecht, inAmsterdam).toSupplierMarkers()

        // Assert
        val expected = listOf(
            SupplierMarker(id = 7, name = "Jansen", location = utrecht, products = listOf(inUtrecht)),
            SupplierMarker(id = 8, name = "Jansen", location = amsterdam, products = listOf(inAmsterdam)),
        )
        assertEquals(expected, markers)
    }

    @Test
    fun anEmptyListGivesNoMarkers() {
        assertEquals(emptyList(), foundNothing.toSupplierMarkers())
    }

    // The map stays on the screen while there is no list, so the state must have an answer then too.
    @Test
    fun theStateHasNoMarkersWithoutAList() {
        // Arrange
        val withoutList = listOf(
            SearchResults.Loading,
            SearchResults.Error(ErrorMessage(Res.string.error_network), canRetry = true),
            SearchResults.Found(foundNothing),
        )

        withoutList.forEach { results ->
            // Act
            val uiState = DiscoverUiState(results = results, showMap = true, selectedSupplierId = 1)

            // Assert
            assertEquals(emptyList(), uiState.markers)
            assertNull(uiState.selectedSupplier)
        }
    }

    private val foundNothing = emptyList<FoundProduct>()
}
