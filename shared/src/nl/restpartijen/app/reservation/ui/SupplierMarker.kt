package nl.restpartijen.app.reservation.ui

import nl.restpartijen.app.reservation.data.Coordinates
import nl.restpartijen.app.reservation.data.FoundProduct

/**
 * One supplier on the map of Discover (US-04), with everything it offers in the current result.
 *
 * @property id the id of the supplier; two suppliers can have the same name
 * @property products what the supplier offers, in the order of the list; never empty
 */
data class SupplierMarker(val id: Long, val name: String, val location: Coordinates, val products: List<FoundProduct>)

/** Groups the search result per supplier for the map. Suppliers and products keep the order of the list. */
fun List<FoundProduct>.toSupplierMarkers(): List<SupplierMarker> = groupBy { it.supplierId }.map { (id, products) ->
    val first = products.first()
    SupplierMarker(id = id, name = first.supplierName, location = first.supplierLocation, products = products)
}
