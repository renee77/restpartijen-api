package nl.restpartijen.app.security.ui

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.io.IOException
import nl.restpartijen.app.core.model.Session
import nl.restpartijen.app.core.network.ApiError
import nl.restpartijen.app.core.network.ApiResult
import nl.restpartijen.app.core.session.FakeSessionStore
import nl.restpartijen.app.core.session.SessionStore
import nl.restpartijen.app.security.data.FakeBiometricUnlock
import nl.restpartijen.app.security.data.StoreResult
import nl.restpartijen.app.security.data.UnlockResult
import nl.restpartijen.core.Role
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

// The ViewModel tests of the fingerprint (US-14, UT-L3): the ViewModel with a fake repository, fake stores and a fake
// fingerprint, so a test only checks what the ViewModel adds: the state of the screen, and where the session is kept.
// There are three places (option 1): the store in use by the app (always memory), the ordinary encrypted store of the
// device, and the fingerprint. The real sensor and the Keystore key are checked on the emulator (FTD §10, §13).
@OptIn(ExperimentalCoroutinesApi::class)
class AuthViewModelFingerprintTest {
    private val session = Session("test-token", Role.SUPPLIER, 1L)

    // For the tests of opening the app: the repository is not used, so it can fail.
    private fun unusedRepository() = FakeAuthRepository(ApiResult.Failure(ApiError.Network))

    // For the tests of the first login: the login succeeds.
    private fun repositoryThatLogsIn() = FakeAuthRepository(ApiResult.Success(session))

