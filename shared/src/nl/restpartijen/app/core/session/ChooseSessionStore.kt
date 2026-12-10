package nl.restpartijen.app.core.session

/**
 * Chooses where the session lives. When the platform protects the encryption key ([keyIsProtected]), the session
 * goes in the encrypted store. Otherwise it stays in memory, so no token is written to the device unprotected
 * (FTD §16.3). [encryptedStore] is only called when it is needed.
 */
internal fun chooseSessionStore(keyIsProtected: Boolean, encryptedStore: () -> SessionStore): SessionStore =
    // ... your own body stays as it is, with keystoreIsUsed replaced by keyIsProtected
    if (keyIsProtected) encryptedStore() else MemorySessionStore()
