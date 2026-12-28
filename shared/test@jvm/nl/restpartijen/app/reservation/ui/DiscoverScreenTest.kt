package nl.restpartijen.app.reservation.ui

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import nl.restpartijen.app.reservation.data.FakeSearchRepository
import nl.restpartijen.app.reservation.data.SearchFilter
import nl.restpartijen.app.reservation.data.foundProduct
import org.koin.compose.KoinIsolatedContext
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.koinApplication
import org.koin.dsl.module
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * UI test of [DiscoverScreen] itself (US-04, #164), with the real ViewModel and a fake repository. The other tests draw
 * [DiscoverContent] and call onShown() themselves, so only this one sees that the screen does it.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class DiscoverScreenTest {
    private val repository = FakeSearchRepository(listOf(foundProduct(name = "Goudse kaas")))

    // Its own Koin, only for this composition: nothing is registered globally, so other tests do not notice it.
    private val koin = koinApplication { modules(module { viewModel { DiscoverViewModel(repository) } }) }

    // Stands in for the entry on the back stack, which keeps the ViewModel in the app.
    private val owner = object : ViewModelStoreOwner {
        override val viewModelStore = ViewModelStore()
    }

    @BeforeTest
    fun setMainDispatcher() {
        // viewModelScope runs on Main, which a JVM test does not have.
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @AfterTest
    fun cleanUp() {
        owner.viewModelStore.clear()
        koin.close()
        Dispatchers.resetMain()
    }

    // The ViewModel does not search by itself (#230), so without onShown() the screen would stay on Loading.
    @Test
    fun showingTheScreenSearchesAndShowsTheProduct() = runComposeUiTest {
        // Act
        setContent {
            KoinIsolatedContext(koin) {
                CompositionLocalProvider(LocalViewModelStoreOwner provides owner) {
                    DiscoverScreen(onProductClick = {})
                }
            }
        }
        waitForIdle()

        // Assert
        assertEquals(listOf(SearchFilter()), repository.requested)
        onNodeWithText("Goudse kaas").assertIsDisplayed()
    }
}
