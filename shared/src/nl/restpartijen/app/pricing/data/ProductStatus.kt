package nl.restpartijen.app.pricing.data

/** The status of a product, as the API sends it (FTD v3 §9.5). A removed product is a 404, so it is not here. */
enum class ProductStatus { LISTED, RESERVED, COLLECTED, EXPIRED }
