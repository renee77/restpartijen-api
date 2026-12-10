package nl.restpartijen.app.core.session

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import nl.restpartijen.app.core.model.Session

/**
 * A [SessionStore] that keeps the session in memory only. It is used when the Android Keystore cannot protect
 * the key, so that no token is written to the device unencrypted (O-7, FTD §16.3). The user is logged out
 * when the app restarts.
 */
internal class MemorySessionStore : SessionStore {

    // Only this class can change the session; the outside world gets a read-only view.
    private val _session = MutableStateFlow<Session?>(null)
    override val session: Flow<Session?> = _session.asStateFlow()

    override suspend fun save(session: Session) {
        _session.value = session
    }

    override suspend fun clear() {
        _session.value = null
    }
}
