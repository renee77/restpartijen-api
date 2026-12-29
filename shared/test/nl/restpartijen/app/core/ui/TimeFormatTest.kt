package nl.restpartijen.app.core.ui

import kotlinx.datetime.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals

class TimeFormatTest {
    @Test
    fun writesADutchTimeWithADot() {
        assertEquals("17.30", formatTime(LocalTime(17, 30), "nl"))
    }

    @Test
    fun writesAnEnglishTimeWithAColon() {
        assertEquals("17:30", formatTime(LocalTime(17, 30), "en"))
    }

    // As on a shop sign: no zero before the hour, two digits for the minutes.
    @Test
    fun putsAZeroBeforeTheMinutesButNotBeforeTheHour() {
        assertEquals("8.05", formatTime(LocalTime(8, 5), "nl"))
    }
}
