package nl.restpartijen.app

import android.app.Application
import android.content.pm.ApplicationInfo
import org.koin.android.ext.koin.androidContext
import org.koin.android.ext.koin.androidLogger
import org.koin.core.context.startKoin

// Starts Koin once for the whole app, before any screen exists.
class RestpartijenApplication : Application() {
    override fun onCreate() {
        super.onCreate()

        // flags is a bitmask; FLAG_DEBUGGABLE is set in a debug build and off in release (the toolchain sets
        // release.isDebuggable = false). One check decides all logging, so release logs nothing (FTD §16.6, #96).
        val isDebuggable = (applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0

        startKoin {
            // Writes what Koin does to Logcat, only in debug.
            if (isDebuggable) androidLogger()
            // Gives Koin the app's Context, so modules can use androidContext() (DataStore needs it).
            androidContext(this@RestpartijenApplication)
            // A second definition of the same type fails at start-up instead of silently replacing the first,
            // for example a FakeSessionStore winning over the encrypted one (Koin's strict mode).
            allowOverride(false)
            // The shared code and its Android implementations (A-29).
            modules(koinModules)
            // Only in debug: gives the HttpClient its logger. Each modules() call adds to what is already loaded.
            if (isDebuggable) modules(debugModule)
        }
    }
}
