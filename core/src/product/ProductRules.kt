package nl.restpartijen.core.product

/**
 * The longest name or other text a product may have (§10.2). On the server it matches the varchar(255) columns in
 * ProductsTable; a longer text would fail on INSERT with a 500. The server checks it in the request and in the
 * barcode lookup (US-01, US-02); in core so the form of the app can check the same limit before sending.
 */
const val MAX_TEXT_LENGTH = 255

/** UPC-E (7) up to GTIN-14 (14), only the digits 0-9. */
private val BARCODE = Regex("[0-9]{7,14}")

/**
 * The one barcode rule (B-58, decision Eva 22 Oct), for the lookup and for POST and PUT on the server. In the lookup
 * the barcode becomes part of a URL, so the server checks it at that trust boundary. The app is to check the scan
 * with the same rule before the request, because the barcode goes into the path as it is (app FTD §10, not built
 * yet).
 */
fun isValidBarcode(barcode: String): Boolean = BARCODE.matches(barcode)
