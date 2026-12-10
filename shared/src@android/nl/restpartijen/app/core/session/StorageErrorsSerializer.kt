package nl.restpartijen.app.core.session

import androidx.datastore.core.Serializer
import java.io.IOException
import java.io.OutputStream
import java.security.GeneralSecurityException

/**
 * Wraps the encrypting serializer and turns a [GeneralSecurityException] while writing into an [IOException].
 * Tink reports a failing key as a security error, but the rest of the app only knows that the session could not
 * be saved. The original error stays available as the cause (L-03, review of 7 December).
 *
 * Reading needs no wrapper: a file that cannot be decrypted becomes a CorruptionException, and the
 * ReplaceFileCorruptionHandler in createDataStore then starts with an empty session (FTD §16.3).
 */
internal class StorageErrorsSerializer(private val inner: Serializer<SessionData>) : Serializer<SessionData> by inner {
    override suspend fun writeTo(t: SessionData, output: OutputStream) {
        try {
            inner.writeTo(t, output)
        } catch (e: GeneralSecurityException) {
            throw IOException("The session could not be encrypted", e)
        }
    }
}
