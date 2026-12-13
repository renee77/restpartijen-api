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

    // Both ends are on 12 December in UTC, but the end is already 13 December in Amsterdam: comparing in UTC
    // would wrongly show the day once.
    @Test
    fun comparesTheDaysInAmsterdamTime() {
        val window = formatPickupWindow("2026-12-12T20:00:00Z", "2026-12-12T23:30:00Z", "nl")

        assertEquals("za 12 dec 21.00 – zo 13 dec 0.30", window)
    }

    // Summer time ends on Sunday 25 October 2026: the start is in CEST (UTC+2), the end in CET (UTC+1).
    @Test
    fun usesTheRightOffsetAtEachEndOfAWindowOverTheChangeToWinterTime() {
        val window = formatPickupWindow("2026-10-24T07:00:00Z", "2026-10-26T17:00:00Z", "nl")

        assertEquals("za 24 okt 9.00 – ma 26 okt 18.00", window)
    }

    // The server starts a window at the current moment when the shop is open, so seconds and fractions occur.
    @Test
    fun dropsSecondsAndFractions() {
        val window = formatPickupWindow("2026-12-12T08:05:42.123456Z", "2026-12-12T17:00:00Z", "nl")

        assertEquals("za 12 dec 9.05 – 18.00", window)
    }

    @Test
    fun fallsBackToEnglishForAnotherLanguage() {
        val window = formatPickupWindow("2026-12-12T08:00:00Z", "2026-12-12T17:00:00Z", "de")

        assertEquals("Sat 12 Dec 9:00 – 18:00", window)
    }

    @Test
    fun padsTheMinutesToTwoDigits() {
        val window = formatPickupWindow("2026-12-12T08:05:00Z", "2026-12-12T17:00:00Z", "en")

        assertEquals("Sat 12 Dec 9:05 – 18:00", window)
    }

    // The 15th of each month at noon UTC (13.00 or 14.00 in Amsterdam), so every short month name is checked.
    @Test
    fun namesEveryMonth() {
        val dutch = listOf("jan", "feb", "mrt", "apr", "mei", "jun", "jul", "aug", "sep", "okt", "nov", "dec")
        val english = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")

        for (month in 1..12) {
            val instant = "2026-${month.toString().padStart(2, '0')}-15T12:00:00Z"
            assertEquals(dutch[month - 1], formatPickupWindow(instant, instant, "nl").split(" ")[2], "month $month")
            assertEquals(english[month - 1], formatPickupWindow(instant, instant, "en").split(" ")[2], "month $month")
        }
    }

    // Monday 14 up to Sunday 20 December 2026, so every short day name is checked.
    @Test
    fun namesEveryDayOfTheWeek() {
        val dutch = listOf("ma", "di", "wo", "do", "vr", "za", "zo")
        val english = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")

        for (offset in 0..6) {
            val instant = "2026-12-${14 + offset}T12:00:00Z"
            assertEquals(dutch[offset], formatPickupWindow(instant, instant, "nl").split(" ")[0], "day $offset")
            assertEquals(english[offset], formatPickupWindow(instant, instant, "en").split(" ")[0], "day $offset")
        }
    }

    // A text that is not an instant breaks the contract with the API: a programming error, not a user error (A-22).
    @Test
    fun throwsForATextThatIsNotAnInstant() {
        assertFailsWith<IllegalArgumentException> {
            formatPickupWindow("tomorrow", "2026-12-12T17:00:00Z", "nl")
        }
    }

    @Test
    fun throwsForAnEndThatIsNotAnInstant() {
        assertFailsWith<IllegalArgumentException> {
            formatPickupWindow("2026-12-12T08:00:00Z", "18:00", "nl")
        }
    }
}
