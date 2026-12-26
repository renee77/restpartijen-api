package nl.restpartijen.app.product.ui

import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalTime
import nl.restpartijen.app.core.error.ErrorMessage
import org.jetbrains.compose.resources.StringResource

// What a closed day shows once it is switched on (decision Eva, 25 Dec 2026). A day thus always has two times, so the
// form never has to ask for a missing one.
private val DEFAULT_OPENS_AT = LocalTime(8, 0)
private val DEFAULT_CLOSES_AT = LocalTime(18, 0)

/**
 * What the screen Openingstijden shows (US-10, #162, FTD §5.2). One data class and not a sealed interface: the form,
 * with every change in it, stays visible while the week is sent and after an error.
 *
 * @property days the seven days of the form, from Monday to Sunday; empty as long as the week has not been fetched
 * @property loading true while the week is being fetched. True from the start, so the screen never opens empty
 * @property sending true while the week is being sent, so the whole form is off: no second request goes out, and the
 *   supplier cannot make a change that is not sent
 * @property error a message that is not about one day; null when there is none. Without [days] fetching the week failed
 *   and there is only this message; with [days] it stands above the save button, such as no network or no open day
 * @property canRetry whether fetching the week again can help after it failed. Not for a failed save: there the save
 *   button is the way to try again
 * @property saved true once the API has stored the week; the screen reacts by going back to My offer
 */
data class OpeningHoursUiState(
    val days: List<DayInput> = emptyList(),
    val loading: Boolean = true,
    val sending: Boolean = false,
    val error: ErrorMessage? = null,
    val canRetry: Boolean = false,
    val saved: Boolean = false,
)

/**
 * One row of the form: a day of the week as the supplier has filled it in so far (US-10). Kept apart from OpeningHours,
 * which only exists for an open day: here a closed day has a row too.
 *
 * @property day the day of the week of this row
 * @property open the switch: true for an open day, false for a closed one
 * @property opensAt the opening time. A closed day keeps it, so switching off and on again brings the time back
 * @property closesAt the closing time; a closed day keeps it for the same reason
 * @property error the message at this day, such as a closing time that is not after the opening time; null when the day
 *   is right
 */
data class DayInput(
    val day: DayOfWeek,
    val open: Boolean = false,
    val opensAt: LocalTime = DEFAULT_OPENS_AT,
    val closesAt: LocalTime = DEFAULT_CLOSES_AT,
    val error: StringResource? = null,
)
