package nl.restpartijen.app.core.permission

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * What the permission gate remembers while it asks for one runtime permission, without Android (#153, E-03).
 * The rule that picks the next step from the facts has its own test: PermissionRuleTest.
 */
class PermissionRequestStateTest {
    private val state = PermissionRequestState()

    // A rotation runs the AskSystem effect again, and a fast double tap on "Opnieuw vragen" asks twice. Only the
    // first may open Android's dialog: a second one would lie on top of the first.
    @Test
    fun opensTheDialogOnlyOnceWhileItIsOpen() {
        assertTrue(state.tryOpenDialog())

        assertFalse(state.tryOpenDialog())
    }
}
