package nl.restpartijen.app.core.session

/**
 * Decides whether a stored key set may be used (L-01, O-22). Tink can write the key set unencrypted when the
 * Keystore fails, and a later start reads it and still says that the Keystore is used. So we mark a key set
 * that was made while the Keystore worked. A key set without that mark is not trusted.
 */
internal fun keysetIsTrusted(hasKeyset: Boolean, isMarked: Boolean): Boolean = !hasKeyset || isMarked
