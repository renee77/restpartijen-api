package nl.restpartijen.app.core.theme

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.job
import kotlinx.coroutines.runBlocking
import java.io.File
import java.nio.file.Files
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** The theme choice in a real file, with the DataStore that the app uses too (US-15, #205). */
class ThemeStorageTest {
    // Everything that a test creates lives in this one directory, so one delete removes all of it,
    // including the temporary files that DataStore makes next to its own file.
    private val directory = Files.createTempDirectory("theme-test").toFile()

    // The scope of the DataStores. We stop it before we delete the files, so no DataStore is still using them.
    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())

    // Does not exist until a test writes it. DataStore demands this extension.
    private val file = File(directory, "theme-test.preferences_pb")

    @AfterTest
    fun cleanUp() {
        scope.cancel()
        directory.deleteRecursively()
    }

    @Test
    fun aNewStoreOnTheSameFileSeesTheSavedChoice() = runBlocking {
        val firstScope = CoroutineScope(Dispatchers.IO + SupervisorJob())
        DataStoreThemeStore(createThemeDataStore(firstScope) { file }).save(ThemeMode.DARK)

        // The app stops: the first DataStore ends. Two DataStores on one file at the same time are not allowed.
        firstScope.coroutineContext.job.cancelAndJoin()

        // The app starts again, on the same file.
        val second = DataStoreThemeStore(createThemeDataStore(scope) { file })
        assertEquals(ThemeMode.DARK, second.themeMode.first())
    }

    // This does not prove that the damaged file is replaced: on Windows DataStore may fail to do that. Then the read
    // fails with an IOException, and the answer is SYSTEM as well.
    @Test
    fun aDamagedFileFollowsTheDeviceInsteadOfCrashing() = runBlocking {
        file.writeText("not a preferences file")

        val store = DataStoreThemeStore(createThemeDataStore(scope) { file })

        assertEquals(ThemeMode.SYSTEM, store.themeMode.first())
    }
}
