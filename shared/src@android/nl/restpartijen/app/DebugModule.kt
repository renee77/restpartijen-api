package nl.restpartijen.app

import io.ktor.client.plugins.logging.ANDROID
import io.ktor.client.plugins.logging.Logger
import org.koin.dsl.module

/**
 * Koin definitions that only a debug build loads: RestpartijenApplication adds this module next to [koinModules]
 * when the app is debuggable (#96). A release build never loads it, so the app must work without anything in here.
 */
val debugModule =
    module {
        // coreModule picks this Logger up with getOrNull(), so the HttpClient logs every request to Logcat
        // (tag "Ktor Client"). Without this module there is no Logger and the client logs nothing (FTD §16.6).
        single<Logger> { Logger.ANDROID }
    }
