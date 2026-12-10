package nl.restpartijen.app.core.session

import kotlinx.coroutines.flow.Flow
import nl.restpartijen.app.core.model.Session

/** Agreement K-A4: Lonneke builds the real, encrypted version (GB-3); everyone reads the session from here. */
interface SessionStore {
    /** The current session, or null when nobody is logged in. Emits again after login and logout. */
    val session: Flow<Session?>

    /**
     * Saves the given session securely.
     *
     * @param session The session to save.
     * @throws IOException If the session could not be written to storage.
     * @throws GeneralSecurityException If the session could not be encrypted securely.
     */
    suspend fun save(session: Session)

    /**
     * Removes the session, so nobody is logged in anymore.
     *
     * @throws IOException If the change could not be written to storage.
     */
    suspend fun clear()
}
