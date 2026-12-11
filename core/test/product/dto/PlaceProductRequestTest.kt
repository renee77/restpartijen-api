package nl.restpartijen.core.product.dto

import kotlinx.datetime.LocalDate
import kotlinx.serialization.json.Json
import nl.restpartijen.core.Allergen
import kotlin.test.Test
import kotlin.test.assertEquals

/** The request for POST /api/v1/products: the JSON the app sends is read into a request on the server. */
class PlaceProductRequestTest {
    @Test
    fun `JSON with an ISO date and allergen names is read into a request`() {
        // Arrange
        val json = """
            {"category": "FRESH", "name": "Volkoren brood", "originalPrice": 3.49,
             "bestBeforeAt": "2026-10-04", "quantity": 2, "allergens": ["MILK"]}
        """

        // Act
        val request = Json.decodeFromString<PlaceProductRequest>(json)

        // Assert
        assertEquals(LocalDate(2026, 10, 4), request.bestBeforeAt)
        assertEquals(setOf(Allergen.MILK), request.allergens)
    }
}
