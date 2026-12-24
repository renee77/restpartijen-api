package nl.restpartijen.app.reservation

import nl.restpartijen.app.core.reservation.ReservationRepository
import nl.restpartijen.app.reservation.data.KtorReservationRepository
import org.koin.dsl.module

/** Koin definitions of the reservation feature: its repositories and ViewModels (A-29). */
val reservationModule = module {
    single<ReservationRepository> { KtorReservationRepository(get()) }
}
