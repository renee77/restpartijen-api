import androidx.datastore.core.Serializer
import kotlinx.coroutines.runBlocking
import nl.restpartijen.app.core.session.SessionData
import nl.restpartijen.app.core.session.StorageErrorsSerializer
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.security.GeneralSecurityException
import kotlin.test.Test
import kotlin.test.assertFailsWith
import kotlin.test.assertIs

class StorageErrorsSerializerTest {
    // A serializer whose key does not work, as Tink reports it.
    private val failing = object : Serializer<SessionData> {
        override val defaultValue = SessionData()

        override suspend fun readFrom(input: InputStream) = SessionData()

        override suspend fun writeTo(t: SessionData, output: OutputStream): Unit =
            throw GeneralSecurityException("The key does not work")
    }

    @Test
    fun aSecurityErrorWhileWritingBecomesAnIoError() = runBlocking {
        val error = assertFailsWith<IOException> {
            StorageErrorsSerializer(failing).writeTo(SessionData(), ByteArrayOutputStream())
        }

        assertIs<GeneralSecurityException>(error.cause)
    }
}
