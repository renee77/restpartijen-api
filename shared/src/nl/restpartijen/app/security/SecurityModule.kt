package nl.restpartijen.app.security

import nl.restpartijen.app.core.session.persistedSessionStoreName
import nl.restpartijen.app.security.data.AuthRepository
import nl.restpartijen.app.security.data.BiometricUnlock
import nl.restpartijen.app.security.data.KtorAuthRepository
import nl.restpartijen.app.security.data.NoBiometricUnlock
import nl.restpartijen.app.security.ui.AuthViewModel
import nl.restpartijen.app.security.ui.LoginViewModel
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

/** Koin definitions of the security feature: its repositories and ViewModels (A-29). */
val securityModule = module {
    single<AuthRepository> { KtorAuthRepository(get()) }

    // TEMPORARY: the test login with two buttons. Removed when the real login screen replaces it (O-20).
    viewModel { LoginViewModel(get()) }

    viewModel { AuthViewModel(get(), get(), get(), get(persistedSessionStoreName)) }
}
