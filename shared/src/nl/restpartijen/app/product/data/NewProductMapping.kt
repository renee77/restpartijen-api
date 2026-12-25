package nl.restpartijen.app.product.data

import nl.restpartijen.core.product.dto.PlaceProductRequest

/**
 * Turns the product the supplier filled in into the body of POST /products (US-01, #158). It only translates; the
 * HttpClient makes JSON of the result (ContentNegotiation). PlaceProductRequest comes from core, the class the server
 * reads the body with (A-37), so app and server cannot disagree about its shape.
 *
 * The price goes from whole cents back to euros, because the API works in euros (FTD §11.1, FTD v3 B-25). Dividing
 * by 100.0 keeps it a Double: dividing by 100 would divide two whole numbers and make 29 cents 0. No rounding is
 * needed: the nearest Double to 0.29 is what the API reads for "0.29", and eurosToCents gives 29 back.
 * Only the app converts this way, so the rule lives here and not in core.
 */
fun NewProduct.toPlaceProductRequest(): PlaceProductRequest = PlaceProductRequest(
    category = category,
    name = name,
    originalPrice = originalPriceCents / 100.0,
    bestBeforeAt = bestBeforeAt,
    quantity = quantity,
    barcode = barcode,
    allergens = allergens,
)
