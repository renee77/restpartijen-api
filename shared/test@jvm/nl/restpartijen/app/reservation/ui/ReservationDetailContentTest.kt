package nl.restpartijen.app.reservation.ui

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasProgressBarRangeInfo
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.navigationevent.DirectNavigationEventInput
import androidx.navigationevent.compose.LocalNavigationEventDispatcherOwner
import nl.restpartijen.app.core.error.ErrorMessage
import nl.restpartijen.app.core.ui.formatDeadline
import nl.restpartijen.app.core.ui.formatPickupWindow
import nl.restpartijen.app.core.ui.formatPrice
import nl.restpartijen.app.reservation.data.COLLECTED_AT
import nl.restpartijen.app.reservation.data.OwnReservation
import nl.restpartijen.app.reservation.data.ownReservation
import nl.restpartijen.app.reservation.data.reservedProduct
import nl.restpartijen.core.reservation.model.ReservationStatus
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.getString
import shared.generated.resources.Res
import shared.generated.resources.common_retry
import shared.generated.resources.error_network
import shared.generated.resources.error_not_found
import shared.generated.resources.reservation_collected_at
import shared.generated.resources.reservation_confirm
import shared.generated.resources.reservation_confirm_dismiss
import shared.generated.resources.reservation_confirm_outside_window
import shared.generated.resources.reservation_confirm_text
import shared.generated.resources.reservation_confirm_title
import shared.generated.resources.reservations_pickup_window
import shared.generated.resources.reservations_price
import shared.generated.resources.reservations_product_gone
import shared.generated.resources.reservations_product_not_loaded
import shared.generated.resources.reservations_status_active
import shared.generated.resources.reservations_status_collected
import shared.generated.resources.reservations_status_lapsed
import java.util.Locale
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * UI tests of [ReservationDetailContent] (US-11, #171), drawn headless on the JVM. The content is stateless, so each test
 * passes in one [ReservationDetailUiState]. The texts come from getString, so the tests pass in every language the JVM
 * runs in.
 */
class ReservationDetailContentTest {
    // On the JVM, LocalLocale follows the default Locale.
    private val languageTag = Locale.getDefault().toLanguageTag()

    private fun ComposeUiTest.showContent(
        detail: ReservationDetail,
        isConfirming: Boolean = false,
        confirmError: ErrorMessage? = null,
        onRetry: () -> Unit = {},
        onConfirm: () -> Unit = {},
    ) = setContent {
        ReservationDetailContent(
            uiState = ReservationDetailUiState(detail, isConfirming, confirmError),
            onRetry = onRetry,
            onConfirm = onConfirm,
        )
    }

    private fun loaded(reservation: OwnReservation) = ReservationDetail.Loaded(reservation)

    private suspend fun priceText(cents: Long): String =
        getString(Res.string.reservations_price, formatPrice(cents, languageTag))

    // The button that confirms has the same text as the one on the page.
    private fun ComposeUiTest.buttonInDialog(text: String): SemanticsNodeInteraction =
        onNode(hasText(text) and hasClickAction() and hasAnyAncestor(isDialog()))

    // --- Loading and errors ---

    @Test
    fun loadingShowsAProgressIndicator() = runComposeUiTest {
        showContent(ReservationDetail.Loading)

        onNode(hasProgressBarRangeInfo(ProgressBarRangeInfo.Indeterminate)).assertExists()
    }

    @Test
    fun anErrorThatAllowsRetryShowsTheMessageAndRetry() = runComposeUiTest {
        // Arrange
        var retries = 0
        val message = getString(Res.string.error_network)
        val retry = getString(Res.string.common_retry)
        val error = ReservationDetail.Error(ErrorMessage(Res.string.error_network), canRetry = true)
        showContent(error, onRetry = { retries++ })
        onNodeWithText(message).assertIsDisplayed()

        // Act
        onNodeWithText(retry).performClick()

        // Assert
        assertEquals(1, retries)
    }

    @Test
    fun anErrorWithoutRetryShowsOnlyTheMessage() = runComposeUiTest {
        // Arrange
        val message = getString(Res.string.error_not_found)
        val retry = getString(Res.string.common_retry)

        // Act
        showContent(ReservationDetail.Error(ErrorMessage(Res.string.error_not_found), canRetry = false))

        // Assert
        onNodeWithText(message).assertIsDisplayed()
        onNodeWithText(retry).assertDoesNotExist()
    }

    // --- A reservation that is not collected ---

    // The formatting itself is tested in PriceFormatTest and PickupWindowFormatTest.
    @Test
    fun anActiveReservationShowsItsDetailsAndTheConfirmButton() = runComposeUiTest {
        // Arrange
        val from = "2026-12-30T16:00:00Z"
        val until = "2026-12-31T17:00:00Z"
        val reservation = ownReservation(
            status = ReservationStatus.ACTIVE,
            reservedPriceCents = 235,
            product = reservedProduct(name = "Goudse kaas", pickupFrom = from, pickupUntil = until),
        )
        val expected = listOf(
            "Goudse kaas",
            getString(Res.string.reservations_status_active),
            priceText(235),
            getString(Res.string.reservations_pickup_window, formatPickupWindow(from, until, languageTag)),
        )
        val confirm = getString(Res.string.reservation_confirm)

        // Act
        showContent(loaded(reservation))

        // Assert
        expected.forEach { onNodeWithText(it).assertIsDisplayed() }
        onNodeWithText(confirm).assertIsEnabled()
    }

    // Only an active reservation can be collected; the server refuses the others.
    @Test
    fun aLapsedReservationHasNoConfirmButton() = runComposeUiTest {
        // Arrange
        val lapsed = getString(Res.string.reservations_status_lapsed)
        val confirm = getString(Res.string.reservation_confirm)

        // Act
        showContent(loaded(ownReservation(status = ReservationStatus.LAPSED)))

        // Assert
        onNodeWithText(lapsed).assertIsDisplayed()
        onNodeWithText(confirm).assertDoesNotExist()
    }

    @Test
    fun aReservationWhoseProductWasRemovedSaysSo() = showsWithoutProduct(
        ownReservation(reservedPriceCents = 235, product = null),
        Res.string.reservations_product_gone,
    )

    @Test
    fun aReservationWhoseProductDidNotLoadSaysSo() = showsWithoutProduct(
        ownReservation(reservedPriceCents = 235, product = null, productLoadFailed = true),
        Res.string.reservations_product_not_loaded,
    )

    // The same text as on the card. Confirming needs only the reservation, so the button is there.
    private fun showsWithoutProduct(reservation: OwnReservation, name: StringResource) = runComposeUiTest {
        // Arrange
        val nameText = getString(name)
        val price = priceText(235)
        val window = getString(Res.string.reservations_pickup_window, "").trim()
        val confirm = getString(Res.string.reservation_confirm)

        // Act
        showContent(loaded(reservation))

        // Assert
        onNodeWithText(nameText).assertIsDisplayed()
        onNodeWithText(price).assertIsDisplayed()
        onAllNodesWithText(window, substring = true).assertCountEquals(0)
        onNodeWithText(confirm).assertIsEnabled()
    }

    // --- Confirming ---

    @Test
    fun theConfirmButtonIsOffWhileConfirming() = runComposeUiTest {
        val confirm = getString(Res.string.reservation_confirm)

        showContent(loaded(ownReservation()), isConfirming = true)

        onNodeWithText(confirm).assertIsNotEnabled()
    }

    // The API cannot undo it, so a tap on the button only asks. The question names the product.
    @Test
    fun confirmingAsksFirst() = runComposeUiTest {
        // Arrange
        var confirmed = 0
        val confirm = getString(Res.string.reservation_confirm)
        val title = getString(Res.string.reservation_confirm_title)
        val text = getString(Res.string.reservation_confirm_text)
        showContent(loaded(ownReservation(product = reservedProduct(name = "Brood"))), onConfirm = { confirmed++ })
        onNodeWithText(title).assertDoesNotExist()

        // Act
        onNodeWithText(confirm).performClick()

        // Assert
        onNodeWithText(title).assertIsDisplayed()
        onNodeWithText(text).assertIsDisplayed()
        onNode(hasText("Brood") and hasAnyAncestor(isDialog())).assertIsDisplayed()
        assertEquals(0, confirmed)
    }

    @Test
    fun agreeingConfirmsOnceAndClosesTheQuestion() = runComposeUiTest {
        // Arrange
        var confirmed = 0
        val confirm = getString(Res.string.reservation_confirm)
        val title = getString(Res.string.reservation_confirm_title)
        showContent(loaded(ownReservation()), onConfirm = { confirmed++ })
        onNodeWithText(confirm).performClick()

        // Act
        buttonInDialog(confirm).performClick()

        // Assert
        assertEquals(1, confirmed)
        onNodeWithText(title).assertDoesNotExist()
    }

    @Test
    fun notYetConfirmsNothing() = runComposeUiTest {
        // Arrange
        var confirmed = 0
        val confirm = getString(Res.string.reservation_confirm)
        val dismiss = getString(Res.string.reservation_confirm_dismiss)
        val title = getString(Res.string.reservation_confirm_title)
        showContent(loaded(ownReservation()), onConfirm = { confirmed++ })
        onNodeWithText(confirm).performClick()

        // Act
        buttonInDialog(dismiss).performClick()

        // Assert
        assertEquals(0, confirmed)
        onNodeWithText(title).assertDoesNotExist()
    }

    // Back counts as "not yet". DirectNavigationEventInput stands in for the back button of the phone.
    @Test
    fun goingBackFromTheQuestionConfirmsNothing() = runComposeUiTest {
        // Arrange
        var confirmed = 0
        val confirm = getString(Res.string.reservation_confirm)
        val title = getString(Res.string.reservation_confirm_title)
        val backButton = DirectNavigationEventInput()
        setContent {
            val owner = LocalNavigationEventDispatcherOwner.current
            LaunchedEffect(owner) { owner?.navigationEventDispatcher?.addInput(backButton) }
            ReservationDetailContent(
                uiState = ReservationDetailUiState(loaded(ownReservation())),
                onRetry = {},
                onConfirm = { confirmed++ },
            )
        }
        onNodeWithText(confirm).performClick()
        onNodeWithText(title).assertExists()

        // Act
        runOnIdle { backButton.backCompleted() }
        waitForIdle()

        // Assert
        assertEquals(0, confirmed)
        onNodeWithText(title).assertDoesNotExist()
    }

    // After a 422. The button stays on: the window can open a minute later, and the clock of the server decides.
    @Test
    fun aRefusalOutsideTheWindowShowsTheMessageAndKeepsTheButton() = runComposeUiTest {
        // Arrange
        val message = getString(Res.string.reservation_confirm_outside_window)
        val confirm = getString(Res.string.reservation_confirm)

        // Act
        showContent(
            loaded(ownReservation(product = reservedProduct(name = "Goudse kaas"))),
            confirmError = ErrorMessage(Res.string.reservation_confirm_outside_window),
        )

        // Assert
        onNodeWithText(message).assertIsDisplayed()
        onNodeWithText("Goudse kaas").assertIsDisplayed()
        onNodeWithText(confirm).assertIsEnabled()
    }

    // --- The confirmation ---

    // What the collector shows to the supplier. The time proves that it happened just now.
    @Test
    fun aCollectedReservationIsTheConfirmation() = runComposeUiTest {
        // Arrange
        val reservation = ownReservation(
            status = ReservationStatus.COLLECTED,
            reservedPriceCents = 235,
            product = reservedProduct(name = "Goudse kaas"),
            collectedAt = COLLECTED_AT,
        )
        val collected = getString(Res.string.reservations_status_collected)
        val time = getString(Res.string.reservation_collected_at, formatDeadline(COLLECTED_AT, languageTag))
        val price = priceText(235)
        val confirm = getString(Res.string.reservation_confirm)

        // Act
        showContent(loaded(reservation))

        // Assert
        onNode(hasText(collected) and isHeading()).assertIsDisplayed()
        listOf("Goudse kaas", price, time).forEach { onNodeWithText(it).assertIsDisplayed() }
        onNodeWithText(confirm).assertDoesNotExist()
    }

    @Test
    fun aCollectedReservationWithoutATimeLeavesTheTimeOut() = runComposeUiTest {
        // Arrange
        val collected = getString(Res.string.reservations_status_collected)
        val time = getString(Res.string.reservation_collected_at, "").trim()

        // Act
        showContent(loaded(ownReservation(status = ReservationStatus.COLLECTED, collectedAt = null)))

        // Assert
        onNode(hasText(collected) and isHeading()).assertIsDisplayed()
        onAllNodesWithText(time, substring = true).assertCountEquals(0)
    }
}
