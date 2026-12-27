package nl.restpartijen.app.security.ui

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import nl.restpartijen.app.core.model.Session
import nl.restpartijen.app.core.network.ApiError
import nl.restpartijen.app.core.network.ApiResult
import nl.restpartijen.app.core.session.FakeSessionStore
import nl.restpartijen.app.core.session.SessionStore
import nl.restpartijen.app.security.data.AuthRepository
import nl.restpartijen.app.security.data.FakeBiometricUnlock
import nl.restpartijen.core.Role
import java.io.IOException
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

// The example for the ViewModel test of the login (US-12): the ViewModel with a fake repository and a fake store,
// so the test only checks what the ViewModel adds: the state of the screen and what it saves. The fingerprint is a
// device without one (FakeBiometricUnlock starts like that) and the persisted store is a fresh fake: the tests of the
// fingerprint are in AuthViewModelFingerprintTest.
@OptIn(ExperimentalCoroutinesApi::class)
class AuthViewModelTest {
    @BeforeTest
    fun setMainDispatcher() {
        // Unconfined: a launched coroutine runs straight away, so the state is final after each call.
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @AfterTest
    fun resetMainDispatcher() {
        Dispatchers.resetMain()
    }

    @Test
    fun savesTheSessionAndIsDoneAfterASuccessfulLogin() = runTest {
        val session = Session("test-token", Role.SUPPLIER, 1L)
        val store = FakeSessionStore()
        val viewModel = AuthViewModel(
            FakeAuthRepository(ApiResult.Success(session)),
            store,
            FakeBiometricUnlock(),
            FakeSessionStore(),
        )

        viewModel.login("supermarkt@mail.com", "test-password")

        assertEquals(session, store.session.first())
        assertEquals(AuthUiState.Done, viewModel.uiState.value)
    }

    @Test
    fun showsOneMessageForWrongCredentials() = runTest {
        val store = FakeSessionStore()
        val failure = ApiResult.Failure(ApiError.Http(401, "Invalid email or password"))
        val viewModel = AuthViewModel(FakeAuthRepository(failure), store, FakeBiometricUnlock(), FakeSessionStore())

        viewModel.login("afhaler-a@mail.com", "wrong-password")

        assertEquals(AuthUiState.InvalidCredentials, viewModel.uiState.value)
        assertNull(store.session.first())
    }

    @Test
    fun showsAGeneralErrorWhenTheSessionCannotBeSaved() = runTest {
        val session = Session("test-token", Role.COLLECTOR, null)
        val viewModel = AuthViewModel(
            FakeAuthRepository(ApiResult.Success(session)),
            StoreThatCannotSave(),
            FakeBiometricUnlock(),
            FakeSessionStore(),
        )

        viewModel.login("afhaler-a@mail.com", "test-password")

        assertEquals(AuthUiState.Error, viewModel.uiState.value)
    }

    @Test
    fun logoutClearsTheSession() = runTest {
        val store = FakeSessionStore(Session("test-token", Role.COLLECTOR, null))
        // Logout does not call the repository, so any answer will do.
        val viewModel = AuthViewModel(
            FakeAuthRepository(ApiResult.Failure(ApiError.Network)),
            store,
            FakeBiometricUnlock(),
            FakeSessionStore(),
        )

        viewModel.logout()

        assertNull(store.session.first())
    }

    @Test
    fun canTryAgainAfterWrongCredentials() = runTest {
        val session = Session("test-token", Role.COLLECTOR, null)
        val store = FakeSessionStore()
        val repository = FakeAuthRepository(ApiResult.Failure(ApiError.Http(401, "Invalid email or password")))
        val viewModel = AuthViewModel(repository, store, FakeBiometricUnlock(), FakeSessionStore())

        viewModel.login("afhaler-a@mail.com", "wrong-password")
        assertEquals(AuthUiState.InvalidCredentials, viewModel.uiState.value)

        // The user corrects the password and taps again.
        repository.result = ApiResult.Success(session)
        viewModel.login("afhaler-a@mail.com", "test-password")

        assertEquals(AuthUiState.Done, viewModel.uiState.value)
        assertEquals(session, store.session.first())
    }

    @Test
    fun canLogInAgainAfterLogout() = runTest {
        val session = Session("test-token", Role.COLLECTOR, null)
        val store = FakeSessionStore()
        val viewModel = AuthViewModel(
            FakeAuthRepository(ApiResult.Success(session)),
            store,
            FakeBiometricUnlock(),
            FakeSessionStore(),
        )

        viewModel.login("afhaler-a@mail.com", "test-password")
        viewModel.logout()

        assertEquals(AuthUiState.Waiting, viewModel.uiState.value)
        assertNull(store.session.first())

        viewModel.login("afhaler-a@mail.com", "test-password")

        assertEquals(AuthUiState.Done, viewModel.uiState.value)
        assertEquals(session, store.session.first())
    }

    // Only a 401 is "wrong email or password"; every other answer of the server is the general error.
    @Test
    fun showsAGeneralErrorForAServerError() = runTest {
        val store = FakeSessionStore()
        val failure = ApiResult.Failure(ApiError.Http(500, "Internal server error"))
        val viewModel = AuthViewModel(FakeAuthRepository(failure), store, FakeBiometricUnlock(), FakeSessionStore())

        viewModel.login("afhaler-a@mail.com", "test-password")

        assertEquals(AuthUiState.Error, viewModel.uiState.value)
        assertNull(store.session.first())
    }

    @Test
    fun showsAGeneralErrorWhenThereIsNoNetwork() = runTest {
        val store = FakeSessionStore()
        val viewModel = AuthViewModel(
            FakeAuthRepository(ApiResult.Failure(ApiError.Network)),
            store,
            FakeBiometricUnlock(),
            FakeSessionStore(),
        )

        viewModel.login("afhaler-a@mail.com", "test-password")

        assertEquals(AuthUiState.Error, viewModel.uiState.value)
        assertNull(store.session.first())
    }

    @Test
    fun ignoresASecondLoginWhileSaving() = runTest {
        val repository = GatedAuthRepository(Session("test-token", Role.COLLECTOR, null))
        val viewModel = AuthViewModel(repository, FakeSessionStore(), FakeBiometricUnlock(), FakeSessionStore())

        viewModel.login("afhaler-a@mail.com", "test-password")
        assertEquals(AuthUiState.Saving, viewModel.uiState.value)

        // The second tap arrives while the first login is still running.
        viewModel.login("afhaler-a@mail.com", "test-password")
        repository.release()

        assertEquals(1, repository.loginCalls)
        assertEquals(AuthUiState.Done, viewModel.uiState.value)
    }

    @Test
    fun logoutGivesAnErrorWhenTheSessionCannotBeCleared() = runTest {
        val session = Session("test-token", Role.COLLECTOR, null)
        val viewModel = AuthViewModel(
            FakeAuthRepository(ApiResult.Failure(ApiError.Network)),
            StoreThatCannotClear(session),
            FakeBiometricUnlock(),
            FakeSessionStore(),
        )

        viewModel.logout()

        // The session is still there, so the user is still logged in.
        assertEquals(AuthUiState.Error, viewModel.uiState.value)
    }

    // ---- Registering (US-13) ----

    @Test
    fun savesTheSessionAndIsDoneAfterASuccessfulRegistration() = runTest {
        val session = Session("test-token", Role.COLLECTOR, null)
        val store = FakeSessionStore()
        val viewModel = AuthViewModel(
            FakeAuthRepository(ApiResult.Success(session)),
            store,
            FakeBiometricUnlock(),
            FakeSessionStore(),
        )

        viewModel.register("afhaler-a@mail.com", "Afhaler A", "test-password")

        assertEquals(session, store.session.first())
        assertEquals(AuthUiState.Done, viewModel.uiState.value)
    }

    @Test
    fun showsTheFieldForAShortPassword() = runTest {
        val failure = ApiResult.Failure(ApiError.Http(400, "Password must be at least 8 characters", "password"))
        val repository = FakeAuthRepository(ApiResult.Failure(ApiError.Network), registerResult = failure)
        val viewModel = AuthViewModel(repository, FakeSessionStore(), FakeBiometricUnlock(), FakeSessionStore())

        viewModel.register("afhaler-a@mail.com", "Afhaler A", "short")

        assertEquals(AuthUiState.InvalidField("password"), viewModel.uiState.value)
    }

    @Test
    fun showsEmailTakenForAConflict() = runTest {
        val failure = ApiResult.Failure(ApiError.Http(409, "Email is already registered"))
        val repository = FakeAuthRepository(ApiResult.Failure(ApiError.Network), registerResult = failure)
        val viewModel = AuthViewModel(repository, FakeSessionStore(), FakeBiometricUnlock(), FakeSessionStore())

        viewModel.register("afhaler-a@mail.com", "Afhaler A", "test-password")

        assertEquals(AuthUiState.EmailTaken, viewModel.uiState.value)
    }

    @Test
    fun tellsTheUserToLogInWhenTheLoginAfterTheRegistrationFails() = runTest {
        val store = FakeSessionStore()
        // The registration works, but the login that follows does not.
        val repository = FakeAuthRepository(ApiResult.Failure(ApiError.Network))
        val viewModel = AuthViewModel(repository, store, FakeBiometricUnlock(), FakeSessionStore())

        viewModel.register("afhaler-a@mail.com", "Afhaler A", "test-password")

        assertEquals(AuthUiState.RegisteredNotLoggedIn, viewModel.uiState.value)
        assertNull(store.session.first())
    }

    @Test
    fun returnsToWaitingAfterTheErrorIsShown() = runTest {
        val session = Session("test-token", Role.COLLECTOR, null)
        val viewModel = AuthViewModel(
            FakeAuthRepository(ApiResult.Failure(ApiError.Network)),
            StoreThatCannotClear(session),
            FakeBiometricUnlock(),
            FakeSessionStore(),
        )
        viewModel.logout()

        viewModel.errorShown()

        assertEquals(AuthUiState.Waiting, viewModel.uiState.value)
    }
}

/**
 * Answers every login and registration with the results it was created with, like a repository on a fake server.
 * Not private: AuthViewModelFingerprintTest uses it too.
 */
class FakeAuthRepository(
    var result: ApiResult<Session>,
    var registerResult: ApiResult<Unit> = ApiResult.Success(Unit),
) : AuthRepository {
    override suspend fun login(email: String, password: String): ApiResult<Session> = result

    override suspend fun register(email: String, displayName: String, password: String): ApiResult<Unit> =
        registerResult
}

/** A store whose save always fails, like a DataStore that cannot write to disk. */
private class StoreThatCannotSave : SessionStore {
    override val session: Flow<Session?> = flowOf(null)

    override suspend fun save(session: Session): Unit = throw IOException("The disk is full.")

    override suspend fun clear() = Unit
}

/** A repository that waits until the test releases it, so a test can tap again while a login is running. */
private class GatedAuthRepository(private val session: Session) : AuthRepository {
    private val gate = CompletableDeferred<Unit>()

    var loginCalls = 0
        private set

    override suspend fun login(email: String, password: String): ApiResult<Session> {
        loginCalls++
        gate.await()
        return ApiResult.Success(session)
    }

    override suspend fun register(email: String, displayName: String, password: String): ApiResult<Unit> =
        ApiResult.Success(Unit)

    fun release() {
        gate.complete(Unit)
    }
}

/** A store that holds a session but cannot remove it, like a DataStore that cannot write to disk. */
private class StoreThatCannotClear(initial: Session) : SessionStore {
    override val session: Flow<Session?> = flowOf(initial)

    override suspend fun save(session: Session) = Unit

    override suspend fun clear(): Unit = throw IOException("The disk is full.")
}
