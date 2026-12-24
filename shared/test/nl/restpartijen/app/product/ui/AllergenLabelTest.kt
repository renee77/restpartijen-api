package nl.restpartijen.app.product.ui

import nl.restpartijen.core.Allergen
import kotlin.test.Test
import kotlin.test.assertEquals

class AllergenLabelTest {
    // Two allergens with the same name would be a copy-paste mistake that hides one of them from the supplier.
    @Test
    fun givesEveryAllergenItsOwnName() {
        val labels = Allergen.entries.map { it.label() }

        assertEquals(Allergen.entries.size, labels.distinct().size)
    }
}
