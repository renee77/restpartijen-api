package nl.restpartijen.app.core.ui

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

// The API sends the moment the best-before date is over: the start of the next day in Amsterdam (Web API FTD B-62). So
// 14 December on the label comes in as 2026-12-14T23:00:00Z, which is already 15 December in Amsterdam. Every test
// expects the date on the label.
class BestBeforeFormatTest {
    @Test
    fun showsTheDateOnTheLabelInDutch() {
        assertEquals("ma 14 dec 2026", formatBestBefore("2026-12-14T23:00:00Z", "nl-NL"))
    }

    @Test
    fun showsTheDateOnTheLabelInEnglish() {
        assertEquals("Mon 14 Dec 2026", formatBestBefore("2026-12-14T23:00:00Z", "en"))
    }

    // In summer Amsterdam is two hours ahead of UTC, not one, so the day is over at 22:00 UTC.
    @Test
    fun showsTheDateOnTheLabelInSummer() {
        assertEquals("vr 10 jul 2026", formatBestBefore("2026-07-10T22:00:00Z", "nl"))
    }

    // The last day of the year is over in the next year; day, month and year must all go back.
    @Test
    fun keepsTheLastDayOfTheYearInThatYear() {
        assertEquals("do 31 dec 2026", formatBestBefore("2026-12-31T23:00:00Z", "nl"))
    }

    // An answer that does not fit the contract is a programming error, as in formatPickupWindow (A-22).
    @Test
    fun throwsWhenTheTextIsNotAnInstant() {
        assertFailsWith<IllegalArgumentException> { formatBestBefore("2026-12-14", "nl") }
    }
}
