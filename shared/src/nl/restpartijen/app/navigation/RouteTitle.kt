package nl.restpartijen.app.navigation

import nl.restpartijen.app.core.route.AddProductRoute
import nl.restpartijen.app.core.route.AppRoute
import nl.restpartijen.app.core.route.DiscoverRoute
import nl.restpartijen.app.core.route.LoginRoute
import nl.restpartijen.app.core.route.MyOffersRoute
import nl.restpartijen.app.core.route.OpeningHoursRoute
import nl.restpartijen.app.core.route.ProductDetailRoute
import nl.restpartijen.app.core.route.RegisterRoute
import nl.restpartijen.app.core.route.ReservationsRoute
import nl.restpartijen.app.core.route.SupplierProductDetailRoute
import org.jetbrains.compose.resources.StringResource
import shared.generated.resources.Res
import shared.generated.resources.add_product_title
import shared.generated.resources.login_welcome
import shared.generated.resources.opening_hours_title
import shared.generated.resources.product_detail_title
import shared.generated.resources.register_welcome
import shared.generated.resources.tab_discover
import shared.generated.resources.tab_my_offers
import shared.generated.resources.tab_reservations

/**
 * The title of the screen in the [AppTopBar] (#206). Null means that the screen has not moved to the bar yet; the bar
 * then only has the logo and the buttons.
 *
 * To move a screen to the bar:
 * 1. Give its route a title here, as Discover and Reservations have. It is a fixed name for the page: if there is no
 *    text for it yet, add one to both `values/strings.xml` and `values-nl/strings.xml`.
 * 2. Remove the title and the back button from the screen itself, if it has them. The bar shows the arrow when there is
 *    a screen to go back to.
 *
 * A name that is only known after loading stays on the screen. So Product detail gets a fixed title such as "Product",
 * and keeps the name of the product on the page.
 *
 * There is no `else`, so a new route does not compile until it is added here, with a title or null.
 */
val AppRoute.title: StringResource?
    get() = when (this) {
        DiscoverRoute -> Res.string.tab_discover

        ReservationsRoute -> Res.string.tab_reservations

        MyOffersRoute -> Res.string.tab_my_offers

        LoginRoute -> Res.string.login_welcome

        RegisterRoute -> Res.string.register_welcome

        is ProductDetailRoute -> Res.string.product_detail_title

        OpeningHoursRoute -> Res.string.opening_hours_title

        AddProductRoute -> Res.string.add_product_title

        // Not moved yet: whoever owns the screen does that, with the two steps above.
        is SupplierProductDetailRoute -> null
    }
