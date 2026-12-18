package nl.restpartijen.app.product.ui

import nl.restpartijen.core.ProductStatus
import shared.generated.resources.Res
import shared.generated.resources.supplier_offer_status_listed
import shared.generated.resources.supplier_offer_status_reserved
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class SupplierOfferStatusLabelTest {
    @Test
    fun aListedProductIsLabelledAvailable() {
        assertEquals(Res.string.supplier_offer_status_listed, ProductStatus.LISTED.statusLabel())
    }

    @Test
    fun aReservedProductIsLabelledReserved() {
        assertEquals(Res.string.supplier_offer_status_reserved, ProductStatus.RESERVED.statusLabel())
    }

    // The server leaves these out of My offer; should one arrive anyway, its card shows no label.
    @Test
    fun theEndStatesGetNoLabel() {
        assertNull(ProductStatus.COLLECTED.statusLabel())
        assertNull(ProductStatus.EXPIRED.statusLabel())
        assertNull(ProductStatus.REMOVED.statusLabel())
    }
}
