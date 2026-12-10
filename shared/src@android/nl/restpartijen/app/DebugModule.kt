package nl.restpartijen.app

import android.util.Log
import io.ktor.client.plugins.logging.ANDROID
import io.ktor.client.plugins.logging.Logger
import nl.restpartijen.app.core.session.SessionLogger
import org.koin.dsl.module

/**
 * Koin definitions that only a debug build loads: RestpartijenApplication adds this module next to [koinModules]
 * * when the app is debuggable (#96). A release build never loads it, so the app must work without anything in here.
 */
val debugModule =
    module {
        // coreModule picks this Logger up with getOrNull(), so the HttpClient logs every request to Logcat
        // (tag "Ktor Client"). Without this module there is no Logger and the client logs nothing (FTD §16.6).
        single<Logger> { Logger.ANDROID }

        // encryptedSessionStore picks this up with getOrNull(): when the key set cannot be used, the app warns in
        // Logcat (tag "SessionStorage"). The message holds only the class name of the error, never data. A release
        // build never loads this module, so our session code logs nothing there. Tink itself can still write a
        // warning (Log.w) when the Keystore fails; that message holds no session data (FTD §16.6).
        single<SessionLogger> { SessionLogger { message -> Log.w("SessionStorage", message) } }
    }
