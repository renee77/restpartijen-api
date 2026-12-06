package nl.restpartijen.app.core.permission

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.setValue

/**
 * What a permission gate remembers while it asks for one runtime permission. It holds no Android code, so a plain
 * JVM test can check it; the gate itself talks to Android and passes on what it hears.
 *
 * A plain state holder class, as Google advises for UI logic that has outgrown its composable (Android Developers,
 * "State holders and UI state"). Not a ViewModel: the facts come from the permissions API, which belongs to the UI.
 *
 * The primary constructor is private: only [saver] may bring back what the gate remembered itself.
 */
class PermissionRequestState private constructor(
    granted: Boolean,
    showRationale: Boolean,
    alreadyAsked: Boolean,
    notNow: Boolean,
    // True while Android's dialog is open. Not Compose state: nothing on the screen depends on it.
    private var dialogOpen: Boolean,
) {
    /**
     * The state at the start of a run: nothing asked yet, no "Niet nu", no dialog open.
     *
     * @param granted whether the permission is granted now, read from Android by the gate.
     * @param showRationale Android's shouldShowRequestPermissionRationale now, read by the gate.
     */
    constructor(granted: Boolean, showRationale: Boolean) : this(
        granted = granted,
        showRationale = showRationale,
        alreadyAsked = false,
        notNow = false,
        dialogOpen = false,
    )

    /**
     * What the gate knows right now; [nextPermissionStep] picks the next step from it. Held in Compose state, so
     * the gate redraws when a fact changes. Only this class changes it.
     */
    var facts by mutableStateOf(
        PermissionFacts(granted = granted, notNow = notNow, showRationale = showRationale, alreadyAsked = alreadyAsked),
    )
        private set

    /**
     * Call this before opening Android's dialog. True means: open it now. False means one is already open, so the
     * caller does nothing; a second dialog would lie on top of the first.
     */
    fun tryOpenDialog(): Boolean {
        if (dialogOpen) return false
        dialogOpen = true
        return true
    }

    /**
     * Call this when Android delivers the user's answer to its dialog. The dialog is closed again and has now been
     * shown during this run. [granted] is the answer; [showRationale] is read from Android after the answer,
     * because a denial changes it.
     */
    fun onDialogAnswered(granted: Boolean, showRationale: Boolean) {
        dialogOpen = false
        facts = facts.copy(granted = granted, showRationale = showRationale, alreadyAsked = true)
    }

    /**
     * Call this every time the app comes back to the front, for example from the phone's settings, where the user
     * may have turned the permission on (FTD §15, rule 2). Only the two facts Android knows are read again; what
     * the gate remembers itself (asked before, "Niet nu", an open dialog) stays as it is.
     */
    fun onResumed(granted: Boolean, showRationale: Boolean) {
        facts = facts.copy(granted = granted, showRationale = showRationale)
    }

    /**
     * Call this when the user chooses "Niet nu" on the explanation screen. The app then opens without the
     * permission. Android does not know about this choice, so it is not a denial.
     */
    fun onNotNow() {
        facts = facts.copy(notNow = true)
    }

    companion object {
        /**
         * Lets rememberSaveable keep the state across a rotation and when Android clears the app.
         *
         * Only what the gate remembers itself is saved: asked during this run, "Niet nu", and an open dialog. What
         * Android knows is not saved, because it can change while the app is gone: pass in [granted] and
         * [showRationale] as the gate reads them from Android at that moment.
         */
        fun saver(granted: Boolean, showRationale: Boolean): Saver<PermissionRequestState, Any> =
            listSaver<PermissionRequestState, Boolean>(
                save = { listOf(it.facts.alreadyAsked, it.facts.notNow, it.dialogOpen) },
                restore = { (alreadyAsked, notNow, dialogOpen) ->
                    PermissionRequestState(granted, showRationale, alreadyAsked, notNow, dialogOpen)
                },
            )
    }
}
