package nl.restpartijen.app.reservation.ui

import nl.restpartijen.app.core.permission.PermissionStep
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/**
 * Which card Discover shows for each step of the permission rule of FTD §15 (US-04, #164). The rule itself is tested in
 * PermissionRuleTest.
 */
class LocationNoticeMappingTest {
    // Allowed, or "Niet nu": there is nothing to tell.
    @Test
    fun showingTheAppNeedsNoNotice() {
        assertNull(PermissionStep.ShowApp.toLocationNotice())
    }

    // Discover does not open the question of Android by itself: that would close the fingerprint question (US-14).
    @Test
    fun askingTheSystemWaitsForATapOnTheNotice() {
        assertEquals(LocationNoticeKind.NOT_ASKED_YET, PermissionStep.AskSystem.toLocationNotice())
    }

    @Test
    fun afterOneRefusalTheNoticeCanAskAgain() {
        assertEquals(LocationNoticeKind.CAN_ASK_AGAIN, PermissionStep.ExplainAndAskAgain.toLocationNotice())
    }

    @Test
    fun afterAFinalRefusalTheNoticePointsToTheSettings() {
        assertEquals(LocationNoticeKind.TURN_ON_IN_SETTINGS, PermissionStep.ExplainWhereToTurnOn.toLocationNotice())
    }
}
