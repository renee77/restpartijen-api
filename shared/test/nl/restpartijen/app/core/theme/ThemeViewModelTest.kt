package nl.restpartijen.app.core.theme

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.io.IOException
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** The one state behind both the theme and the menu (US-15, #205), with stores that are slow or fail on purpose. */
@OptIn(ExperimentalCoroutinesApi::class)
class ThemeViewModelTest {
    @BeforeTest
    fun setMainDispatcher() {
        // Unconfined: a launched coroutine runs straight away, so the state is final after each call.
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @AfterTest
    fun resetMainDispatcher() {
        Dispatchers.resetMain()
    }

    // Null means "not known yet": the app then draws nothing, so it never starts in the wrong theme.
    @Test
    fun isNullUntilTheStoreWasReadAndThenTheSavedChoice() = runTest {
        val store = SlowReadStore()
        val viewModel = ThemeViewModel(store)
        assertNull(viewModel.themeMode.value)

        store.firstRead.complete(ThemeMode.LIGHT)

        assertEquals(ThemeMode.LIGHT, viewModel.themeMode.value)
    }

    @Test
    fun chooseChangesTheStateAndSavesTheChoice() = runTest {
        val store = MemoryThemeStore(ThemeMode.LIGHT)
        val viewModel = ThemeViewModel(store)

        viewModel.choose(ThemeMode.DARK)

        assertEquals(ThemeMode.DARK, viewModel.themeMode.value)
        assertEquals(ThemeMode.DARK, store.themeMode.first())
    }

    @Test
    fun chooseChangesTheStateBeforeTheChoiceIsSaved() = runTest {
        val writeMayFinish = CompletableDeferred<Unit>()
        val store = MemoryThemeStore(ThemeMode.LIGHT, beforeWrite = { writeMayFinish.await() })
        val viewModel = ThemeViewModel(store)

        viewModel.choose(ThemeMode.DARK)

        assertEquals(ThemeMode.LIGHT, store.themeMode.first(), "The test needs a write that is still busy")
        assertEquals(ThemeMode.DARK, viewModel.themeMode.value)

        writeMayFinish.complete(Unit)

        assertEquals(ThemeMode.DARK, store.themeMode.first())
        assertEquals(ThemeMode.DARK, viewModel.themeMode.value)
    }

    // runTest also fails on an exception that nobody catches in viewModelScope, so this test sees a crash.
    @Test
    fun aFailedSaveDoesNotCrashAndKeepsTheChoice() = runTest {
        val store = MemoryThemeStore(ThemeMode.LIGHT, beforeWrite = { throw IOException("disk full") })
        val viewModel = ThemeViewModel(store)

        viewModel.choose(ThemeMode.DARK)

        assertEquals(ThemeMode.LIGHT, store.themeMode.first(), "The test needs a write that failed")
        assertEquals(ThemeMode.DARK, viewModel.themeMode.value)
    }

    @Test
    fun aSlowFirstReadDoesNotOverwriteANewChoice() = runTest {
        val store = SlowReadStore()
        val viewModel = ThemeViewModel(store)

        viewModel.choose(ThemeMode.DARK)
        store.firstRead.complete(ThemeMode.LIGHT)

        assertEquals(ThemeMode.DARK, viewModel.themeMode.value)
    }

    /** Keeps the choice in memory. [beforeWrite] can wait or throw, like a slow or a full disk. */
    private class MemoryThemeStore(initial: ThemeMode, private val beforeWrite: suspend () -> Unit = {}) : ThemeStore {
        private val saved = MutableStateFlow(initial)

        override val themeMode: Flow<ThemeMode> = saved

        override suspend fun save(mode: ThemeMode) {
            beforeWrite()
            saved.value = mode
        }
    }

    /** Gives no value until the test completes [firstRead], like a disk that is slow at the start of the app. */
    private class SlowReadStore : ThemeStore {
        val firstRead = CompletableDeferred<ThemeMode>()

        override val themeMode: Flow<ThemeMode> = flow { emit(firstRead.await()) }

        override suspend fun save(mode: ThemeMode) = Unit
    }
}
