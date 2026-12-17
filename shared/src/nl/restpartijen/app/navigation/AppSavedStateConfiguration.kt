package nl.restpartijen.app.navigation

import androidx.navigation3.runtime.NavKey
import androidx.savedstate.serialization.SavedStateConfiguration
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.modules.SerializersModule
import kotlinx.serialization.modules.polymorphic
import nl.restpartijen.app.core.route.AppRoute

/**
 * Tells Navigation 3 how to save and restore the back stacks of the tabs, on every platform (#186).
 *
 * A back stack holds its routes as [NavKey]. To restore one, the library must know which classes can be behind a
 * NavKey. On Android alone, rememberNavBackStack found that out through reflection; the common version, which jvm
 * needs too, asks for this configuration and refuses the default one (rememberNavBackStack, Navigation 3 1.2.0).
 * Every route implements [AppRoute], so a new route is saved without a change here.
 */
// subclassesOfSealed is still experimental in kotlinx.serialization 1.13.0.
@OptIn(ExperimentalSerializationApi::class)
val appSavedStateConfiguration = SavedStateConfiguration {
    serializersModule = SerializersModule {
        // The back stack stores each route as a NavKey, so the routes are registered as the subclasses of NavKey.
        polymorphic(NavKey::class) {
            // Registers every class that implements the sealed AppRoute. This needs AppRoute itself to be
            // @Serializable; without it, building this configuration throws an IllegalArgumentException.
            subclassesOfSealed<AppRoute>()
        }
    }
}
