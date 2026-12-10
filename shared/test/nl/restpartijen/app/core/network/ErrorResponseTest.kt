package nl.restpartijen.app.core.network

import kotlinx.serialization.json.Json
import nl.restpartijen.core.error.ErrorCode
import nl.restpartijen.core.error.ErrorResponse
import kotlin.test.Test
import kotlin.test.assertEquals

// The server sends one error shape for the whole API: { code, message, field? }
// (core/src/error/ErrorResponse.kt). These tests check that the app reads it.
class ErrorResponseTest {
    @Test
    fun readsAnErrorWithAField() {
        val body = """{"code":"VALIDATION_ERROR","message":"Quantity must be positive","field":"quantity"}"""

        val error = Json.decodeFromString<ErrorResponse>(body)

        assertEquals(ErrorResponse(ErrorCode.VALIDATION_ERROR, "Quantity must be positive", "quantity"), error)
    }

    @Test
    fun readsAnErrorWithoutAFieldAsNull() {
        // The server leaves out "field" when no single field caused the error.
        val body = """{"code":"NOT_FOUND","message":"Product not found"}"""

        val error = Json.decodeFromString<ErrorResponse>(body)

        assertEquals(ErrorResponse(ErrorCode.NOT_FOUND, "Product not found", field = null), error)
    }
}
