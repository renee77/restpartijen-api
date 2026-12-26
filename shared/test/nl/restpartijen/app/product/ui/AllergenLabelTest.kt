package nl.restpartijen.app.product.ui

import nl.restpartijen.core.Allergen
import kotlin.test.Test
import kotlin.test.assertEquals

class AllergenLabelTest {
    // A mixed-up name, such as nuts for peanuts, would tell the supplier the wrong allergen. The key of each text is
    // the name of its allergen, so comparing the two finds every mix-up.
    @Test
    fun givesEveryAllergenItsOwnName() {
        val expected = Allergen.entries.map { "allergen_${it.name.lowercase()}" }

        assertEquals(expected, Allergen.entries.map { it.label().key })
    }
}
