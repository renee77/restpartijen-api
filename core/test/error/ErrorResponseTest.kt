package nl.restpartijen.core.error

import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

// The server sends one error shape for the whole API: { code, message, field? }
// (ErrorResponse.kt). These tests check that the JSON is read into it, as the app does (ApiCall.kt in shared).
class ErrorResponseTest {
    @Test
    fun `an error with a field is read`() {
        val body = """{"code":"VALIDATION_ERROR","message":"Quantity must be positive","field":"quantity"}"""

        val error = Json.decodeFromString<ErrorResponse>(body)

        assertEquals(ErrorResponse(ErrorCode.VALIDATION_ERROR, "Quantity must be positive", "quantity"), error)
    }

    @Test
    fun `an error without a field reads the field as null`() {
        // The server sends "field": null when no single field caused the error; without the key it reads as null too.
        val body = """{"code":"NOT_FOUND","message":"Product not found"}"""

        val error = Json.decodeFromString<ErrorResponse>(body)

        assertEquals(ErrorResponse(ErrorCode.NOT_FOUND, "Product not found", field = null), error)
    }
}
