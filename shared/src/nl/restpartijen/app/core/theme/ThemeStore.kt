package nl.restpartijen.app.core.theme

import kotlinx.coroutines.flow.Flow

/** Keeps the theme choice on the device (US-15), apart from the session: logging out or a `401` does not change it. */
interface ThemeStore {
    /** The saved choice; [ThemeMode.SYSTEM] when there is none or when it cannot be read. */
    val themeMode: Flow<ThemeMode>

    /**
     * Saves the choice.
     *
     * @throws kotlinx.io.IOException If the choice could not be written to storage.
     */
    suspend fun save(mode: ThemeMode)
}
