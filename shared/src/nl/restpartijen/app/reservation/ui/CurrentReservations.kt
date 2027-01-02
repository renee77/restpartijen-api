package nl.restpartijen.app.reservation.ui

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.onStart
import nl.restpartijen.app.core.session.SessionStore
import nl.restpartijen.app.reservation.data.OwnReservation
import nl.restpartijen.app.reservation.data.OwnReservationsRepository

/**
 * The reservations of whoever is logged in now, for My reservations and Reservation detail. Null without a session, and
 * until the list of this session has been loaded. So a logout or another account takes the old list away at once.
 */
@OptIn(ExperimentalCoroutinesApi::class)
internal fun OwnReservationsRepository.currentReservations(sessionStore: SessionStore): Flow<List<OwnReservation>?> =
    sessionStore.session.distinctUntilChanged().flatMapLatest { session ->
        if (session == null) {
            flowOf(null)
        } else {
            getOwnReservationsStream(session).onStart<List<OwnReservation>?> { emit(null) }
        }
    }
