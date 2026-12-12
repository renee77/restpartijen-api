package nl.restpartijen.app.security.data

import nl.restpartijen.app.core.model.Session

/**
 * A fingerprint that gives whatever the test sets, and remembers what was stored and cleared. It starts as a device
 * without a fingerprint, so the tests of the login that do not care about it keep working (US-12).
 */
class FakeBiometricUnlock(
    var available: Boolean = false,
    var unlockResult: UnlockResult = UnlockResult.NothingStored,
    var storeResult: StoreResult = StoreResult.Stored,
) : BiometricUnlock {
    var storedSession: Session? = null
    var unlockCount = 0
    var clearCount = 0

    override fun isAvailable(): Boolean = available

    override suspend fun store(session: Session): StoreResult {
        if (storeResult == StoreResult.Stored) storedSession = session
        return storeResult
    }

    override suspend fun unlock(): UnlockResult {
        unlockCount++
        return unlockResult
    }

    override suspend fun clear() {
        clearCount++
        storedSession = null
    }
}
