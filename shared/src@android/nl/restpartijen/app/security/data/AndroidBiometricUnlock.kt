package nl.restpartijen.app.security.data

import android.content.Context
import android.os.Build
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyPermanentlyInvalidatedException
import android.security.keystore.KeyProperties
import android.util.AtomicFile
import android.util.Base64
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_STRONG
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import nl.restpartijen.app.core.model.Session
import nl.restpartijen.core.Role
import org.jetbrains.compose.resources.getString
import shared.generated.resources.Res
import shared.generated.resources.biometric_cancel
import shared.generated.resources.biometric_subtitle_store
import shared.generated.resources.biometric_subtitle_unlock
import shared.generated.resources.biometric_title
import java.io.File
import java.io.IOException
import java.security.GeneralSecurityException
import java.security.KeyStore
import java.security.UnrecoverableKeyException
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import kotlin.coroutines.resume

/** Name of the file that holds the session behind the fingerprint, in the private files of the app. Also listed in the backup rules. */
private const val BIOMETRIC_FILE_NAME = "session_biometric.json"

/** The key in the Android Keystore that needs a fingerprint for every use. A different name than the Tink key. */
private const val BIOMETRIC_KEY_ALIAS = "session_biometric_key"

private const val ANDROID_KEYSTORE = "AndroidKeyStore"
private const val TRANSFORMATION = "AES/GCM/NoPadding"
private const val KEY_SIZE_BITS = 256
private const val GCM_TAG_BITS = 128

/**
 * After this many fingers that do not match, the app closes the question and the user logs in with the password.
 * Android's own lockout comes after five, asks for the pin of the device and never reaches the app as an answer (seen
 * on the emulator), so the app does not wait for it.
 */
private const val MAX_MISMATCHES = 3

/** What is encrypted: the token and the supplier id. The readable role is authenticated as associated data. */
@Serializable
private data class Secret(val token: String, val supplierId: Long?) {
    override fun toString(): String = "Secret(token=***, supplierId=$supplierId)"
}

/** What the file holds: the role in the open, and the encrypted [Secret] with the IV that belongs to it (Base64). */
@Serializable
private data class Record(val role: String, val iv: String, val data: String)

/** The result of the fingerprint question, before it is turned into a result of [BiometricUnlock]. */
private sealed interface Answer {
    /** The fingerprint was recognised; [cipher] may now be used once. */
    class Succeeded(val cipher: Cipher) : Answer

    data object NotRecognised : Answer

    data object Dismissed : Answer

    data object Unavailable : Answer

    data object Error : Answer
}

/**
 * The real [BiometricUnlock] (US-14, A-11): the token and supplier id are encrypted with their own Keystore key that
 * needs a fingerprint for every use, via a CryptoObject (FTD §16.3, OWASP MASTG-BEST-0036). A new fingerprint makes
 * the key invalid, so the stored session can never be opened again and the user logs in with the password.
 * This is only checked on the emulator, not in a JVM test.
 */
