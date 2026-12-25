package nl.restpartijen.app.product.data

import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalTime

/**
 * The opening and closing time of a supplier on one open day of the week (US-10, FTD §5.2). Kept apart from the DTOs of
 * the API, so a change in the API stays inside the repository.
 *
 * A closed day has no OpeningHours: it is missing from the week, as on the server. The switch between open and closed
 * belongs to the form, so it is part of the UI state and not of this model.
 *
 * @property day the day of the week these hours apply to
 * @property opensAt the opening time on the clock of the shop, in whole minutes
 * @property closesAt the closing time on the clock of the shop, in whole minutes. Not checked here: the form shows its
 *   own message when it is not after [opensAt], and the server refuses it with a 422
 */
data class OpeningHours(val day: DayOfWeek, val opensAt: LocalTime, val closesAt: LocalTime)
