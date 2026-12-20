package nl.restpartijen.app.core.route

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.v2.runComposeUiTest
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * UI tests of [LoginRequiredEffect], the screen half of K-A3 (A-27, ADR-13, FTD §8.5, #214). The effect draws
 * nothing, so each test passes in counting lambdas and checks which callbacks it calls, how often and in which order.
 *
 * A test changes what the effect gets through mutableStateOf and lets Compose catch up with waitForIdle, as a screen
 * does when its UiState changes.
 *
 * A UI test belongs in test@jvm, not in test/: code in test/ also runs as an Android unit test, where
 * runComposeUiTest fails with "Method getMainLooper in android.os.Looper not mocked".
 */
class LoginRequiredEffectTest {
    // Step 4 of K-A3: the ViewModel has to hear that the screen is shown, so it can drop an action when the user came
    // back from the login without logging in.
    @Test
    fun callsOnShownOnceWhenItEntersTheComposition() = runComposeUiTest {
        // Arrange
        var shown = 0

        // Act
        setContent {
            LoginRequiredEffect(loginRequired = false, onLoginRequired = {}, loginHandled = {}, onShown = { shown++ })
        }
        waitForIdle()

        // Assert
        assertEquals(1, shown)
    }

    // Coming back from the login screen puts the screen back in the composition. That is exactly the moment step 4 is
    // about, so onShown must be called again, not only the first time.
    @Test
    fun callsOnShownAgainWhenItEntersTheCompositionAgain() = runComposeUiTest {
        // Arrange
        var shown = 0
        var visible by mutableStateOf(true)
        setContent {
            if (visible) {
                LoginRequiredEffect(
                    loginRequired = false,
                    onLoginRequired = {},
                    loginHandled = {},
                    onShown = { shown++ },
                )
            }
        }
        waitForIdle()

        // Act: the login screen covers the screen, and the user comes back.
        visible = false
        waitForIdle()
        visible = true
        waitForIdle()

        // Assert
        assertEquals(2, shown)
    }

    // Without a 401 nobody needs a login: opening it anyway would send a logged-in user to the login screen.
    @Test
    fun doesNotOpenTheLoginWhenNoLoginIsRequired() = runComposeUiTest {
        // Arrange
        var loginsOpened = 0
        var handled = 0

        // Act
        setContent {
            LoginRequiredEffect(
                loginRequired = false,
                onLoginRequired = { loginsOpened++ },
                loginHandled = { handled++ },
                onShown = {},
            )
        }
        waitForIdle()

        // Assert
        assertEquals(0, loginsOpened)
        assertEquals(0, handled)
    }

    // Step 2 of K-A3: first open the login, then tell the ViewModel. In the other order, LoginRetry would think the
    // login was opened before it was, and a rotation in between could drop the action (ADR-13). Once each, or the
    // login screen opens twice.
    @Test
    fun opensTheLoginAndThenSaysSoWhenLoginBecomesRequired() = runComposeUiTest {
        // Arrange
        val calls = mutableListOf<String>()
        var loginRequired by mutableStateOf(false)
        setContent {
            LoginRequiredEffect(
                loginRequired = loginRequired,
                onLoginRequired = { calls += "onLoginRequired" },
                loginHandled = { calls += "loginHandled" },
                onShown = {},
            )
        }
        waitForIdle()

        // Act: the ViewModel gets a 401 without a session.
        loginRequired = true
        waitForIdle()

        // Assert
        assertEquals(listOf("onLoginRequired", "loginHandled"), calls)
    }

    // A screen can already need a login when it is first shown, like My offer opened without a session (O-19). The
    // effect must not wait for a change of loginRequired that never comes.
    @Test
    fun opensTheLoginWhenLoginIsAlreadyRequiredWhenShown() = runComposeUiTest {
        // Arrange
        val calls = mutableListOf<String>()

        // Act
        setContent {
            LoginRequiredEffect(
                loginRequired = true,
                onLoginRequired = { calls += "onLoginRequired" },
                loginHandled = { calls += "loginHandled" },
                onShown = {},
            )
        }
        waitForIdle()

        // Assert
        assertEquals(listOf("onLoginRequired", "loginHandled"), calls)
    }

    // loginHandled sets loginRequired back to false. A second 401 later (another tap, an expired token) sets it to true
    // again, and that one needs its own login.
    @Test
    fun opensTheLoginAgainWhenLoginIsRequiredASecondTime() = runComposeUiTest {
        // Arrange
        var loginsOpened = 0
        var handled = 0
        var loginRequired by mutableStateOf(true)
        setContent {
            LoginRequiredEffect(
                loginRequired = loginRequired,
                onLoginRequired = { loginsOpened++ },
                loginHandled = { handled++ },
                onShown = {},
            )
        }
        waitForIdle()
        loginRequired = false
        waitForIdle()

        // Act
        loginRequired = true
        waitForIdle()

        // Assert
        assertEquals(2, loginsOpened)
        assertEquals(2, handled)
    }

    // The issue asks for rememberUpdatedState: a screen recomposes with new lambdas (such as a new navigator after a
    // configuration change), and the effect must call the latest ones, not the ones of its first composition.
    @Test
    fun callsTheLatestCallbacksWhenLoginBecomesRequired() = runComposeUiTest {
        // Arrange
        val calls = mutableListOf<String>()
        var loginRequired by mutableStateOf(false)
        var onLoginRequired by mutableStateOf<() -> Unit>({ calls += "old onLoginRequired" })
        var loginHandled by mutableStateOf<() -> Unit>({ calls += "old loginHandled" })
        setContent {
            LoginRequiredEffect(
                loginRequired = loginRequired,
                onLoginRequired = onLoginRequired,
                loginHandled = loginHandled,
                onShown = {},
            )
        }
        waitForIdle()
        onLoginRequired = { calls += "new onLoginRequired" }
        loginHandled = { calls += "new loginHandled" }
        waitForIdle()

        // Act
        loginRequired = true
        waitForIdle()

        // Assert
        assertEquals(listOf("new onLoginRequired", "new loginHandled"), calls)
    }
}
