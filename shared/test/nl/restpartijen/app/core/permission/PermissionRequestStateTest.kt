package nl.restpartijen.app.core.permission

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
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
}