    @BeforeTest
    fun setMainDispatcher() {
        // viewModelScope runs on Main. Unconfined: a launched coroutine runs straight away, so the state is final
        // after each call.
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @AfterTest
    fun resetMainDispatcher() {
        Dispatchers.resetMain()
    }

    // ---- Opening the app: the fingerprint is asked for a stored session ----

    @Test
    fun isLoggedInAfterTheFingerprintIsRecognised() = runTest {
        val unlock = FakeBiometricUnlock(available = true, unlockResult = UnlockResult.Unlocked(session))
        val inUse = FakeSessionStore()
        val persisted = FakeSessionStore()
        val viewModel = AuthViewModel(unusedRepository(), inUse, unlock, persisted)

        viewModel.unlockWithFingerprint()

        assertEquals(session, inUse.session.first())
        // The token came from behind the fingerprint; it must not be copied to the ordinary store.
        assertNull(persisted.session.first())
        assertEquals(AuthUiState.Done, viewModel.uiState.value)
    }

    @Test
    fun asksForTheFingerprintOnlyOncePerViewModel() = runTest {
        val unlock = FakeBiometricUnlock(available = true, unlockResult = UnlockResult.Dismissed)
        val viewModel = AuthViewModel(unusedRepository(), FakeSessionStore(), unlock, FakeSessionStore())

        viewModel.unlockWithFingerprint()
        viewModel.unlockWithFingerprint()

        assertEquals(1, unlock.unlockCount)
    }

    @Test
    fun openingTheLoginScreenReturnsLoginRequiredToWaiting() = runTest {
        val unlock = FakeBiometricUnlock(available = true, unlockResult = UnlockResult.NotRecognised)
        val viewModel = AuthViewModel(unusedRepository(), FakeSessionStore(), unlock, FakeSessionStore())

        viewModel.unlockWithFingerprint()
        assertEquals(AuthUiState.LoginRequired, viewModel.uiState.value)

        viewModel.loginScreenOpened()

        assertEquals(AuthUiState.Waiting, viewModel.uiState.value)
    }

    @Test
    fun showsTheLoginScreenWhenTheFingerprintIsNotRecognised() = runTest {
        val unlock = FakeBiometricUnlock(available = true, unlockResult = UnlockResult.NotRecognised)
        val store = FakeSessionStore()
        val viewModel = AuthViewModel(unusedRepository(), store, unlock, FakeSessionStore())

        viewModel.unlockWithFingerprint()

        assertNull(store.session.first())
        assertEquals(AuthUiState.LoginRequired, viewModel.uiState.value)
    }

    @Test
    fun showsTheLoginScreenWhenTheDeviceHasNoBiometrics() = runTest {
        // Something is stored, but the device cannot ask for a fingerprint any more (for example the lock screen was
        // removed), so the implementation answers Unavailable.
        val unlock = FakeBiometricUnlock(available = false, unlockResult = UnlockResult.Unavailable)
        val store = FakeSessionStore()
        val viewModel = AuthViewModel(unusedRepository(), store, unlock, FakeSessionStore())

        viewModel.unlockWithFingerprint()

        assertNull(store.session.first())
        assertEquals(AuthUiState.LoginRequired, viewModel.uiState.value)
    }

    @Test
    fun continuesAsAVisitorWhenTheFingerprintPromptIsDismissed() = runTest {
        val unlock = FakeBiometricUnlock(available = true, unlockResult = UnlockResult.Dismissed)
        val store = FakeSessionStore()
        val viewModel = AuthViewModel(unusedRepository(), store, unlock, FakeSessionStore())

        viewModel.unlockWithFingerprint()

        // Waiting is also the start state, so check that the fingerprint was really asked for: otherwise this test
        // would be green before anything is built.
        assertEquals(1, unlock.unlockCount)
        assertNull(store.session.first())
        assertEquals(AuthUiState.Waiting, viewModel.uiState.value)
    }

    @Test
    fun staysAVisitorWhenNothingIsStoredBehindTheFingerprint() = runTest {
        // This happens at every start for someone who never turned the fingerprint on: no login screen, no error.
        val unlock = FakeBiometricUnlock(available = true, unlockResult = UnlockResult.NothingStored)
        val store = FakeSessionStore()
        val viewModel = AuthViewModel(unusedRepository(), store, unlock, FakeSessionStore())

        viewModel.unlockWithFingerprint()

        assertEquals(1, unlock.unlockCount)
        assertNull(store.session.first())
        assertEquals(AuthUiState.Waiting, viewModel.uiState.value)
    }

    @Test
    fun clearsTheTokenAndAsksForThePasswordWhenAFingerprintWasAdded() = runTest {
        // A new fingerprint makes the key invalid, so the token cannot be opened any more. The ViewModel removes what
        // is stored, or the same error would come back at every start.
        val unlock = FakeBiometricUnlock(available = true, unlockResult = UnlockResult.KeyInvalidated)
        val store = FakeSessionStore()
        val viewModel = AuthViewModel(unusedRepository(), store, unlock, FakeSessionStore())

        viewModel.unlockWithFingerprint()

        assertEquals(1, unlock.clearCount)
        assertNull(store.session.first())
        assertEquals(AuthUiState.LoginRequired, viewModel.uiState.value)
    }

    @Test
    fun showsTheLoginScreenWhenTheKeystoreFails() = runTest {
        // No crash: a failing Keystore is a state, like a failing network. This test does not decide whether the
        // stored data is also removed; that may be a temporary failure.
        val unlock = FakeBiometricUnlock(available = true, unlockResult = UnlockResult.Error)
        val store = FakeSessionStore()
        val viewModel = AuthViewModel(unusedRepository(), store, unlock, FakeSessionStore())

        viewModel.unlockWithFingerprint()

        assertNull(store.session.first())
        assertEquals(AuthUiState.LoginRequired, viewModel.uiState.value)
    }

    @Test
    fun isLoggedInFromTheOrdinaryStoreOnADeviceWithoutBiometrics() = runTest {
        // The user logged in on a device without a fingerprint, so the session was kept in the ordinary store.
        val unlock = FakeBiometricUnlock(available = false)
        val inUse = FakeSessionStore()
        val persisted = FakeSessionStore(session)
        val viewModel = AuthViewModel(unusedRepository(), inUse, unlock, persisted)

        viewModel.unlockWithFingerprint()

        assertEquals(session, inUse.session.first())
        // There was no fingerprint to ask for.
        assertEquals(0, unlock.unlockCount)
        assertEquals(AuthUiState.Done, viewModel.uiState.value)
    }

    @Test
    fun removesTheOrdinaryCopyAndAsksForThePasswordWhenAFingerprintWasSetUpLater() = runTest {
        // The user logged in on a device without a fingerprint, so the session sits in the ordinary store. Later a
        // fingerprint was set up. The offer would never come (no new login), so the copy goes (FTD §5.7).
        val unlock = FakeBiometricUnlock(available = true)
        val inUse = FakeSessionStore()
        val persisted = FakeSessionStore(session)
        val viewModel = AuthViewModel(unusedRepository(), inUse, unlock, persisted)

        viewModel.unlockWithFingerprint()

        assertNull(persisted.session.first())
        // The removed session is not restored in the store in use either.
        assertNull(inUse.session.first())
        // There is nothing stored behind the fingerprint, so there is nothing to ask.
        assertEquals(0, unlock.unlockCount)
        assertEquals(AuthUiState.LoginRequired, viewModel.uiState.value)
    }

    @Test
    fun doesNotUseTheOrdinaryCopyWhenItCannotBeRemoved() = runTest {
        val inUse = FakeSessionStore()
        val persisted = FailingClearSessionStore(session)
        val viewModel = AuthViewModel(unusedRepository(), inUse, FakeBiometricUnlock(available = true), persisted)

        viewModel.unlockWithFingerprint()

        // A copy that stays must not become the session in use.
        assertNull(inUse.session.first())
        assertEquals(AuthUiState.Error, viewModel.uiState.value)
    }

    // ---- The first login with the password: the offer ----

    @Test
    fun offersTheFingerprintAfterTheFirstLoginWithAPassword() = runTest {
        val unlock = FakeBiometricUnlock(available = true)
        val viewModel = AuthViewModel(repositoryThatLogsIn(), FakeSessionStore(), unlock, FakeSessionStore())

        viewModel.login("afhaler-a@mail.com", "test-password")

        assertEquals(AuthUiState.OfferingFingerprint, viewModel.uiState.value)
        // Nothing is stored before the user has answered.
        assertNull(unlock.storedSession)
    }

    @Test
    fun doesNotOfferTheFingerprintOnADeviceWithoutBiometrics() = runTest {
        // A guard for the login of US-12: it was already Done before the fingerprint existed. This test is green
        // from the start, and must stay green.
        val unlock = FakeBiometricUnlock(available = false)
        val viewModel = AuthViewModel(repositoryThatLogsIn(), FakeSessionStore(), unlock, FakeSessionStore())

        viewModel.login("afhaler-a@mail.com", "test-password")

        assertEquals(AuthUiState.Done, viewModel.uiState.value)
    }

    @Test
    fun storesTheSessionBehindTheFingerprintWhenTheUserSaysYes() = runTest {
        val unlock = FakeBiometricUnlock(available = true)
        val viewModel = AuthViewModel(repositoryThatLogsIn(), FakeSessionStore(), unlock, FakeSessionStore())
        viewModel.login("afhaler-a@mail.com", "test-password")

        viewModel.acceptFingerprintOffer()

        assertEquals(session, unlock.storedSession)
        // The user is logged in; the screen goes on.
        assertEquals(AuthUiState.Done, viewModel.uiState.value)
    }

    @Test
    fun keepsTheTokenOnlyBehindTheFingerprintWhenTheUserSaysYes() = runTest {
        // The reason for the choice of option 1: with a fingerprint the token must not also sit in the ordinary store.
        val unlock = FakeBiometricUnlock(available = true)
        val inUse = FakeSessionStore()
        val persisted = FakeSessionStore()
        val viewModel = AuthViewModel(repositoryThatLogsIn(), inUse, unlock, persisted)
        viewModel.login("afhaler-a@mail.com", "test-password")
        // Without this check the test is green before anything is built: login already ends in Done.
        assertEquals(AuthUiState.OfferingFingerprint, viewModel.uiState.value)

        viewModel.acceptFingerprintOffer()

        assertEquals(session, unlock.storedSession)
        assertNull(persisted.session.first())
        assertEquals(session, inUse.session.first())
    }

    @Test
    fun keepsTheSessionInMemoryOnlyWhenTheUserSaysNo() = runTest {
        val unlock = FakeBiometricUnlock(available = true)
        val inUse = FakeSessionStore()
        val persisted = FakeSessionStore()
        val viewModel = AuthViewModel(repositoryThatLogsIn(), inUse, unlock, persisted)
        viewModel.login("afhaler-a@mail.com", "test-password")
        // Without this check the test is green before anything is built: login already ends in Done.
        assertEquals(AuthUiState.OfferingFingerprint, viewModel.uiState.value)

        viewModel.declineFingerprintOffer()

        // The user is logged in for as long as the app lives...
        assertEquals(session, inUse.session.first())
        // ...but nothing is kept on the device: not in the ordinary store, not behind the fingerprint (FTD §5.7).
        assertNull(persisted.session.first())
        assertNull(unlock.storedSession)
        assertEquals(AuthUiState.Done, viewModel.uiState.value)
    }

    @Test
    fun continuesLoggedInWhenTheFingerprintIsDismissedWhileStoring() = runTest {
        // The user said yes, but closed the fingerprint question: nothing is stored. Assumption, to confirm with the
        // group: the user stays logged in for now, like after a "no".
        val unlock = FakeBiometricUnlock(available = true, storeResult = StoreResult.Dismissed)
        val viewModel = AuthViewModel(repositoryThatLogsIn(), FakeSessionStore(), unlock, FakeSessionStore())
        viewModel.login("afhaler-a@mail.com", "test-password")
        assertEquals(AuthUiState.OfferingFingerprint, viewModel.uiState.value)

        viewModel.acceptFingerprintOffer()

        assertNull(unlock.storedSession)
        assertEquals(AuthUiState.Done, viewModel.uiState.value)
    }

    // ---- A device without a fingerprint ----

    @Test
    fun usesTheOrdinaryStoreOnADeviceWithoutBiometrics() = runTest {
        // O-18: without biometrics the session stays on the device in the ordinary encrypted store (FTD §16.3),
        // as it did before US-14.
        val unlock = FakeBiometricUnlock(available = false)
        val inUse = FakeSessionStore()
        val persisted = FakeSessionStore()
        val viewModel = AuthViewModel(repositoryThatLogsIn(), inUse, unlock, persisted)

        viewModel.login("afhaler-a@mail.com", "test-password")

        assertEquals(session, inUse.session.first())
        assertEquals(session, persisted.session.first())
        // There is no fingerprint to store it behind.
        assertNull(unlock.storedSession)
        assertEquals(AuthUiState.Done, viewModel.uiState.value)
    }

    // ---- Logging out ----

    @Test
    fun removesAllStoresOnLogout() = runTest {
        val unlock = FakeBiometricUnlock(available = true)
        val inUse = FakeSessionStore()
        // Something is still in the ordinary store, for example from before the fingerprint was set up on the device.
        val persisted = FakeSessionStore(session)
        val viewModel = AuthViewModel(repositoryThatLogsIn(), inUse, unlock, persisted)
        viewModel.login("afhaler-a@mail.com", "test-password")
        viewModel.acceptFingerprintOffer()
        // Something has to be stored behind the fingerprint first; otherwise this test is green before anything is
        // built.
        assertEquals(session, unlock.storedSession)

        viewModel.logout()

        assertNull(inUse.session.first())
        assertNull(persisted.session.first())
        assertNull(unlock.storedSession)
        assertEquals(1, unlock.clearCount)
    }

    @Test
    fun doesNotClearAnEmptyOrdinaryStoreWhenTheUserSaysNo() = runTest {
        val persisted = ClearCountingSessionStore()
        val viewModel = AuthViewModel(
            repositoryThatLogsIn(),
            FakeSessionStore(),
            FakeBiometricUnlock(available = true),
            persisted,
        )
        viewModel.login("afhaler-a@mail.com", "test-password")

        viewModel.declineFingerprintOffer()

        assertEquals(0, persisted.clearCount)
    }

    @Test
    fun doesNotClearAnEmptyOrdinaryStoreOnLogout() = runTest {
        val persisted = ClearCountingSessionStore()
        val viewModel = AuthViewModel(unusedRepository(), FakeSessionStore(), FakeBiometricUnlock(), persisted)

        viewModel.logout()

        assertEquals(0, persisted.clearCount)
    }

    // ---- The session ends: the kept copies go too (O-10, FTD §5.7) ----

    // The fingerprint unlocked a stored session, and a later call gets a 401: the plugin clears the store in use. The
    // copy behind the fingerprint must go with it, so the next start asks for the password.
    @Test
    fun removesTheCopyBehindTheFingerprintWhenTheSessionEnds() = runTest {
        val unlock = FakeBiometricUnlock(available = true, unlockResult = UnlockResult.Unlocked(session))
        unlock.storedSession = session
        val inUse = FakeSessionStore()
        val viewModel = AuthViewModel(unusedRepository(), inUse, unlock, FakeSessionStore())
        viewModel.removeKeptCopiesWhenTheSessionEnds()
        viewModel.unlockWithFingerprint()
        assertEquals(session, inUse.session.first())

        inUse.clear()

        assertNull(unlock.storedSession)
        assertEquals(1, unlock.clearCount)
    }

    @Test
    fun removesTheOrdinaryCopyWhenTheSessionEnds() = runTest {
        // A device without a fingerprint: the session is kept in the ordinary encrypted store (O-18).
        val inUse = FakeSessionStore()
        val persisted = FakeSessionStore()
        val viewModel = AuthViewModel(repositoryThatLogsIn(), inUse, FakeBiometricUnlock(), persisted)
        viewModel.login("afhaler-a@mail.com", "test-password")
        assertEquals(session, persisted.session.first())
        viewModel.removeKeptCopiesWhenTheSessionEnds()

        inUse.clear()

        assertNull(persisted.session.first())
    }

    // The app starts without a session in use. That empty start must not remove the stored copy, or there would be
    // nothing left to restore.
    @Test
    fun keepsTheStoredCopyWhenTheAppStartsWithoutASession() = runTest {
        val persisted = FakeSessionStore(session)
        val viewModel = AuthViewModel(unusedRepository(), FakeSessionStore(), FakeBiometricUnlock(), persisted)

        viewModel.removeKeptCopiesWhenTheSessionEnds()

        assertEquals(session, persisted.session.first())
    }

    @Test
    fun showsAnErrorWhenTheOrdinaryCopyCannotBeRemoved() = runTest {
        val inUse = FakeSessionStore()
        val viewModel = AuthViewModel(
            repositoryThatLogsIn(),
            inUse,
            FakeBiometricUnlock(),
            OrdinaryStoreThatCannotClear(session),
        )
        viewModel.login("afhaler-a@mail.com", "test-password")
        viewModel.removeKeptCopiesWhenTheSessionEnds()

        inUse.clear()

        assertEquals(AuthUiState.Error, viewModel.uiState.value)
    }
}

/** A store that is always empty and counts how often it is cleared, to see that an empty store is left alone. */
private class ClearCountingSessionStore : SessionStore {
    override val session: Flow<Session?> = flowOf(null)

    var clearCount = 0
        private set

    override suspend fun save(session: Session) = Unit

    override suspend fun clear() {
        clearCount++
    }
}

/** A store that holds a session but cannot remove it, like a DataStore that cannot write to disk. */
private class OrdinaryStoreThatCannotClear(initial: Session) : SessionStore {
    override val session: Flow<Session?> = flowOf(initial)

    override suspend fun save(session: Session) = Unit

    override suspend fun clear(): Unit = throw IOException("The disk is full.")
}

/** A store that holds a session and cannot be cleared, to see what the ViewModel does when a copy cannot be removed. */
private class FailingClearSessionStore(initial: Session) : SessionStore {
    override val session: Flow<Session?> = flowOf(initial)

    override suspend fun save(session: Session) = Unit

    override suspend fun clear(): Unit = throw IOException("cannot clear")
}
