package nl.restpartijen.app.product.ui

import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasProgressBarRangeInfo
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import kotlinx.datetime.DayOfWeek
import nl.restpartijen.app.core.error.ErrorMessage
import org.jetbrains.compose.resources.getString
import shared.generated.resources.Res
import shared.generated.resources.common_retry
import shared.generated.resources.day_friday
import shared.generated.resources.day_monday
import shared.generated.resources.day_saturday
import shared.generated.resources.day_sunday
import shared.generated.resources.day_thursday
import shared.generated.resources.day_tuesday
import shared.generated.resources.day_wednesday
import shared.generated.resources.error_forbidden
import shared.generated.resources.error_network
import shared.generated.resources.opening_hours_no_open_day
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * UI tests of [OpeningHoursContent] (US-10, #162, FTD §5.2), drawn headless on the JVM (#186). The content is
 * stateless, so each test passes in one [OpeningHoursUiState] and checks what the screen shows.
 *
 * The expected texts come from getString, so the tests pass in every language the JVM runs in. Lives in test@jvm, like
 * the other UI tests, because runComposeUiTest does not run as an Android unit test.
 */
class OpeningHoursContentTest {
    @Test
    fun loadingShowsAProgressIndicator() = runComposeUiTest {
        // Act
        showContent(OpeningHoursUiState(loading = true))

        // Assert: CircularProgressIndicator without a progress value reports itself as indeterminate.
        onNode(hasProgressBarRangeInfo(ProgressBarRangeInfo.Indeterminate)).assertExists()
    }

    @Test
    fun aFailedFetchShowsTheMessageAndRetry() = runComposeUiTest {
        // Arrange
        val message = getString(Res.string.error_network)
        val retry = getString(Res.string.common_retry)

        // Act
        showContent(failedFetch())

        // Assert
        onNodeWithText(message).assertExists()
        onNodeWithText(retry).assertExists()
    }

    @Test
    fun tappingRetryCallsOnRetry() = runComposeUiTest {
        // Arrange
        var retries = 0
        showContent(failedFetch(), onRetry = { retries++ })

        // Act
        onNodeWithText(getString(Res.string.common_retry)).performClick()

        // Assert
        assertEquals(1, retries)
    }

    @Test
    fun aFailedFetchWithoutRetryShowsOnlyTheMessage() = runComposeUiTest {
        // Arrange: an account without a supplier, where trying again does not help.
        val message = getString(Res.string.error_forbidden)
        val retry = getString(Res.string.common_retry)
        val state = OpeningHoursUiState(loading = false, error = ErrorMessage(Res.string.error_forbidden))

        // Act
        showContent(state)

        // Assert
        onNodeWithText(message).assertExists()
        onNodeWithText(retry).assertDoesNotExist()
    }

    @Test
    fun aWeekShowsAllSevenDays() = runComposeUiTest {
        // Arrange
        val names = listOf(
            getString(Res.string.day_monday),
            getString(Res.string.day_tuesday),
            getString(Res.string.day_wednesday),
            getString(Res.string.day_thursday),
            getString(Res.string.day_friday),
            getString(Res.string.day_saturday),
            getString(Res.string.day_sunday),
        )

        // Act
        showContent(OpeningHoursUiState(days = closedWeek(), loading = false))

        // Assert
        for (name in names) {
            onNodeWithText(name).assertExists()
        }
    }

    @Test
    fun aMessageAboutTheWeekStandsAboveTheDays() = runComposeUiTest {
        // Arrange: a save that was stopped because every day is closed. The form has to stay visible.
        val message = getString(Res.string.opening_hours_no_open_day)
        val monday = getString(Res.string.day_monday)
        val state = OpeningHoursUiState(
            days = closedWeek(),
            loading = false,
            error = ErrorMessage(Res.string.opening_hours_no_open_day),
        )

        // Act
        showContent(state)

        // Assert
        val messageBottom = onNodeWithText(message).getUnclippedBoundsInRoot().bottom
        val mondayTop = onNodeWithText(monday).getUnclippedBoundsInRoot().top
        assertTrue(messageBottom <= mondayTop, "message ends at $messageBottom, Monday starts at $mondayTop")
    }

    /** Fetching the week failed: there are no days, only a message, and trying again can help. */
    private fun failedFetch() = OpeningHoursUiState(
        loading = false,
        error = ErrorMessage(Res.string.error_network),
        canRetry = true,
    )

    private fun closedWeek() = DayOfWeek.entries.map { DayInput(day = it) }

    private fun ComposeUiTest.showContent(uiState: OpeningHoursUiState, onRetry: () -> Unit = {}) = setContent {
        OpeningHoursContent(uiState = uiState, onRetry = onRetry)
    }
}
