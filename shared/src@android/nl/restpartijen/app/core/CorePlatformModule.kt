package nl.restpartijen.app.core

import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.engine.okhttp.OkHttp
import nl.restpartijen.app.core.network.ApiConfig
import nl.restpartijen.app.core.session.MemorySessionStore
import nl.restpartijen.app.core.session.SessionLogger
import nl.restpartijen.app.core.session.SessionStore
import nl.restpartijen.app.core.session.encryptedSessionStore
import nl.restpartijen.app.core.session.persistedSessionStoreName
import nl.restpartijen.app.core.theme.ThemeStore
import nl.restpartijen.app.core.theme.themeStore
import org.koin.android.ext.koin.androidContext
import org.koin.dsl.module

/** Android implementations of the interfaces that the core code declares (A-29, FTD §8.8). */
val corePlatformModule = module {
    // OkHttp is the Android engine, so it lives here and not in coreModule (A-29). Tests use MockEngine instead.
    single<HttpClientEngine> { OkHttp.create() }

    // The only place that holds the address of the API (FTD §11.1). 10.0.2.2 is the Android emulator's alias for
    // 127.0.0.1 on the development machine, where the server runs. A real phone needs the laptop's address in
    // the local network instead (O-14).
    single { ApiConfig(host = "10.0.2.2") }

    // The session in use (US-14, option 1): always memory. The whole app reads it, including the HTTP client, so the
    // token of a login that the user did not want to keep never reaches the device.
    single<SessionStore> { MemorySessionStore() }

    // The session kept on the device (A-13, GB-3): the ordinary encrypted store. It is a SessionStore with a name,
    // so it does not make the app fail at start-up (strict mode, A-29), and only AuthViewModel asks for it. It is used
    // on a device without a fingerprint. The logger only exists in a debug build (debugModule), so a release build
    // gets null and logs nothing (FTD §16.6, #96).
    single<SessionStore>(persistedSessionStoreName) {
        encryptedSessionStore(androidContext(), getOrNull<SessionLogger>())
    }

    // The theme choice (US-15). The one place that creates its DataStore: there may be only one per file.
    single<ThemeStore> { themeStore(androidContext()) }
}
