package nl.restpartijen.app.security.data

import nl.restpartijen.app.core.model.Session

/**
 * Unlocking the app with a fingerprint (US-14). The shared code only knows this interface; the implementation with
 * AndroidX Biometric and its own Keystore key lives in `src@android` (FTD §8.8). Every outcome is a value and not an
 * exception, like the other results of the app, so a ViewModel can test each one with a fake.
 */
interface BiometricUnlock {
    /** True when the device has a fingerprint (or other strong biometrics) that is set up. */
    fun isAvailable(): Boolean

    /** Stores [session] behind the fingerprint. The user has to give a fingerprint for it. */
    suspend fun store(session: Session): StoreResult

    /** Asks for the fingerprint and gives back the stored session. */
    suspend fun unlock(): UnlockResult

    /** Removes what is stored behind the fingerprint, and its key. */
    suspend fun clear()
}

/** The outcome of [BiometricUnlock.unlock]. */
sealed interface UnlockResult {
    /** The fingerprint was recognised: the stored session. */
    data class Unlocked(val session: Session) : UnlockResult

    /** Nothing is stored behind the fingerprint, so there was nothing to ask. */
    data object NothingStored : UnlockResult

    /** The fingerprint was not recognised. */
    data object NotRecognised : UnlockResult

    /** The user closed the question without giving a fingerprint. */
    data object Dismissed : UnlockResult

    /** A fingerprint was added after the session was stored, so the key is no longer valid. */
    data object KeyInvalidated : UnlockResult

    /** The device has no biometrics, or none is set up. */
    data object Unavailable : UnlockResult

    /** Something else went wrong, such as a failing Keystore. */
    data object Error : UnlockResult
}

/** The outcome of [BiometricUnlock.store]. */
sealed interface StoreResult {
    data object Stored : StoreResult

    /** The user closed the question without giving a fingerprint, so nothing is stored. */
    data object Dismissed : StoreResult

    data object Unavailable : StoreResult

    data object Error : StoreResult
}
