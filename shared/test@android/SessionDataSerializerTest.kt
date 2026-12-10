import androidx.datastore.core.CorruptionException
import kotlinx.coroutines.runBlocking
import nl.restpartijen.app.core.model.Role
import nl.restpartijen.app.core.model.Session
import nl.restpartijen.app.core.session.SessionData
import nl.restpartijen.app.core.session.SessionDataSerializer
import nl.restpartijen.app.core.session.toData
import nl.restpartijen.app.core.session.toSessionOrNull
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull

class SessionDataSerializerTest {
    private val testDataSupplier = SessionData(
        token = "test-token",
        role = Role.SUPPLIER.toString(),
        supplierId = 1234L,
    )

    private val testDataCollector = SessionData(
        token = "test-token",
        role = Role.COLLECTOR.toString(),
    )

    private val testDataFakeRole = SessionData(
        token = "fake-test-token",
        role = "FAKE_ROLE",
    )

    // Writes the record to bytes and reads it back, the way the DataStore does.
    private fun roundTrip(data: SessionData): SessionData {
        val output = ByteArrayOutputStream()
        runBlocking { SessionDataSerializer.writeTo(data, output) }
        return runBlocking { SessionDataSerializer.readFrom(ByteArrayInputStream(output.toByteArray())) }
    }

    @Test
    fun roundTripKeepsToken() {
        // Write the test data to a byte array output stream
        val output = ByteArrayOutputStream()
        // Use runBlocking to call the suspend function writeTo
        runBlocking {
            SessionDataSerializer.writeTo(testDataSupplier, output)
        }

        // Create an input stream from the output byte array
        val input = ByteArrayInputStream(output.toByteArray())
        // Use runBlocking to call the suspend function readFrom
        val result = runBlocking {
            SessionDataSerializer.readFrom(input)
        }

        assertEquals(testDataSupplier.token, result.token)
    }

    @Test
    fun roundTripKeepsRole() {
        val output = ByteArrayOutputStream()
        runBlocking {
            SessionDataSerializer.writeTo(testDataSupplier, output)
        }

        val input = ByteArrayInputStream(output.toByteArray())
        val result = runBlocking {
            SessionDataSerializer.readFrom(input)
        }

        assertEquals(testDataSupplier.role, result.role)
    }

    @Test
    fun roundTripKeepsNullSupplierIdAsNull() {
        val output = ByteArrayOutputStream()
        runBlocking {
            SessionDataSerializer.writeTo(testDataCollector, output)
        }

        val input = ByteArrayInputStream(output.toByteArray())
        val result = runBlocking {
            SessionDataSerializer.readFrom(input)
        }

        assertNull(result.supplierId)
    }

    @Test
    fun emptyDefaultMeansNoSession() {
        val result = SessionDataSerializer.defaultValue
        assertNull(result.token)
        assertNull(result.role)
        assertNull(result.supplierId)
    }

    @Test
    fun invalidBytesThrowCorruptionException() {
        val invalidBytes = "dit-is-geen-json".toByteArray()
        val input = ByteArrayInputStream(invalidBytes)

        assertFailsWith<CorruptionException> {
            runBlocking {
                SessionDataSerializer.readFrom(input)
            }
        }
    }

    @Test
    fun halfFilledRecordThrowsCorruptionException() {
        val incompleteJson = """{"role":null,"supplierId":1234}"""
        val input = ByteArrayInputStream(incompleteJson.toByteArray())

        assertFailsWith<CorruptionException> {
            runBlocking {
                SessionDataSerializer.readFrom(input)
            }
        }
    }

    @Test
    fun unknownRoleIsReadButGivesNoSession() {
        val output = ByteArrayOutputStream()
        runBlocking {
            SessionDataSerializer.writeTo(testDataFakeRole, output)
        }

        val input = ByteArrayInputStream(output.toByteArray())
        val result = runBlocking {
            SessionDataSerializer.readFrom(input)
        }

        assertEquals("FAKE_ROLE", result.role)
        val session = result.toSessionOrNull()
        assertNull(session)
    }

    @Test
    fun roundTripKeepsSupplierId() {
        val result = roundTrip(testDataSupplier)

        assertEquals(1234L, result.supplierId)
    }

    @Test
    fun supplierSessionKeepsItsSupplierIdThroughTheFile() {
        val session = Session("test-token", Role.SUPPLIER, 1234L)

        val result = roundTrip(session.toData())

        assertEquals(session, result.toSessionOrNull())
    }

    @Test
    fun recordWithOnlyATokenThrowsCorruptionException() {
        val input = ByteArrayInputStream("""{"token":"test-token"}""".toByteArray())

        assertFailsWith<CorruptionException> {
            runBlocking { SessionDataSerializer.readFrom(input) }
        }
    }
}
