package nl.restpartijen.app.core

import io.ktor.client.plugins.logging.Logger
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import nl.restpartijen.app.core.network.ApiClient
import nl.restpartijen.app.core.network.createHttpClient
import nl.restpartijen.app.core.theme.ThemeViewModel
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

/** Koin definitions of the shared core that every feature uses; Android parts are in corePlatformModule (A-29). */
val coreModule = module {
    // One client for the whole app, so every repository uses the same settings (FTD §8.6). Koin has only the
    // ApiClient, not the HttpClient inside it, so a repository cannot skip ApiClient.call (A-34).
    // The engine, the SessionStore and the ApiConfig come from corePlatformModule. The Logger comes from
    // debugModule, which only a debug build loads; in release there is none, so getOrNull() gives null and
    // nothing is logged (#96).
    single {
        val logger = getOrNull<Logger>()
        ApiClient(createHttpClient(get(), get(), get(), logger), logger)
    }

    // Lives as long as the app, so nothing cancels it. SupervisorJob: when one task throws, the scope and its other
    // tasks go on; with an ordinary Job every later task would be cancelled too.
    single<CoroutineScope>(applicationScopeName) {
        CoroutineScope(SupervisorJob() + Dispatchers.Default)
    }

    // The theme choice, for App() and the menu in the top app bar (US-15). The ThemeStore is in corePlatformModule.
    viewModel { ThemeViewModel(get()) }
}
