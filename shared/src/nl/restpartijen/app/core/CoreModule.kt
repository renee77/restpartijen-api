package nl.restpartijen.app.core

import nl.restpartijen.app.core.network.createHttpClient
import org.koin.dsl.module

/** Koin definitions of the shared core that every feature uses; Android parts are in corePlatformModule (A-29). */
val coreModule = module {
    // One client for the whole app, so every repository uses the same settings (FTD §8.6).
    // The engine and the SessionStore come from corePlatformModule. The Logger comes from debugModule, which only
    // a debug build loads; in release there is none, so getOrNull() gives null and the client logs nothing (#96).
    single { createHttpClient(get(), get(), getOrNull()) }
}
