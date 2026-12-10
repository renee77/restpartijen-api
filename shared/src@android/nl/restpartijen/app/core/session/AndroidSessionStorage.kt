package nl.restpartijen.app.core.session

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.core.DataStoreFactory
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.tink.AeadSerializer
import com.google.crypto.tink.Aead
import com.google.crypto.tink.KeyTemplates
import com.google.crypto.tink.RegistryConfiguration
import com.google.crypto.tink.aead.AeadConfig
import com.google.crypto.tink.integration.android.AndroidKeysetManager
import java.io.File
import java.io.IOException
import java.security.GeneralSecurityException

/** Name of the file that holds the encrypted session, in the private files of the app. Also listed in L2. */
private const val SESSION_FILE_NAME = "session.bin"

/** Name of the preferences file that holds the Tink key set. Also listed in the backup rules (L2). */
private const val KEYSET_PREFS_NAME = "session_keyset_prefs"

private const val KEYSET_NAME = "session_keyset"
private const val MASTER_KEY_URI = "android-keystore://session_master_key"

/** Mark in the key set preferences: the key set was made while the Android Keystore worked (L-01). */
private const val KEYSET_PROTECTED_KEY = "keyset_protected"

private class Keyset(val aead: Aead, val keystoreIsUsed: Boolean)

/**
 * Where [encryptedSessionStore] reports that the key set cannot be used. Only a debug build has one: debugModule
 * registers it, and a release build has none, so a release build logs nothing from here (FTD §16.6, #96).
 * The message holds the class name of the error, never data.
 */
internal fun interface SessionLogger {
    fun warn(message: String)
}

/**
 * Builds the real [SessionStore] for the app. It registers Tink, creates or opens the key set that the Android
 * Keystore protects, and puts an encrypted DataStore in the private files of the app. This is only checked on
 * the emulator, not in a JVM test. Both files it creates, the session and the key set, must stay out of
 * backups (L2). When the key set cannot be used at all, the session lives in memory only.
 *
 * [logger] is null in a release build, which then logs nothing.
 */
internal fun encryptedSessionStore(context: Context, logger: SessionLogger? = null): SessionStore {
    val keyset = openKeyset(context, logger) ?: return MemorySessionStore()
    return chooseSessionStore(
        keyIsProtected = keyset.keystoreIsUsed,
        encryptedStore = { DataStoreSessionStore(createDataStore(context, keyset.aead)) },
    )
}

private fun openKeyset(context: Context, logger: SessionLogger?): Keyset? = try {
    AeadConfig.register()
    val prefs = context.getSharedPreferences(KEYSET_PREFS_NAME, Context.MODE_PRIVATE)

    // A key set without our mark may have been written without the Keystore. Tink would read it and still say
    // that the Keystore is used, so we remove it, and the session that it protects, and start again.
    val trusted = keysetIsTrusted(
        hasKeyset = prefs.contains(KEYSET_NAME),
        isMarked = prefs.getBoolean(KEYSET_PROTECTED_KEY, false),
    )
    if (!trusted) {
        prefs.edit().clear().commit()
        File(context.filesDir, SESSION_FILE_NAME).delete()
        logger?.warn("A key set that was not protected was removed")
    }

    val manager = AndroidKeysetManager.Builder()
        .withSharedPref(context, KEYSET_NAME, KEYSET_PREFS_NAME)
        .withKeyTemplate(KeyTemplates.get("AES256_GCM"))
        .withMasterKeyUri(MASTER_KEY_URI)
        .build()
    val aead = manager.keysetHandle.getPrimitive(RegistryConfiguration.get(), Aead::class.java)
    val keystoreIsUsed = manager.isUsingKeystore()

    // Only now we know that the key set is protected, so only now we mark it. If the app stops before this line,
    // the next start does not trust the key set and removes it, which only costs a new login.
    if (keystoreIsUsed) prefs.edit().putBoolean(KEYSET_PROTECTED_KEY, true).commit()

    Keyset(aead, keystoreIsUsed)
} catch (e: GeneralSecurityException) {
    logger?.warn("The key set cannot be used: ${e::class.simpleName}")
    null
} catch (e: IOException) {
    logger?.warn("The key set cannot be read: ${e::class.simpleName}")
    null
}

private fun createDataStore(context: Context, aead: Aead): DataStore<SessionData> = DataStoreFactory.create(
    serializer = StorageErrorsSerializer(AeadSerializer(aead, SessionDataSerializer)),
    corruptionHandler = ReplaceFileCorruptionHandler { SessionData() },
    produceFile = { File(context.filesDir, SESSION_FILE_NAME) },
)
