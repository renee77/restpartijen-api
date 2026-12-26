package nl.restpartijen.app.product.ui

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.click
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasProgressBarRangeInfo
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.v2.runComposeUiTest
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalTime
import nl.restpartijen.app.core.error.ErrorMessage
import nl.restpartijen.app.core.ui.formatTime
import org.jetbrains.compose.resources.getString
import shared.generated.resources.Res
import shared.generated.resources.common_cancel
import shared.generated.resources.common_ok
import shared.generated.resources.common_retry
import shared.generated.resources.common_save
import shared.generated.resources.day_friday
import shared.generated.resources.day_monday
import shared.generated.resources.day_saturday
import shared.generated.resources.day_sunday
import shared.generated.resources.day_thursday
import shared.generated.resources.day_tuesday
import shared.generated.resources.day_wednesday
import shared.generated.resources.error_forbidden
import shared.generated.resources.error_network
import shared.generated.resources.opening_hours_closed
import shared.generated.resources.opening_hours_closes_at
import shared.generated.resources.opening_hours_closes_too_early
import shared.generated.resources.opening_hours_no_open_day
import shared.generated.resources.opening_hours_opens_at
import java.util.Locale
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
    fun aMessageAboutTheWeekStandsRightAboveTheSaveButton() = runComposeUiTest {
        // Arrange: a save that was stopped because every day is closed. The form has to stay visible.
        val message = getString(Res.string.opening_hours_no_open_day)
        val sunday = getString(Res.string.day_sunday)
        val save = getString(Res.string.common_save)
        val state = OpeningHoursUiState(
            days = closedWeek(),
            loading = false,
            error = ErrorMessage(Res.string.opening_hours_no_open_day),
        )

        // Act
        showContent(state)

        // Assert: below the last day, so it is in view after a tap on save.
        val messageBounds = onNodeWithText(message).getUnclippedBoundsInRoot()
        val sundayBottom = onNodeWithText(sunday).getUnclippedBoundsInRoot().bottom
        val saveTop = onNodeWithText(save).getUnclippedBoundsInRoot().top
        assertTrue(sundayBottom <= messageBounds.top, "Sunday ends at $sundayBottom, message is at $messageBounds")
        assertTrue(messageBounds.bottom <= saveTop, "message is at $messageBounds, save starts at $saveTop")
    }

    @Test
    fun tappingSaveCallsOnSave() = runComposeUiTest {
        // Arrange
        var saves = 0
        showContent(openMonday(opensAt = LocalTime(8, 30), closesAt = LocalTime(17, 15)), onSave = { saves++ })

        // Act
        onNodeWithText(getString(Res.string.common_save)).performClick()

        // Assert
        assertEquals(1, saves)
    }

    @Test
    fun theWholeFormIsOffWhileTheWeekIsBeingSent() = runComposeUiTest {
        // Arrange
        val state = openMonday(opensAt = LocalTime(8, 30), closesAt = LocalTime(17, 15)).copy(sending = true)

        // Act
        showContent(state)

        // Assert: also the day itself, because a change would no longer be sent.
        onNodeWithText(getString(Res.string.common_save)).assertIsNotEnabled()
        onSwitchOf(getString(Res.string.day_monday)).assertIsNotEnabled()
        onTime(LocalTime(8, 30)).assertIsNotEnabled()
        onTime(LocalTime(17, 15)).assertIsNotEnabled()
    }

    // Saving again is the only way to try again after a failed save.
    @Test
    fun theWholeFormIsOnNextToAMessage() = runComposeUiTest {
        // Arrange
        val state = openMonday(opensAt = LocalTime(8, 30), closesAt = LocalTime(17, 15))
            .copy(error = ErrorMessage(Res.string.error_network))

        // Act
        showContent(state)

        // Assert
        onNodeWithText(getString(Res.string.common_save)).assertIsEnabled()
        onSwitchOf(getString(Res.string.day_monday)).assertIsEnabled()
        onTime(LocalTime(8, 30)).assertIsEnabled()
        onTime(LocalTime(17, 15)).assertIsEnabled()
    }

    @Test
    fun anOpenDayShowsItsTimes() = runComposeUiTest {
        // Arrange: how a time is written is tested in TimeFormatTest. Each time is a text of its own.
        val languageTag = Locale.getDefault().toLanguageTag()
        val closed = getString(Res.string.opening_hours_closed)
        val monday = DayInput(DayOfWeek.MONDAY, open = true, opensAt = LocalTime(8, 30), closesAt = LocalTime(17, 15))

        // Act
        showContent(OpeningHoursUiState(days = listOf(monday), loading = false))

        // Assert
        onNodeWithText(formatTime(LocalTime(8, 30), languageTag)).assertExists()
        onNodeWithText(formatTime(LocalTime(17, 15), languageTag)).assertExists()
        onNodeWithText(closed).assertDoesNotExist()
    }

    // TalkBack reads each button on its own; "8:30" alone does not say of which day, or whether it opens or closes.
    @Test
    fun aTimeTellsAScreenReaderWhichTimeItIs() = runComposeUiTest {
        // Arrange
        val languageTag = Locale.getDefault().toLanguageTag()
        val monday = getString(Res.string.day_monday)
        val opensAt = getString(Res.string.opening_hours_opens_at, monday)
        val closesAt = getString(Res.string.opening_hours_closes_at, monday)

        // Act
        showContent(openMonday(opensAt = LocalTime(8, 30), closesAt = LocalTime(17, 15)))

        // Assert: the time is not in the description too, because TalkBack reads the text of the button after it.
        val opensAtTime = hasText(formatTime(LocalTime(8, 30), languageTag))
        val closesAtTime = hasText(formatTime(LocalTime(17, 15), languageTag))
        onNode(hasContentDescription(opensAt) and opensAtTime).assertHasClickAction()
        onNode(hasContentDescription(closesAt) and closesAtTime).assertHasClickAction()
    }

    @Test
    fun aClosedDayShowsClosedAndNoTimes() = runComposeUiTest {
        // Arrange: a closed day keeps its times in the state, but the screen must not show them.
        val languageTag = Locale.getDefault().toLanguageTag()
        val closed = getString(Res.string.opening_hours_closed)
        val monday = DayInput(DayOfWeek.MONDAY, open = false, opensAt = LocalTime(8, 30), closesAt = LocalTime(17, 15))

        // Act
        showContent(OpeningHoursUiState(days = listOf(monday), loading = false))

        // Assert
        onNodeWithText(closed).assertExists()
        onNodeWithText(formatTime(LocalTime(8, 30), languageTag)).assertDoesNotExist()
        onNodeWithText(formatTime(LocalTime(17, 15), languageTag)).assertDoesNotExist()
    }

    @Test
    fun theSwitchShowsWhetherADayIsOpen() = runComposeUiTest {
        // Arrange
        val monday = getString(Res.string.day_monday)
        val tuesday = getString(Res.string.day_tuesday)
        val days = listOf(DayInput(DayOfWeek.MONDAY, open = true), DayInput(DayOfWeek.TUESDAY, open = false))

        // Act
        showContent(OpeningHoursUiState(days = days, loading = false))

        // Assert
        onSwitchOf(monday).assertIsOn()
        onSwitchOf(tuesday).assertIsOff()
    }

    @Test
    fun tappingTheSwitchPassesOnTheDayAndTheNewValue() = runComposeUiTest {
        // Arrange: Monday is open, Tuesday is closed.
        val changes = mutableListOf<Pair<DayOfWeek, Boolean>>()
        val days = listOf(DayInput(DayOfWeek.MONDAY, open = true), DayInput(DayOfWeek.TUESDAY, open = false))
        showContent(
            OpeningHoursUiState(days = days, loading = false),
            onOpenChanges = { day, open -> changes += day to open },
        )

        // Act
        onSwitchOf(getString(Res.string.day_monday)).performClick()
        onSwitchOf(getString(Res.string.day_tuesday)).performClick()

        // Assert
        assertEquals(listOf(DayOfWeek.MONDAY to false, DayOfWeek.TUESDAY to true), changes)
    }

    @Test
    fun aMessageAboutADayStandsBelowThatDay() = runComposeUiTest {
        // Arrange
        val message = getString(Res.string.opening_hours_closes_too_early)
        val days = listOf(
            DayInput(DayOfWeek.MONDAY, open = true, error = Res.string.opening_hours_closes_too_early),
            DayInput(DayOfWeek.TUESDAY),
        )

        // Act
        showContent(OpeningHoursUiState(days = days, loading = false))

        // Assert: between Monday and Tuesday, so it is clear which day it is about.
        val messageBounds = onNodeWithText(message).getUnclippedBoundsInRoot()
        val mondayBottom = onNodeWithText(getString(Res.string.day_monday)).getUnclippedBoundsInRoot().bottom
        val tuesdayTop = onNodeWithText(getString(Res.string.day_tuesday)).getUnclippedBoundsInRoot().top
        assertTrue(mondayBottom <= messageBounds.top, "Monday ends at $mondayBottom, message is at $messageBounds")
        assertTrue(messageBounds.bottom <= tuesdayTop, "message is at $messageBounds, Tuesday starts at $tuesdayTop")
    }

    @Test
    fun tappingATimeOpensTheDialogOfThatTime() = runComposeUiTest {
        // Arrange
        val monday = getString(Res.string.day_monday)
        val opensAtTitle = getString(Res.string.opening_hours_opens_at, monday)
        val closesAtTitle = getString(Res.string.opening_hours_closes_at, monday)
        showContent(openMonday(opensAt = LocalTime(8, 30), closesAt = LocalTime(17, 15)))
        onNodeWithText(closesAtTitle).assertDoesNotExist()

        // Act
        onTime(LocalTime(17, 15)).performClick()

        // Assert: the title is the only thing that says which of the two times this is about.
        onNodeWithText(closesAtTitle).assertExists()
        onNodeWithText(opensAtTitle).assertDoesNotExist()
    }

    @Test
    fun okPassesOnTheDayAndTheNewOpeningTime() = runComposeUiTest {
        // Arrange: from 11 to 12, because a wheel with AM and PM would make that midnight.
        val changes = mutableListOf<Pair<DayOfWeek, LocalTime>>()
        showContent(
            openMonday(opensAt = LocalTime(11, 30), closesAt = LocalTime(17, 15)),
            onOpensAtChanges = { day, time -> changes += day to time },
        )
        val ok = getString(Res.string.common_ok)
        onTime(LocalTime(11, 30)).performClick()
        onNodeWithText(getString(Res.string.opening_hours_opens_at, getString(Res.string.day_monday))).assertExists()

        // Act
        onWheel(HOURS).scrollToNext()
        onWheel(MINUTES).scrollToNext()
        onNodeWithText(ok).performClick()

        // Assert: passed on once, and the dialog is gone.
        assertEquals(listOf(DayOfWeek.MONDAY to LocalTime(12, 31)), changes)
        onNodeWithText(ok).assertDoesNotExist()
    }

    @Test
    fun okWithoutScrollingPassesOnTheClosingTimeAsItWas() = runComposeUiTest {
        // Arrange
        val changes = mutableListOf<Pair<DayOfWeek, LocalTime>>()
        showContent(
            openMonday(opensAt = LocalTime(8, 30), closesAt = LocalTime(17, 15)),
            onClosesAtChanges = { day, time -> changes += day to time },
        )
        onTime(LocalTime(17, 15)).performClick()

        // Act
        onNodeWithText(getString(Res.string.common_ok)).performClick()

        // Assert: the wheel started on the closing time, not on the opening time or the time of the phone.
        assertEquals(listOf(DayOfWeek.MONDAY to LocalTime(17, 15)), changes)
    }

    @Test
    fun cancelClosesTheDialogAndPassesOnNothing() = runComposeUiTest {
        // Arrange
        val changes = mutableListOf<LocalTime>()
        showContent(
            openMonday(opensAt = LocalTime(8, 30), closesAt = LocalTime(17, 15)),
            onOpensAtChanges = { _, time -> changes += time },
            onClosesAtChanges = { _, time -> changes += time },
        )
        val cancel = getString(Res.string.common_cancel)
        onTime(LocalTime(8, 30)).performClick()

        // Act: the wheel has moved, and still nothing may be passed on.
        onWheel(HOURS).scrollToNext()
        onNodeWithText(cancel).performClick()

        // Assert
        assertEquals(emptyList(), changes)
        onNodeWithText(cancel).assertDoesNotExist()
    }

    @Test
    fun aTapOutsideTheDialogCountsAsCancel() = runComposeUiTest {
        // Arrange
        val changes = mutableListOf<LocalTime>()
        showContent(
            openMonday(opensAt = LocalTime(8, 30), closesAt = LocalTime(17, 15)),
            onOpensAtChanges = { _, time -> changes += time },
        )
        val cancel = getString(Res.string.common_cancel)
        onTime(LocalTime(8, 30)).performClick()
        onNodeWithText(cancel).assertExists()

        // Act: the first root is the form behind the dialog; its corner is outside the dialog.
        onAllNodes(isRoot()).onFirst().performTouchInput { click(Offset(1f, 1f)) }

        // Assert
        assertEquals(emptyList(), changes)
        onNodeWithText(cancel).assertDoesNotExist()
    }

    /** Fetching the week failed: there are no days, only a message, and trying again can help. */
    private fun failedFetch() = OpeningHoursUiState(
        loading = false,
        error = ErrorMessage(Res.string.error_network),
        canRetry = true,
    )

    private fun closedWeek() = DayOfWeek.entries.map { DayInput(day = it) }

    private fun openMonday(opensAt: LocalTime, closesAt: LocalTime) = OpeningHoursUiState(
        days = listOf(DayInput(DayOfWeek.MONDAY, open = true, opensAt = opensAt, closesAt = closesAt)),
        loading = false,
    )

    /** The button with [time], written the way the screen writes it. */
    private fun ComposeUiTest.onTime(time: LocalTime) =
        onNodeWithText(formatTime(time, Locale.getDefault().toLanguageTag()))

    /** A wheel reports its position as a progress value; the hours come first and then the minutes. */
    private fun ComposeUiTest.onWheel(index: Int) =
        onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.ProgressBarRangeInfo))[index]

    /** Moves the wheel one position on, in the way TalkBack does it. */
    private fun SemanticsNodeInteraction.scrollToNext() {
        val current = fetchSemanticsNode().config[SemanticsProperties.ProgressBarRangeInfo].current
        performSemanticsAction(SemanticsActions.SetProgress) { setProgress -> assertTrue(setProgress(current + 1)) }
    }

    /** The switch of [day]. The name belongs to the switch, so TalkBack reads "Monday" with it, not just "on". */
    private fun ComposeUiTest.onSwitchOf(day: String) = onNode(isToggleable() and hasText(day))

    private fun ComposeUiTest.showContent(
        uiState: OpeningHoursUiState,
        onRetry: () -> Unit = {},
        onOpenChanges: (DayOfWeek, Boolean) -> Unit = { _, _ -> },
        onOpensAtChanges: (DayOfWeek, LocalTime) -> Unit = { _, _ -> },
        onClosesAtChanges: (DayOfWeek, LocalTime) -> Unit = { _, _ -> },
        onSave: () -> Unit = {},
    ) = setContent {
        OpeningHoursContent(
            uiState = uiState,
            onRetry = onRetry,
            onOpenChanges = onOpenChanges,
            onOpensAtChanges = onOpensAtChanges,
            onClosesAtChanges = onClosesAtChanges,
            onSave = onSave,
        )
    }

    private companion object {
        const val HOURS = 0
        const val MINUTES = 1
    }
}
