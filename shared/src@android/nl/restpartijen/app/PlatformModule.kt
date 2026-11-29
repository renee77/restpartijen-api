package nl.restpartijen.app

import nl.restpartijen.app.core.corePlatformModule
import nl.restpartijen.app.product.productPlatformModule
import nl.restpartijen.app.reservation.reservationPlatformModule
import nl.restpartijen.app.security.securityPlatformModule
import org.koin.dsl.module

// Lives in src@android because src cannot see Android code. Not expect/actual: the build accepts it,
// but IntelliJ marks it as an error in a single-platform module (docs/tooling-issues/).

/** All Android implementations of interfaces from the shared code; loaded next to [appModule] (A-29). */
val platformModule =
    module {
        includes(
            corePlatformModule,
            productPlatformModule,
            reservationPlatformModule,
            securityPlatformModule,
        )
    }

/**
 * Every module the app loads at start-up: the shared code and its Android implementations. A debug build also
 * loads [debugModule]. RestpartijenApplication and AppModuleTest both use this list; AppModuleTest checks it on
 * its own (release) and together with debugModule (debug). That RestpartijenApplication loads debugModule only
 * in a debug build is not unit-tested.
 */
val koinModules = listOf(appModule, platformModule)