internal class AndroidBiometricUnlock(private val context: Context, private val currentActivity: CurrentActivity) :
    BiometricUnlock {
    private val file = File(context.filesDir, BIOMETRIC_FILE_NAME)

    override fun isAvailable(): Boolean =
        BiometricManager.from(context).canAuthenticate(BIOMETRIC_STRONG) == BiometricManager.BIOMETRIC_SUCCESS

    override suspend fun store(session: Session): StoreResult {
        if (!isAvailable()) return StoreResult.Unavailable

        // A new key for every store: an old key may have been made invalid by a new fingerprint.
        val cipher = try {
            withContext(Dispatchers.IO) {
                deleteKey()
                Cipher.getInstance(TRANSFORMATION).apply { init(Cipher.ENCRYPT_MODE, createKey()) }
            }
        } catch (_: GeneralSecurityException) {
            return StoreResult.Error
        }

        return when (val answer = ask(cipher, getString(Res.string.biometric_subtitle_store))) {
            is Answer.Succeeded -> withContext(Dispatchers.IO) { encryptAndWrite(answer.cipher, session) }
            Answer.Dismissed, Answer.NotRecognised -> StoreResult.Dismissed
            Answer.Unavailable -> StoreResult.Unavailable
            Answer.Error -> StoreResult.Error
        }
    }

    override suspend fun unlock(): UnlockResult {
        val record = withContext(Dispatchers.IO) { read() } ?: return UnlockResult.NothingStored
        if (!isAvailable()) return UnlockResult.Unavailable

        // Opening the cipher is where a key that a new fingerprint made invalid is found out.
        val cipher: Cipher? = try {
            withContext(Dispatchers.IO) {
                val key = existingKey()
                if (key == null) {
                    null
                } else {
                    val iv = Base64.decode(record.iv, Base64.NO_WRAP)
                    Cipher.getInstance(TRANSFORMATION)
                        .apply { init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv)) }
                }
            }
        } catch (_: KeyPermanentlyInvalidatedException) {
            null
        } catch (_: UnrecoverableKeyException) {
            null
        } catch (_: GeneralSecurityException) {
            return UnlockResult.Error
        } catch (_: IllegalArgumentException) {
            // The IV in the file is not valid Base64.
            return UnlockResult.Error
        }
        // No key, or a key that can never be used again: the stored session cannot be opened.
        if (cipher == null) return UnlockResult.KeyInvalidated

        return when (val answer = ask(cipher, getString(Res.string.biometric_subtitle_unlock))) {
            is Answer.Succeeded -> withContext(Dispatchers.IO) { decrypt(answer.cipher, record) }
            Answer.Dismissed -> UnlockResult.Dismissed
            Answer.NotRecognised -> UnlockResult.NotRecognised
            Answer.Unavailable -> UnlockResult.Unavailable
            Answer.Error -> UnlockResult.Error
        }
    }

    // The key first: without it the file cannot be opened any more, even if the file cannot be removed.
    override suspend fun clear() {
        withContext(Dispatchers.IO) {
            try {
                deleteKey()
            } finally {
                AtomicFile(file).delete()
            }
        }
    }

    // ---- The fingerprint question ----

    private suspend fun ask(cipher: Cipher, subtitle: String): Answer {
        val activity = currentActivity.await() ?: return Answer.Error
        val title = getString(Res.string.biometric_title)
        val cancel = getString(Res.string.biometric_cancel)

        // BiometricPrompt has to be made and used on the main thread.
        return withContext(Dispatchers.Main) {
            suspendCancellableCoroutine<Answer> { continuation ->
                val executor = ContextCompat.getMainExecutor(activity)
                var mismatches = 0
                lateinit var prompt: BiometricPrompt

                // Only the first answer counts: closing the question ourselves also gives an error from the system, and
                // resuming a coroutine twice is an error.
                fun answer(result: Answer) {
                    if (continuation.isActive) continuation.resume(result)
                }

                val callback = object : BiometricPrompt.AuthenticationCallback() {
                    override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                        val used = result.cryptoObject?.cipher
                        answer(if (used != null) Answer.Succeeded(used) else Answer.Error)
                    }

                    // A finger that does not match leaves the question open, so the user can try again. After a few
                    // the app closes it and asks for the password.
                    override fun onAuthenticationFailed() {
                        mismatches++
                        if (mismatches >= MAX_MISMATCHES) {
                            answer(Answer.NotRecognised)
                            prompt.cancelAuthentication()
                        }
                    }

                    override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                        answer(errorCode.toAnswer())
                    }
                }
                prompt = BiometricPrompt(activity, executor, callback)
                val info = BiometricPrompt.PromptInfo.Builder()
                    .setTitle(title)
                    .setSubtitle(subtitle)
                    .setNegativeButtonText(cancel)
                    // Only a strong fingerprint, no pin: a key that is used with a CryptoObject needs it.
                    .setAllowedAuthenticators(BIOMETRIC_STRONG)
                    .build()

                continuation.invokeOnCancellation { executor.execute { prompt.cancelAuthentication() } }
                prompt.authenticate(info, BiometricPrompt.CryptoObject(cipher))
            }
        }
    }

    private fun Int.toAnswer(): Answer = when (this) {
        BiometricPrompt.ERROR_USER_CANCELED,
        BiometricPrompt.ERROR_NEGATIVE_BUTTON,
        BiometricPrompt.ERROR_CANCELED,
        -> Answer.Dismissed

        // Too many fingers that did not match.
        BiometricPrompt.ERROR_LOCKOUT,
        BiometricPrompt.ERROR_LOCKOUT_PERMANENT,
        -> Answer.NotRecognised

        BiometricPrompt.ERROR_NO_BIOMETRICS,
        BiometricPrompt.ERROR_HW_NOT_PRESENT,
        BiometricPrompt.ERROR_HW_UNAVAILABLE,
        -> Answer.Unavailable

        else -> Answer.Error
    }

    // ---- Encrypting and decrypting ----

    // [cipher] was opened for encrypting and released by the fingerprint, so doFinal works once.
    private fun encryptAndWrite(cipher: Cipher, session: Session): StoreResult = try {
        val secret = Json.encodeToString(Secret(session.token, session.supplierId)).toByteArray(Charsets.UTF_8)
        cipher.updateAAD(session.role.name.toByteArray(Charsets.UTF_8))
        val encrypted = cipher.doFinal(secret)
        write(
            Record(
                role = session.role.name,
                iv = Base64.encodeToString(cipher.iv, Base64.NO_WRAP),
                data = Base64.encodeToString(encrypted, Base64.NO_WRAP),
            ),
        )
        StoreResult.Stored
    } catch (_: GeneralSecurityException) {
        StoreResult.Error
    } catch (_: IOException) {
        StoreResult.Error
    }

    private fun decrypt(cipher: Cipher, record: Record): UnlockResult = try {
        cipher.updateAAD(record.role.toByteArray(Charsets.UTF_8))
        val plain = cipher.doFinal(Base64.decode(record.data, Base64.NO_WRAP)).toString(Charsets.UTF_8)
        val secret = Json.decodeFromString<Secret>(plain)
        val role = Role.entries.firstOrNull { it.name == record.role }
        // A role that no longer exists gives no session, like in the ordinary store (SessionData).
        if (role == null) UnlockResult.Error else UnlockResult.Unlocked(Session(secret.token, role, secret.supplierId))
    } catch (_: GeneralSecurityException) {
        UnlockResult.Error
    } catch (_: SerializationException) {
        UnlockResult.Error
    } catch (_: IllegalArgumentException) {
        UnlockResult.Error
    }

    // ---- The file ----

    // AtomicFile: a write that stops half way leaves the old file, not a broken one. It makes a ".bak" file while writing.
    private fun write(record: Record) {
        val atomic = AtomicFile(file)
        val output = atomic.startWrite()
        try {
            output.write(Json.encodeToString(record).toByteArray(Charsets.UTF_8))
            atomic.finishWrite(output)
        } catch (e: IOException) {
            atomic.failWrite(output)
            throw e
        }
    }

    // A file that is missing or cannot be read is "nothing stored": the user logs in with the password.
    private fun read(): Record? = try {
        if (file.exists()) {
            Json.decodeFromString<Record>(AtomicFile(file).readFully().toString(Charsets.UTF_8))
        } else {
            null
        }
    } catch (_: IOException) {
        null
    } catch (_: SerializationException) {
        null
    }

    // ---- The key ----

    private fun keyStore(): KeyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }

    private fun existingKey(): SecretKey? = keyStore().getKey(BIOMETRIC_KEY_ALIAS, null) as? SecretKey

    // The key is gone or the Keystore is broken: there is nothing more to remove.
    private fun deleteKey() {
        try {
            keyStore().deleteEntry(BIOMETRIC_KEY_ALIAS)
        } catch (_: GeneralSecurityException) {
            // The biometric file is still deleted by clear().
        } catch (_: IOException) {
            // See above.
        }
    }

    private fun createKey(): SecretKey {
        val builder = KeyGenParameterSpec.Builder(
            BIOMETRIC_KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(KEY_SIZE_BITS)
            // The key can only be used after a fingerprint.
            .setUserAuthenticationRequired(true)

        // A new fingerprint makes the key invalid, so someone who knows the pin cannot add a finger and get in.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) builder.setInvalidatedByBiometricEnrollment(true)

        // Timeout 0: every single use of the key needs a fingerprint, and only a strong one (OWASP). Below API 30 the
        // default of setUserAuthenticationRequired is already "every use", with a fingerprint only.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            builder.setUserAuthenticationParameters(0, KeyProperties.AUTH_BIOMETRIC_STRONG)
        }

        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        generator.init(builder.build())
        return generator.generateKey()
    }
}
