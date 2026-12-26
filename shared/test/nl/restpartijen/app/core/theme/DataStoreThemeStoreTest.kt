package nl.restpartijen.app.core.theme

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.preferencesOf
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.test.runTest
import kotlinx.io.IOException
import nl.restpartijen.app.core.session.FakeDataStore
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

/**
 * What [DataStoreThemeStore] makes of the contents of the preferences (US-15, #205). These tests write no file; the
 * real file is tested in ThemeStorageTest.
 */
class DataStoreThemeStoreTest {
    // The key is written out here on purpose: with another key or value, an update of the app would lose the choice.
    private fun storeWith(value: String) =
        DataStoreThemeStore(FakeDataStore(preferencesOf(stringPreferencesKey("theme_mode") to value)))

    @Test
    fun withoutAChoiceTheAppFollowsTheDevice() = runTest {
        val store = DataStoreThemeStore(FakeDataStore(emptyPreferences()))

        assertEquals(ThemeMode.SYSTEM, store.themeMode.first())
    }

    @Test
    fun everySavedChoiceComesBack() = runTest {
        val store = DataStoreThemeStore(FakeDataStore(emptyPreferences()))

        // SYSTEM last, so it has to replace another choice.
        listOf(ThemeMode.LIGHT, ThemeMode.DARK, ThemeMode.SYSTEM).forEach { mode ->
            store.save(mode)

            assertEquals(mode, store.themeMode.first())
        }
    }

    @Test
    fun readsTheNameOfTheChoiceUnderItsKey() = runTest {
        assertEquals(ThemeMode.DARK, storeWith("DARK").themeMode.first())
    }

    @Test
    fun anUnknownValueFollowsTheDevice() = runTest {
        assertEquals(ThemeMode.SYSTEM, storeWith("PURPLE").themeMode.first())
    }

    // A DataStore that cannot be read. DataStore itself reports a disk error as an IOException.
    private class FailingDataStore(private val error: Exception) : DataStore<Preferences> {
        override val data: Flow<Preferences> = flow { throw error }

        override suspend fun updateData(transform: suspend (t: Preferences) -> Preferences): Preferences = throw error
    }

    @Test
    fun anUnreadableFileFollowsTheDeviceInsteadOfCrashing() = runTest {
        val store = DataStoreThemeStore(FailingDataStore(IOException("cannot read")))

        assertEquals(ThemeMode.SYSTEM, store.themeMode.first())
    }

    // Any other error is a mistake in our code. Showing SYSTEM would hide it.
    @Test
    fun anotherErrorIsNotHidden() = runTest {
        val store = DataStoreThemeStore(FailingDataStore(IllegalStateException("a mistake in the code")))

        assertFailsWith<IllegalStateException> { store.themeMode.first() }
    }
}
