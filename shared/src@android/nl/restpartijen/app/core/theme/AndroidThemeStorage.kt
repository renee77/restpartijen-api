package nl.restpartijen.app.core.theme

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import java.io.File

/** Name of the file with the theme choice, in the private files of the app. DataStore requires this extension. */
private const val THEME_FILE_NAME = "theme.preferences_pb"

/**
 * Builds the real [ThemeStore] (US-15). Call it once, from Koin: two DataStores on one file are not allowed.
 * Unlike the session, the file may be in a backup, so the choice moves along to a new phone.
 */
internal fun themeStore(context: Context): ThemeStore = DataStoreThemeStore(
    createThemeDataStore(CoroutineScope(Dispatchers.IO + SupervisorJob())) { File(context.filesDir, THEME_FILE_NAME) },
)

/** A damaged file is replaced by an empty one; otherwise no new choice could ever be saved. */
internal fun createThemeDataStore(scope: CoroutineScope, produceFile: () -> File): DataStore<Preferences> =
    PreferenceDataStoreFactory.create(
        corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
        scope = scope,
        produceFile = produceFile,
    )
