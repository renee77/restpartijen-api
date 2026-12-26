package nl.restpartijen.app.core.theme

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** The choice of the user plus the setting of the device gives a dark or a light app (US-15, #205). */
class ThemeModeTest {
    @Test
    fun systemIsDarkOnADarkDevice() {
        assertTrue(ThemeMode.SYSTEM.isDark(deviceIsDark = true))
    }

    @Test
    fun systemIsLightOnALightDevice() {
        assertFalse(ThemeMode.SYSTEM.isDark(deviceIsDark = false))
    }

    @Test
    fun lightStaysLightOnADarkDevice() {
        assertFalse(ThemeMode.LIGHT.isDark(deviceIsDark = true))
    }

    @Test
    fun lightIsLightOnALightDevice() {
        assertFalse(ThemeMode.LIGHT.isDark(deviceIsDark = false))
    }

    @Test
    fun darkIsDarkOnADarkDevice() {
        assertTrue(ThemeMode.DARK.isDark(deviceIsDark = true))
    }

    @Test
    fun darkStaysDarkOnALightDevice() {
        assertTrue(ThemeMode.DARK.isDark(deviceIsDark = false))
    }
}
