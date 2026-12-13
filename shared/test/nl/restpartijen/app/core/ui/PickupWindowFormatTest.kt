package nl.restpartijen.app.core.ui

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

// The API sends both ends of a pickup window as an instant in UTC. The window runs from the first opening moment to
// the last closing moment before the best-before date (PickupWindowCalculator on the server), so it often spans days.
// Every expected text is in Amsterdam time: CET (UTC+1) in winter, CEST (UTC+2) in summer.
class PickupWindowFormatTest {
    @Test
    fun showsBothDaysInDutchForAWindowOverMoreDays() {
        val window = formatPickupWindow("2026-12-12T08:00:00Z", "2026-12-14T17:00:00Z", "nl")

        assertEquals("za 12 dec 9.00 – ma 14 dec 18.00", window)
    }

    @Test
    fun showsTheDayOnceInDutchForAWindowOnOneDay() {
        val window = formatPickupWindow("2026-12-12T08:00:00Z", "2026-12-12T17:00:00Z", "nl")

        assertEquals("za 12 dec 9.00 – 18.00", window)
    }

    @Test
    fun showsBothDaysInEnglishForAWindowOverMoreDays() {
        val window = formatPickupWindow("2026-12-12T08:00:00Z", "2026-12-14T17:00:00Z", "en")

        assertEquals("Sat 12 Dec 9:00 – Mon 14 Dec 18:00", window)
    }

    @Test
    fun showsTheDayOnceInEnglishForAWindowOnOneDay() {
        val window = formatPickupWindow("2026-12-12T08:00:00Z", "2026-12-12T17:00:00Z", "en")

        assertEquals("Sat 12 Dec 9:00 – 18:00", window)
    }

    // A region tag, as Locale.current gives it, still picks Dutch.
    @Test
    fun treatsADutchTagWithARegionAsDutch() {
        val window = formatPickupWindow("2026-12-12T08:00:00Z", "2026-12-12T17:00:00Z", "nl-NL")

        assertEquals("za 12 dec 9.00 – 18.00", window)
    }

    // In summer Amsterdam is two hours ahead of UTC, not one.
    @Test
    fun usesSummerTimeInSummer() {
        val window = formatPickupWindow("2026-07-10T07:00:00Z", "2026-07-10T16:00:00Z", "nl")

        assertEquals("vr 10 jul 9.00 – 18.00", window)
    }

    // 23:30 UTC on Saturday is already Sunday in Amsterdam: the day comes from the local time, not from UTC.
    @Test
    fun takesTheDayFromTheTimeInAmsterdam() {
        val window = formatPickupWindow("2026-12-12T23:30:00Z", "2026-12-13T17:00:00Z", "nl")

        assertEquals("zo 13 dec 0.30 – 18.00", window)
    }

    // Two windows on the same date in UTC can be on different days in Amsterdam, and the other way round.
    @Test
    fun comparesTheDaysInAmsterdamTime() {
        val window = formatPickupWindow("2026-12-12T22:00:00Z", "2026-12-13T22:00:00Z", "nl")

        assertEquals("za 12 dec 23.00 – zo 13 dec 23.00", window)
    }

    @Test
    fun padsTheMinutesToTwoDigits() {
        val window = formatPickupWindow("2026-12-12T08:05:00Z", "2026-12-12T17:00:00Z", "en")

        assertEquals("Sat 12 Dec 9:05 – 18:00", window)
    }

    // Every month and weekday has its own short name; one window per language covers the lists end to end.
    @Test
    fun namesTheFirstAndLastMonthOfTheYear() {
        assertEquals(
            "do 1 jan 9.00 – do 31 dec 18.00",
            formatPickupWindow("2026-01-01T08:00:00Z", "2026-12-31T17:00:00Z", "nl"),
        )
        assertEquals(
            "Thu 1 Jan 9:00 – Thu 31 Dec 18:00",
            formatPickupWindow("2026-01-01T08:00:00Z", "2026-12-31T17:00:00Z", "en"),
        )
    }

    // A text that is not an instant breaks the contract with the API: a programming error, not a user error (A-22).
    @Test
    fun throwsForATextThatIsNotAnInstant() {
        assertFailsWith<IllegalArgumentException> {
            formatPickupWindow("tomorrow", "2026-12-12T17:00:00Z", "nl")
        }
    }
}
