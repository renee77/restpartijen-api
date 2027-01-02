package nl.restpartijen.app.reservation

import nl.restpartijen.app.core.applicationScopeName
import nl.restpartijen.app.core.reservation.ReservationRepository
import nl.restpartijen.app.reservation.data.KtorReservationRepository
import nl.restpartijen.app.reservation.data.KtorSearchRepository
import nl.restpartijen.app.reservation.data.OwnReservationsRepository
import nl.restpartijen.app.reservation.data.SearchRepository
import nl.restpartijen.app.reservation.ui.DiscoverViewModel
import nl.restpartijen.app.reservation.ui.ReservationDetailViewModel
import nl.restpartijen.app.reservation.ui.ReservationsViewModel
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.binds
import org.koin.dsl.module

/** Koin definitions of the reservation feature: its repositories and ViewModels (A-29). */
val reservationModule = module {
    // One object for both: reserving (K-A2) and the own reservations (US-06, US-11).
    single { KtorReservationRepository(get(), get(applicationScopeName)) } binds
        arrayOf(ReservationRepository::class, OwnReservationsRepository::class)
    single<SearchRepository> { KtorSearchRepository(get()) }
    viewModel { DiscoverViewModel(get(), get()) }
    viewModel { ReservationsViewModel(get(), get()) }
    viewModel { (reservationId: Long) -> ReservationDetailViewModel(get(), get(), reservationId) }
}
