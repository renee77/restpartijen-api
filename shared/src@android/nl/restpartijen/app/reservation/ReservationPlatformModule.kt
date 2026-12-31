package nl.restpartijen.app.reservation

import nl.restpartijen.app.reservation.data.FusedLocationProvider
import nl.restpartijen.app.reservation.data.LocationProvider
import org.koin.android.ext.koin.androidContext
import org.koin.dsl.module

/** Android implementations of the interfaces that the reservation code declares (A-29, FTD §8.8). */
val reservationPlatformModule = module {
    // The position of the device, for the distance in Discover (US-04).
    single<LocationProvider> { FusedLocationProvider(androidContext()) }
}
