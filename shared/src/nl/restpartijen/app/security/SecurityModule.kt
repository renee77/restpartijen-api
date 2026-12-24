package nl.restpartijen.app.security

import nl.restpartijen.app.core.session.persistedSessionStoreName
import nl.restpartijen.app.security.data.AuthRepository
import nl.restpartijen.app.security.data.KtorAuthRepository
import nl.restpartijen.app.security.ui.AuthViewModel
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

/** Koin definitions of the security feature: its repositories and ViewModels (A-29). */
val securityModule = module {
    single<AuthRepository> { KtorAuthRepository(get()) }

    viewModel { AuthViewModel(get(), get(), get(), get(persistedSessionStoreName)) }
}
