package nl.restpartijen.app.navigation

import androidx.navigation3.runtime.NavKey
import nl.restpartijen.app.core.model.Role
import nl.restpartijen.app.core.navigation.DiscoverRoute
import nl.restpartijen.app.core.navigation.MyOfferRoute
import nl.restpartijen.app.core.navigation.ReservationsRoute
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.StringResource
import shared.generated.resources.Res
import shared.generated.resources.search
import shared.generated.resources.shopping_bag
import shared.generated.resources.storefront
import shared.generated.resources.tab_discover
import shared.generated.resources.tab_my_offers
import shared.generated.resources.tab_reservations

/** The three tabs of the bottom bar (FTD §8.4), each with the route at the bottom of its own back stack. */
enum class TopLevelTab(val root: NavKey, val label: StringResource, val icon: DrawableResource) {
    DISCOVER(DiscoverRoute, Res.string.tab_discover, Res.drawable.search),
    RESERVATIONS(ReservationsRoute, Res.string.tab_reservations, Res.drawable.shopping_bag),
    MY_OFFER(MyOfferRoute, Res.string.tab_my_offers, Res.drawable.storefront),
}

/**
 * The tabs the bar shows for [role] (decision 6, §16.2): all three when nobody is logged in or for a supplier or
 * admin; without My offer for a collector. Hiding a tab is no security: the API decides.
 */
fun visibleTabs(role: Role?): List<TopLevelTab> = if (role == Role.COLLECTOR) {
    TopLevelTab.entries - TopLevelTab.MY_OFFER
} else {
    TopLevelTab.entries
}
