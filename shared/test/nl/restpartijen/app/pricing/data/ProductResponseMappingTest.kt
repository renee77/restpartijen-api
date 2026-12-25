package nl.restpartijen.app.pricing.data

import nl.restpartijen.core.PickupWindowResponse
import nl.restpartijen.core.ProductCategory
import nl.restpartijen.core.ProductStatus
import nl.restpartijen.core.product.dto.ProductResponse
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

// The mapper of Productdetail (US-07): it only translates the answer of the API into the model of the app. The
// prices are the part with logic: the API sends euros as a Double, the model has whole cents.
class ProductResponseMappingTest {
    // An answer of the API; a test passes only the fields it is about. The other fields are not on this screen.
    private fun aResponse(
        originalPrice: Double = 2.5,
        discountPercentage: Int? = 30,
        currentPrice: Double? = 1.75,
        status: ProductStatus = ProductStatus.LISTED,
    ) = ProductResponse(
        id = 42,
        supplierId = 1,
        category = ProductCategory.FRESH,
        name = "Brood",
        barcode = null,
        originalPrice = originalPrice,
        bestBeforeAt = "2026-12-10T18:00:00Z",
        quantity = 3,
        status = status,
        pickupWindow = PickupWindowResponse(from = "2026-12-10T16:00:00Z", until = "2026-12-10T18:00:00Z"),
        allergens = emptySet(),
        discountPercentage = discountPercentage,
        currentPrice = currentPrice,
    )

    @Test
    fun keepsTheNameTheDiscountAndTheStatusAndTurnsThePricesIntoCents() {
        val expected = ProductDetail(
            name = "Brood",
            originalPriceCents = 250,
            discountPercentage = 30,
            currentPriceCents = 175,
            status = ProductStatus.LISTED,
            pickupFrom = "2026-12-10T16:00:00Z",
            pickupUntil = "2026-12-10T18:00:00Z",
        )

        assertEquals(expected, aResponse().toProductDetail())
    }

    // A Double cannot hold every price exactly: 1.15 * 100 is 114.99999999999999, so cutting off the decimals gives
    // 114 cents. The API gets these prices from whole cents, so rounding gives back exactly those cents.
    @Test
    fun roundsEurosToCentsInsteadOfCuttingOffTheDecimals() {
        val prices = listOf(1.15 to 115L, 0.29 to 29L, 4.35 to 435L)

        for ((euros, cents) in prices) {
            assertEquals(cents, aResponse(originalPrice = euros).toProductDetail().originalPriceCents, "$euros euro")
            assertEquals(cents, aResponse(currentPrice = euros).toProductDetail().currentPriceCents, "$euros euro")
        }
    }

    @Test
    fun turnsZeroAndALargeAmountIntoCents() {
        assertEquals(0L, aResponse(originalPrice = 0.0).toProductDetail().originalPriceCents)
        assertEquals(123456L, aResponse(originalPrice = 1234.56).toProductDetail().originalPriceCents)
    }

    // An expired product has no discount and no current price (FTD v3 B-18). The mapper keeps that as it is; the
    // ViewModel decides what it means for the screen.
    @Test
    fun keepsTheMissingPricesOfAnExpiredProductMissing() {
        val product = aResponse(discountPercentage = null, currentPrice = null, status = ProductStatus.EXPIRED)
            .toProductDetail()

        assertNull(product.discountPercentage)
        assertNull(product.currentPriceCents)
        assertEquals(250L, product.originalPriceCents)
        assertEquals(ProductStatus.EXPIRED, product.status)
    }
}
