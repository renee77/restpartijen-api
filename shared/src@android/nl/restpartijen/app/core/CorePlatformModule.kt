package nl.restpartijen.app.core

import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.engine.okhttp.OkHttp
import nl.restpartijen.app.core.network.ApiConfig
import nl.restpartijen.app.core.session.SessionLogger
import nl.restpartijen.app.core.session.SessionStore
import nl.restpartijen.app.core.session.encryptedSessionStore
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

    // The encrypted session store (A-13, GB-3). This is the only definition of SessionStore: a second one makes
    // the app fail at start-up (strict mode, A-29). Tests use FakeSessionStore, which lives in test/.
    // The logger only exists in a debug build (debugModule), so a release build gets null and logs nothing
    // (FTD §16.6, #96).
    single<SessionStore> { encryptedSessionStore(androidContext(), getOrNull<SessionLogger>()) }
}
