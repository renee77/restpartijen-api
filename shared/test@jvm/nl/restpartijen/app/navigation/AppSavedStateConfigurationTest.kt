package nl.restpartijen.app.navigation

import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.serialization.NavBackStackSerializer
import androidx.savedstate.serialization.decodeFromSavedState
import androidx.savedstate.serialization.encodeToSavedState
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.PolymorphicSerializer
import kotlinx.serialization.descriptors.elementNames
import kotlinx.serialization.serializer
import nl.restpartijen.app.core.route.AppRoute
import nl.restpartijen.app.core.route.DiscoverRoute
import nl.restpartijen.app.core.route.LoginRoute
import nl.restpartijen.app.core.route.MyOffersRoute
import nl.restpartijen.app.core.route.OpeningHoursRoute
import nl.restpartijen.app.core.route.ProductDetailRoute
import nl.restpartijen.app.core.route.RegisterRoute
import nl.restpartijen.app.core.route.ReservationDetailRoute
import nl.restpartijen.app.core.route.ReservationsRoute
import nl.restpartijen.app.core.route.SupplierProductDetailRoute
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The configuration that saves the back stacks of the tabs (#186).
 *
 * Outside Android, Navigation 3 saves a back stack only with a SavedStateConfiguration that registers every route
 * (rememberNavBackStack in commonMain of Navigation 3 1.2.0). A route that is missing there breaks only when the stack
 * is saved, after a rotation or when the process is restored, so this test saves one of every route.
 */
class AppSavedStateConfigurationTest {
    // One of every route. The type AppRoute makes the compiler check that each of them belongs to the app's routes;
    // ProductDetailRoute has an argument, so the test also sees that arguments come back.
    private val everyRoute: List<AppRoute> = listOf(
        DiscoverRoute,
        ReservationsRoute,
        MyOffersRoute,
        LoginRoute,
        RegisterRoute,
        ProductDetailRoute(productId = 42),
        SupplierProductDetailRoute(productId = 43),
        OpeningHoursRoute,
        ReservationDetailRoute(reservationId = 44),
    )

    // The serializer that rememberNavBackStack(configuration, ...) itself uses for a back stack.
    private val backStackSerializer = NavBackStackSerializer(PolymorphicSerializer(NavKey::class))

    @Test
    fun aBackStackWithEveryRouteComesBackUnchangedAfterSaving() {
        // Arrange
        val backStack = NavBackStack<NavKey>(*everyRoute.toTypedArray())

        // Act
        val saved = encodeToSavedState(backStackSerializer, backStack, appSavedStateConfiguration)
        val restored = decodeFromSavedState(backStackSerializer, saved, appSavedStateConfiguration)

        // Assert
        assertEquals(everyRoute, restored.toList())
    }

    // The test above only checks the routes in everyRoute. This one fails when a route is added to the app but not to
    // that list, so the list cannot fall behind unnoticed.
    @OptIn(ExperimentalSerializationApi::class) // getPolymorphic and the element names of a descriptor.
    @Test
    fun everyRouteHoldsOneOfEveryAppRoute() {
        // Arrange: the serial names of all subclasses of the sealed AppRoute, as its serializer lists them.
        val namesOfAllRoutes = serializer<AppRoute>().descriptor.getElementDescriptor(1).elementNames.toSet()

        // Act: the serial names under which appSavedStateConfiguration saves the routes in the list.
        val namesInList = everyRoute.map { route ->
            appSavedStateConfiguration.serializersModule.getPolymorphic(NavKey::class, route)?.descriptor?.serialName
        }.toSet()

        // Assert
        assertEquals(namesOfAllRoutes, namesInList)
    }
}
