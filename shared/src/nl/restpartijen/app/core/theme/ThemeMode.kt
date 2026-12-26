package nl.restpartijen.app.core.theme

/**
 * The theme that the user chose (US-15). [SYSTEM] follows the device and is the default.
 *
 * [DataStoreThemeStore] saves the name of the value, so renaming one forgets the choice of everyone who made it.
 */
enum class ThemeMode { SYSTEM, LIGHT, DARK }

/** Whether the app is dark with this choice, on a device that is dark or not ([deviceIsDark]). */
fun ThemeMode.isDark(deviceIsDark: Boolean): Boolean = when (this) {
    ThemeMode.SYSTEM -> deviceIsDark
    ThemeMode.LIGHT -> false
    ThemeMode.DARK -> true
}
