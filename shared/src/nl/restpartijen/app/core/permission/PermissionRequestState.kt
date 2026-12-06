package nl.restpartijen.app.core.permission

/**
 * What a permission gate remembers while it asks for one runtime permission. It holds no Android code, so a plain
 * JVM test can check it; the gate itself talks to Android and passes on what it hears.
 *
 * A plain state holder class, as Google advises for UI logic that has outgrown its composable (Android Developers,
 * "State holders and UI state"). Not a ViewModel: the facts come from the permissions API, which belongs to the UI.
 */
class PermissionRequestState {
    // True while Android's dialog is open.
    private var dialogOpen = false

    /**
     * Call this before opening Android's dialog. True means: open it now. False means one is already open, so the
     * caller does nothing; a second dialog would lie on top of the first.
     */
    fun tryOpenDialog(): Boolean {
        if (dialogOpen) return false
        dialogOpen = true
        return true
    }
}
