package nl.restpartijen.app.navigation

import nl.restpartijen.app.core.route.DiscoverRoute
import nl.restpartijen.app.core.route.OpeningHoursRoute
import nl.restpartijen.app.core.route.ReservationsRoute
import shared.generated.resources.Res
import shared.generated.resources.opening_hours_title
import shared.generated.resources.tab_discover
import shared.generated.resources.tab_reservations
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Tests of the title that a route gives to the top app bar (#206). Only the routes that have moved their title to the
 * bar are here: a test that another route has no title yet would fail as soon as its screen moves.
 */
class RouteTitleTest {
    @Test
    fun givesDiscoverTheNameOfItsTab() {
        assertEquals(Res.string.tab_discover, DiscoverRoute.title)
    }

    @Test
    fun givesReservationsTheNameOfItsTab() {
        assertEquals(Res.string.tab_reservations, ReservationsRoute.title)
    }

    // Without a title this screen would have no way back: the arrow is next to the title.
    @Test
    fun givesOpeningHoursItsOwnTitle() {
        assertEquals(Res.string.opening_hours_title, OpeningHoursRoute.title)
    }
}
