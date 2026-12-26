package nl.restpartijen.app.core.theme

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.io.IOException

private val ThemeModeKey = stringPreferencesKey("theme_mode")

/** A [ThemeStore] on top of a Preferences DataStore. Not encrypted: the choice is not a secret (US-15). */
internal class DataStoreThemeStore(private val dataStore: DataStore<Preferences>) : ThemeStore {
    override val themeMode: Flow<ThemeMode>
        get() = dataStore.data
            .catch { error ->
                // A file that cannot be read means no choice, not a crash.
                if (error is IOException) emit(emptyPreferences()) else throw error
            }
            // An unknown name, for example from another version of the app, also means no choice.
            .map { preferences ->
                ThemeMode.entries.find { it.name == preferences[ThemeModeKey] } ?: ThemeMode.SYSTEM
            }

    override suspend fun save(mode: ThemeMode) {
        dataStore.edit { it[ThemeModeKey] = mode.name }
    }
}
