package nl.restpartijen.app.core.route

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

/**
 * A route of this app: every screen that can be on a back stack implements it (FTD §8.4, A-23).
 *
 * It has no members, like [NavKey]; what it adds is in `sealed` and `@Serializable`. Sealed means the compiler knows
 * every route, because a sealed type only allows implementations in this package and module. That lets
 * appSavedStateConfiguration register all routes with subclassesOfSealed, which the common rememberNavBackStack needs
 * to save the back stacks on every platform (#186). A new route only has to implement AppRoute to be saved too.
 */
// Gives AppRoute the serializer that lists its subclasses; subclassesOfSealed reads that list and throws an
// IllegalArgumentException without it.
@Serializable
sealed interface AppRoute : NavKey
