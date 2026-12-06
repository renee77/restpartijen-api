package nl.restpartijen.app.core.permission

import androidx.compose.runtime.saveable.SaverScope
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/**
 * What the permission gate remembers while it asks for one runtime permission, without Android (#153, E-03).
 * The rule that picks the next step from the facts has its own test: PermissionRuleTest.
 */
class PermissionRequestStateTest {
    // A first start: not granted, never denied.
    private val state = PermissionRequestState(granted = false, showRationale = false)

    @Test
    fun startsWithTheFactsFromAndroidAndNothingAskedYet() {
        val expected = PermissionFacts(granted = false, notNow = false, showRationale = false, alreadyAsked = false)

        assertEquals(expected, state.facts)
    }

    // A rotation runs the AskSystem effect again, and a fast double tap on "Opnieuw vragen" asks twice. Only the
    // first may open Android's dialog: a second one would lie on top of the first.
    @Test
    fun opensTheDialogOnlyOnceWhileItIsOpen() {
        assertTrue(state.tryOpenDialog())

        assertFalse(state.tryOpenDialog())
    }

    // The user denies: Android says "not granted" and now allows a rationale. The dialog has been shown this run.
    @Test
    fun remembersTheAnswerToTheDialog() {
        state.tryOpenDialog()

        state.onDialogAnswered(granted = false, showRationale = true)

        val expected = PermissionFacts(granted = false, notNow = false, showRationale = true, alreadyAsked = true)
        assertEquals(expected, state.facts)
    }

    // The user allows: the answer itself opens the app, without waiting for the app to come back to the front.
    @Test
    fun remembersThatTheUserAllowedInTheDialog() {
        state.tryOpenDialog()

        state.onDialogAnswered(granted = true, showRationale = false)

        val expected = PermissionFacts(granted = true, notNow = false, showRationale = false, alreadyAsked = true)
        assertEquals(expected, state.facts)
    }

    // Without this, "Opnieuw vragen" on the explanation screen would do nothing after the first denial (E-09).
    @Test
    fun mayOpenTheDialogAgainAfterAnAnswer() {
        state.tryOpenDialog()

        state.onDialogAnswered(granted = false, showRationale = true)

        assertTrue(state.tryOpenDialog())
    }

    // The user turned the permission on in the phone's settings and comes back (FTD §15, rule 2).
    @Test
    fun readsTheFactsFromAndroidAgainWhenTheAppComesBack() {
        state.onResumed(granted = true, showRationale = false)

        val expected = PermissionFacts(granted = true, notNow = false, showRationale = false, alreadyAsked = false)
        assertEquals(expected, state.facts)
    }

    // The user denied once in another run of the app: Android then allows a rationale, and the gate must see it.
    @Test
    fun readsTheRationaleFromAndroidAgainWhenTheAppComesBack() {
        state.onResumed(granted = false, showRationale = true)

        val expected = PermissionFacts(granted = false, notNow = false, showRationale = true, alreadyAsked = false)
        assertEquals(expected, state.facts)
    }

    // Coming back changes only what Android knows. The gate still knows that it asked during this run; without
    // that, it would open Android's dialog again instead of saying where to turn the permission on.
    @Test
    fun keepsWhatItRemembersItselfWhenTheAppComesBack() {
        state.tryOpenDialog()
        state.onDialogAnswered(granted = false, showRationale = false)

        state.onResumed(granted = false, showRationale = false)

        val expected = PermissionFacts(granted = false, notNow = false, showRationale = false, alreadyAsked = true)
        assertEquals(expected, state.facts)
    }

    // Only the answer closes the dialog. Coming back does not, so no second dialog can open on top of the first.
    @Test
    fun keepsTheDialogOpenWhenTheAppComesBack() {
        state.tryOpenDialog()

        state.onResumed(granted = false, showRationale = false)

        assertFalse(state.tryOpenDialog())
    }

    @Test
    fun remembersNotNow() {
        state.onNotNow()

        val expected = PermissionFacts(granted = false, notNow = true, showRationale = false, alreadyAsked = false)
        assertEquals(expected, state.facts)
    }

    // A rotation, or Android clearing the app, builds the gate again. It must then still know what it remembered
    // itself: that it asked during this run, and "Niet nu".
    @Test
    fun remembersWhatItKnewItselfAfterBeingRestored() {
        state.tryOpenDialog()
        state.onDialogAnswered(granted = false, showRationale = true)
        state.onNotNow()

        val restored = saveAndRestore(state, granted = false, showRationale = true)

        val expected = PermissionFacts(granted = false, notNow = true, showRationale = true, alreadyAsked = true)
        assertEquals(expected, restored.facts)
    }

    // Only "Niet nu", nothing asked: the two saved facts must not change places when the gate is built again.
    @Test
    fun keepsNotNowApartFromAskedAfterBeingRestored() {
        state.onNotNow()

        val restored = saveAndRestore(state, granted = false, showRationale = false)

        val expected = PermissionFacts(granted = false, notNow = true, showRationale = false, alreadyAsked = false)
        assertEquals(expected, restored.facts)
    }

    // What Android knows is not saved: the user may have turned the permission on in the settings while the app
    // was gone. The gate reads those two facts again and passes them in.
    @Test
    fun takesTheFactsFromAndroidWhenItIsRestored() {
        val restored = saveAndRestore(state, granted = true, showRationale = false)

        val expected = PermissionFacts(granted = true, notNow = false, showRationale = false, alreadyAsked = false)
        assertEquals(expected, restored.facts)
    }

    // A rotation while Android's dialog is open: the dialog is still there, so the rebuilt gate must not open a
    // second one on top of it.
    @Test
    fun keepsTheDialogOpenAfterBeingRestored() {
        state.tryOpenDialog()

        val restored = saveAndRestore(state, granted = false, showRationale = false)

        assertFalse(restored.tryOpenDialog())
    }

    // Saves and restores the way rememberSaveable does, without Compose. granted and showRationale are what the
    // gate reads from Android at the moment it is built again.
    private fun saveAndRestore(
        state: PermissionRequestState,
        granted: Boolean,
        showRationale: Boolean,
    ): PermissionRequestState {
        val saver = PermissionRequestState.saver(granted = granted, showRationale = showRationale)
        // Every value may be saved here; on a phone, Android decides that.
        val saved = with(saver) { SaverScope { true }.save(state) }
        return assertNotNull(saver.restore(assertNotNull(saved)))
    }
}
