package nl.restpartijen.app.security

import nl.restpartijen.app.security.data.AndroidBiometricUnlock
import nl.restpartijen.app.security.data.BiometricUnlock
import nl.restpartijen.app.security.data.CurrentActivity
import org.koin.android.ext.koin.androidContext
import org.koin.dsl.module

/** Android implementations of the interfaces that the security code declares (A-29, FTD §8.8). */
val securityPlatformModule = module {
    // The activity that is on screen; MainActivity registers itself with it.
    single { CurrentActivity() }

    // The real fingerprint, with its own Keystore key (US-14, A-11, FTD §16.3).
    single<BiometricUnlock> { AndroidBiometricUnlock(androidContext(), get()) }
}
