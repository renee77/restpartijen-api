package nl.restpartijen.app.security.data

import nl.restpartijen.app.core.model.Session

/** TEMPORARY: a device without a fingerprint. Replaced by the Android version in `src@android` (US-14, A-29). */
class NoBiometricUnlock : BiometricUnlock {
    override fun isAvailable(): Boolean = false

    override suspend fun store(session: Session): StoreResult = StoreResult.Unavailable

    override suspend fun unlock(): UnlockResult = UnlockResult.NothingStored

    override suspend fun clear() = Unit
}
