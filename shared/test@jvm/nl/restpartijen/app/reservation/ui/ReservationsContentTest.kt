package nl.restpartijen.app.reservation.ui

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.click
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasProgressBarRangeInfo
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.navigationevent.DirectNavigationEventInput
import androidx.navigationevent.compose.LocalNavigationEventDispatcherOwner
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import nl.restpartijen.app.core.error.ErrorMessage
import nl.restpartijen.app.core.model.Session
import nl.restpartijen.app.core.network.ApiError
import nl.restpartijen.app.core.network.ApiResult
import nl.restpartijen.app.core.session.FakeSessionStore
import nl.restpartijen.app.core.ui.formatPickupWindow
import nl.restpartijen.app.core.ui.formatPrice
import nl.restpartijen.app.reservation.data.FakeOwnReservationsRepository
import nl.restpartijen.app.reservation.data.OwnReservation
import nl.restpartijen.app.reservation.data.ownReservation
import nl.restpartijen.app.reservation.data.reservedProduct
import nl.restpartijen.core.Role
import nl.restpartijen.core.reservation.model.ReservationStatus
import org.jetbrains.compose.resources.getString
import shared.generated.resources.Res
import shared.generated.resources.common_ok
import shared.generated.resources.common_retry
import shared.generated.resources.error_forbidden
import shared.generated.resources.error_network
import shared.generated.resources.reservations_cancel
import shared.generated.resources.reservations_cancel_conflict
import shared.generated.resources.reservations_cancel_description
import shared.generated.resources.reservations_cancel_keep
import shared.generated.resources.reservations_cancel_text
import shared.generated.resources.reservations_cancel_title
import shared.generated.resources.reservations_empty
import shared.generated.resources.reservations_open
import shared.generated.resources.reservations_pickup_window
import shared.generated.resources.reservations_price
import shared.generated.resources.reservations_product_gone
import shared.generated.resources.reservations_product_not_loaded
import shared.generated.resources.reservations_status_active
import shared.generated.resources.reservations_status_collected
import shared.generated.resources.reservations_status_lapsed
import java.util.Locale
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * UI tests of [ReservationsContent] (US-06, #170), drawn headless on the JVM. The content is stateless, so most tests
 * pass in one [ReservationsUiState]; only the test of the 409 (O-11) uses the real ViewModel. The texts come from
 * getString, so the tests pass in every language the JVM runs in.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class ReservationsContentTest {
    // On the JVM, LocalLocale follows the default Locale.
    private val languageTag = Locale.getDefault().toLanguageTag()

    // Only for the test with the real ViewModel: viewModelScope runs on Main, which a JVM test does not have.
    @BeforeTest
    fun setMainDispatcher() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @AfterTest
    fun resetMainDispatcher() {
        Dispatchers.resetMain()
    }

    private fun ComposeUiTest.showContent(
        list: ReservationList,
        cancellingId: Long? = null,
        cancelError: ErrorMessage? = null,
        onRetry: () -> Unit = {},
        onCancel: (Long) -> Unit = {},
        onDismissCancelError: () -> Unit = {},
        onReservationClick: (Long) -> Unit = {},
    ) = setContent {
        ReservationsContent(
            uiState = ReservationsUiState(list, cancellingId, cancelError),
            onRetry = onRetry,
            onCancel = onCancel,
            onDismissCancelError = onDismissCancelError,
            onReservationClick = onReservationClick,
        )
    }

    private fun loaded(vararg reservations: OwnReservation) = ReservationList.Loaded(reservations.toList())

    private suspend fun statusText(status: ReservationStatus): String = getString(
        when (status) {
            ReservationStatus.ACTIVE -> Res.string.reservations_status_active
            ReservationStatus.COLLECTED -> Res.string.reservations_status_collected
            ReservationStatus.LAPSED -> Res.string.reservations_status_lapsed
            ReservationStatus.CANCELLED -> error("The app never shows a cancelled reservation")
        },
    )

    // The button that confirms has the same text as the one on the card.
    private fun ComposeUiTest.buttonInDialog(text: String): SemanticsNodeInteraction =
        onNode(hasText(text) and hasClickAction() and hasAnyAncestor(isDialog()))

    // --- The list ---

    @Test
    fun loadingShowsAProgressIndicator() = runComposeUiTest {
        showContent(ReservationList.Loading)

        onNode(hasProgressBarRangeInfo(ProgressBarRangeInfo.Indeterminate)).assertExists()
    }

    @Test
    fun anEmptyListSaysSo() = runComposeUiTest {
        val empty = getString(Res.string.reservations_empty)

        showContent(loaded())

        onNodeWithText(empty).assertIsDisplayed()
    }

    // The formatting itself is tested in PriceFormatTest and PickupWindowFormatTest.
    @Test
    fun aCardShowsTheProductStatusPriceAndPickupWindow() = runComposeUiTest {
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
            statusText(ReservationStatus.ACTIVE),
            getString(Res.string.reservations_price, formatPrice(235, languageTag)),
            getString(Res.string.reservations_pickup_window, formatPickupWindow(from, until, languageTag)),
        )
        val gone = getString(Res.string.reservations_product_gone)

        // Act
        showContent(loaded(reservation))

        // Assert
        expected.forEach { onNodeWithText(it).assertIsDisplayed() }
        onNodeWithText(gone).assertDoesNotExist()
    }

    @Test
    fun aCollectedReservationIsLabelledCollectedAndCannotBeCancelled() =
        hasOnlyItsOwnLabelAndNoButton(ReservationStatus.COLLECTED)

    @Test
    fun aLapsedReservationIsLabelledLapsedAndCannotBeCancelled() =
        hasOnlyItsOwnLabelAndNoButton(ReservationStatus.LAPSED)

    private fun hasOnlyItsOwnLabelAndNoButton(status: ReservationStatus) = runComposeUiTest {
        // Arrange
        val label = statusText(status)
        val active = statusText(ReservationStatus.ACTIVE)
        val cancel = getString(Res.string.reservations_cancel)

        // Act
        showContent(loaded(ownReservation(status = status)))

        // Assert
        onNodeWithText(label).assertIsDisplayed()
        onNodeWithText(active).assertDoesNotExist()
        onNodeWithText(cancel).assertDoesNotExist()
    }

    // The product was removed: its name and pickup window are unknown, but the reservation and its price are not.
    @Test
    fun aReservationWithoutItsProductSaysSo() = runComposeUiTest {
        // Arrange
        val reservation = ownReservation(status = ReservationStatus.LAPSED, reservedPriceCents = 235, product = null)
        val gone = getString(Res.string.reservations_product_gone)
        val price = getString(Res.string.reservations_price, formatPrice(235, languageTag))
        val lapsed = statusText(ReservationStatus.LAPSED)
        val window = getString(Res.string.reservations_pickup_window, "").trim()

        // Act
        showContent(loaded(reservation))

        // Assert
        onNodeWithText(gone).assertIsDisplayed()
        onNodeWithText(price).assertIsDisplayed()
        onNodeWithText(lapsed).assertIsDisplayed()
        onAllNodesWithText(window, substring = true).assertCountEquals(0)
    }

    // The request for the product failed. That does not mean it was removed, so the card must not say so.
    @Test
    fun aReservationWhoseProductDidNotLoadSaysSo() = runComposeUiTest {
        // Arrange
        val reservation = ownReservation(reservedPriceCents = 235, product = null, productLoadFailed = true)
        val notLoaded = getString(Res.string.reservations_product_not_loaded)
        val gone = getString(Res.string.reservations_product_gone)
        val price = getString(Res.string.reservations_price, formatPrice(235, languageTag))
        val active = statusText(ReservationStatus.ACTIVE)
        val window = getString(Res.string.reservations_pickup_window, "").trim()
        val cancel = getString(Res.string.reservations_cancel)

        // Act
        showContent(loaded(reservation))

        // Assert
        onNodeWithText(notLoaded).assertIsDisplayed()
        onNodeWithText(price).assertIsDisplayed()
        onNodeWithText(active).assertIsDisplayed()
        onNodeWithText(cancel).assertIsEnabled()
        onNodeWithText(gone).assertDoesNotExist()
        onAllNodesWithText(window, substring = true).assertCountEquals(0)
    }

    // The app does not sort: the server gives the newest first.
    @Test
    fun theReservationsKeepTheirOrder() = runComposeUiTest {
        // Arrange
        val newest = ownReservation(id = 6, product = reservedProduct(name = "Brood"))
        val older = ownReservation(id = 9, product = reservedProduct(name = "Appels"))

        // Act
        showContent(loaded(newest, older))

        // Assert
        val newestTop = onNodeWithText("Brood").getBoundsInRoot().top
        val olderTop = onNodeWithText("Appels").getBoundsInRoot().top
        assertTrue(newestTop < olderTop, "The first reservation of the server must stay on top")
    }

    // More reservations than fit on the screen, so the list has to scroll.
    @Test
    fun everyReservationGetsACard() = runComposeUiTest {
        // Arrange
        val reservations = (1L..30L).map { ownReservation(id = it, product = reservedProduct(name = "Partij $it")) }

        // Act
        showContent(ReservationList.Loaded(reservations))

        // Assert
        reservations.forEach {
            val name = checkNotNull(it.product).name
            onNode(hasScrollToNodeAction()).performScrollToNode(hasText(name))
            onNodeWithText(name).assertExists()
        }
    }

    // --- Opening a reservation (US-11, #171) ---

    // Every status, because a collected reservation has a detail too. Tapped on the name, at its own place on the card:
    // the middle of a card can be its cancel button.
    @Test
    fun aTapOnACardOpensThatReservation() = runComposeUiTest {
        // Arrange
        val opened = mutableListOf<Long>()
        val list = loaded(
            ownReservation(id = 6, status = ReservationStatus.ACTIVE, product = reservedProduct(name = "Brood")),
            ownReservation(id = 5, status = ReservationStatus.COLLECTED, product = reservedProduct(name = "Appels")),
            ownReservation(id = 4, status = ReservationStatus.LAPSED, product = reservedProduct(name = "Peren")),
        )
        showContent(list, onReservationClick = { opened += it })

        // Act
        listOf("Appels", "Brood", "Peren").forEach { onNodeWithText(it, useUnmergedTree = true).performClick() }

        // Assert
        assertEquals(listOf(5L, 6L, 4L), opened)
    }

    // The button lies on the card, so its tap must not count for the card as well.
    @Test
    fun aTapOnTheCancelButtonDoesNotOpenTheReservation() = runComposeUiTest {
        // Arrange
        val opened = mutableListOf<Long>()
        val cancel = getString(Res.string.reservations_cancel)
        val title = getString(Res.string.reservations_cancel_title)
        showContent(loaded(ownReservation()), onReservationClick = { opened += it })

        // Act
        onNodeWithText(cancel).performClick()

        // Assert
        onNodeWithText(title).assertIsDisplayed()
        assertEquals(emptyList(), opened)
    }

    // A button that is off does not take the touch itself, so the touch could fall through to the card behind it. A real
    // touch, at the centre: on the button of the reservation that is being cancelled and on another one.
    @Test
    fun aTapOnACancelButtonThatIsOffDoesNothing() = runComposeUiTest {
        // Arrange
        val opened = mutableListOf<Long>()
        val cancel = getString(Res.string.reservations_cancel)
        val title = getString(Res.string.reservations_cancel_title)
        showContent(
            loaded(ownReservation(id = 6), ownReservation(id = 5)),
            cancellingId = 6,
            onReservationClick = { opened += it },
        )
        val buttons = onAllNodesWithText(cancel)
        buttons.assertCountEquals(2)

        repeat(2) { index ->
            // Act
            buttons[index].assertIsNotEnabled().performTouchInput { click() }
            waitForIdle()

            // Assert
            assertEquals(emptyList(), opened, "The touch on button $index reached the card")
            onNodeWithText(title).assertDoesNotExist()
        }
    }

    // A screen reader says what a double tap on the card does, instead of only "activate" (NFR-A7).
    @Test
    fun aCardSaysThatATapOpensTheReservation() = runComposeUiTest {
        // Arrange
        val open = getString(Res.string.reservations_open)

        // Act
        showContent(loaded(ownReservation(product = reservedProduct(name = "Brood"))))

        // Assert
        val card = onNode(hasText("Brood") and hasClickAction()).fetchSemanticsNode()
        assertEquals(open, card.config[SemanticsActions.OnClick].label)
    }

    // --- The scroll position after a refresh ---
    // The LazyColumn holds on to the card that was on top, so a newer one above it would stay out of sight.

    // The newest first, as from the server. More than fit on the screen, so the list can scroll.
    private val thirtyReservations =
        (30L downTo 1L).map { ownReservation(id = it, product = reservedProduct(name = "Partij $it")) }
    private val withANewerOne =
        listOf(ownReservation(id = 31, product = reservedProduct(name = "Partij 31"))) + thirtyReservations

    private fun ComposeUiTest.scrollTo(name: String) {
        onNode(hasScrollToNodeAction()).performScrollToNode(hasText(name))
        waitForIdle()
    }

    // Draws the content and returns the function that gives it another list, as a refresh does. While isShown is false,
    // the content is away but its saved state is kept, as with a tab that is not shown.
    private fun ComposeUiTest.showRefreshableList(isShown: () -> Boolean = { true }): (List<OwnReservation>) -> Unit {
        var uiState by mutableStateOf(ReservationsUiState(ReservationList.Loaded(thirtyReservations)))
        setContent {
            val stateHolder = rememberSaveableStateHolder()
            if (isShown()) {
                stateHolder.SaveableStateProvider("reservations") {
                    ReservationsContent(uiState = uiState, onRetry = {}, onCancel = {}, onDismissCancelError = {})
                }
            }
        }
        waitForIdle()
        return { reservations ->
            uiState = ReservationsUiState(ReservationList.Loaded(reservations))
            waitForIdle()
        }
    }

    @Test
    fun aNewerReservationIsVisibleAfterARefresh() = runComposeUiTest {
        // Arrange
        val refresh = showRefreshableList()
        onNodeWithText("Partij 30").assertIsDisplayed()

        // Act
        refresh(withANewerOne)

        // Assert
        onNodeWithText("Partij 31").assertIsDisplayed()
    }

    @Test
    fun aNewerReservationIsVisibleAfterARefreshFurtherDown() = runComposeUiTest {
        // Arrange
        val refresh = showRefreshableList()
        scrollTo("Partij 10")

        // Act
        refresh(withANewerOne)

        // Assert
        onNodeWithText("Partij 31").assertIsDisplayed()
    }

    // Nothing new on top, so the user keeps reading where they were.
    @Test
    fun aRefreshWithoutANewerReservationKeepsTheScrollPosition() = runComposeUiTest {
        // Arrange
        val refresh = showRefreshableList()
        scrollTo("Partij 10")
        val topBefore = onNodeWithText("Partij 10").assertIsDisplayed().getBoundsInRoot().top

        // Act: another list, or nothing would be drawn again. The change is at the end, out of sight.
        refresh(thirtyReservations.map { if (it.id == 1L) it.copy(status = ReservationStatus.LAPSED) else it })

        // Assert
        val topAfter = onNodeWithText("Partij 10").assertIsDisplayed().getBoundsInRoot().top
        assertEquals(topBefore, topAfter)
    }

    // Reserved on Discover: the tab comes back with the old list, and then the refresh brings the new one.
    @Test
    fun aNewerReservationIsVisibleAfterComingBackToTheTab() = runComposeUiTest {
        // Arrange
        var isShown by mutableStateOf(true)
        val refresh = showRefreshableList(isShown = { isShown })
        isShown = false
        waitForIdle()
        onNodeWithText("Partij 30").assertDoesNotExist()
        isShown = true
        waitForIdle()
        onNodeWithText("Partij 30").assertIsDisplayed()

        // Act
        refresh(withANewerOne)

        // Assert
        onNodeWithText("Partij 31").assertIsDisplayed()
    }

    // --- Errors of the list ---

    @Test
    fun anErrorThatAllowsRetryShowsTheMessageAndRetry() = runComposeUiTest {
        // Arrange
        var retries = 0
        val message = getString(Res.string.error_network)
        val retry = getString(Res.string.common_retry)
        val error = ReservationList.Error(ErrorMessage(Res.string.error_network), canRetry = true)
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
        val message = getString(Res.string.error_forbidden)
        val retry = getString(Res.string.common_retry)

        // Act
        showContent(ReservationList.Error(ErrorMessage(Res.string.error_forbidden), canRetry = false))

        // Assert
        onNodeWithText(message).assertIsDisplayed()
        onNodeWithText(retry).assertDoesNotExist()
    }

    // --- Cancelling ---

    @Test
    fun onlyAnActiveReservationHasACancelButton() = runComposeUiTest {
        // Arrange
        val cancel = getString(Res.string.reservations_cancel)
        val list = loaded(
            ownReservation(id = 1, status = ReservationStatus.COLLECTED),
            ownReservation(id = 2, status = ReservationStatus.ACTIVE),
            ownReservation(id = 3, status = ReservationStatus.LAPSED),
        )

        // Act
        showContent(list)

        // Assert
        onAllNodesWithText(cancel).assertCountEquals(1)
        onNodeWithText(cancel).assertIsEnabled()
    }

    // One cancel at a time, so the buttons on the other cards are off too.
    @Test
    fun theCancelButtonsAreOffWhileOneIsBeingCancelled() = runComposeUiTest {
        // Arrange
        val cancel = getString(Res.string.reservations_cancel)

        // Act
        showContent(loaded(ownReservation(id = 1), ownReservation(id = 2)), cancellingId = 1)

        // Assert
        val buttons = onAllNodesWithText(cancel)
        buttons.assertCountEquals(2)
        buttons[0].assertIsNotEnabled()
        buttons[1].assertIsNotEnabled()
    }

    @Test
    fun cancellingAsksForConfirmationFirst() = runComposeUiTest {
        // Arrange
        val cancelled = mutableListOf<Long>()
        val cancel = getString(Res.string.reservations_cancel)
        val title = getString(Res.string.reservations_cancel_title)
        val text = getString(Res.string.reservations_cancel_text)
        showContent(loaded(ownReservation()), onCancel = { cancelled += it })
        onNodeWithText(title).assertDoesNotExist()

        // Act
        onNodeWithText(cancel).performClick()

        // Assert
        onNodeWithText(title).assertIsDisplayed()
        onNodeWithText(text).assertIsDisplayed()
        assertEquals(emptyList(), cancelled)
    }

    // Two active cards, so the test also sees that the id belongs to the tapped card.
    @Test
    fun confirmingCancelsThatReservationOnce() = runComposeUiTest {
        // Arrange
        val cancelled = mutableListOf<Long>()
        val cancel = getString(Res.string.reservations_cancel)
        val title = getString(Res.string.reservations_cancel_title)
        showContent(loaded(ownReservation(id = 5), ownReservation(id = 6)), onCancel = { cancelled += it })
        onAllNodesWithText(cancel)[1].performClick()

        // Act
        buttonInDialog(cancel).performClick()

        // Assert
        assertEquals(listOf(6L), cancelled)
        onNodeWithText(title).assertDoesNotExist()
    }

    @Test
    fun keepingTheReservationCancelsNothing() = runComposeUiTest {
        // Arrange
        val cancelled = mutableListOf<Long>()
        val cancel = getString(Res.string.reservations_cancel)
        val keep = getString(Res.string.reservations_cancel_keep)
        val title = getString(Res.string.reservations_cancel_title)
        showContent(loaded(ownReservation()), onCancel = { cancelled += it })
        onNodeWithText(cancel).performClick()

        // Act
        buttonInDialog(keep).performClick()

        // Assert
        assertEquals(emptyList(), cancelled)
        onNodeWithText(title).assertDoesNotExist()
    }

    // Back counts as keep. DirectNavigationEventInput stands in for the back button of the phone.
    @Test
    fun goingBackFromTheDialogCancelsNothing() = runComposeUiTest {
        // Arrange
        val cancelled = mutableListOf<Long>()
        val cancel = getString(Res.string.reservations_cancel)
        val title = getString(Res.string.reservations_cancel_title)
        val backButton = DirectNavigationEventInput()
        setContent {
            val owner = LocalNavigationEventDispatcherOwner.current
            LaunchedEffect(owner) { owner?.navigationEventDispatcher?.addInput(backButton) }
            ReservationsContent(
                uiState = ReservationsUiState(loaded(ownReservation())),
                onRetry = {},
                onCancel = { cancelled += it },
                onDismissCancelError = {},
            )
        }
        onNodeWithText(cancel).performClick()
        onNodeWithText(title).assertExists()

        // Act
        runOnIdle { backButton.backCompleted() }
        waitForIdle()

        // Assert
        assertEquals(emptyList(), cancelled)
        onNodeWithText(title).assertDoesNotExist()
    }

    // The dialog covers the card, so it says itself which reservation it is about. Not the first card, so a dialog that
    // always takes the first name fails.
    @Test
    fun theDialogNamesTheProductThatIsCancelled() = runComposeUiTest {
        // Arrange
        val cancel = getString(Res.string.reservations_cancel)
        val bread = ownReservation(id = 6, product = reservedProduct(name = "Brood"))
        val apples = ownReservation(id = 5, product = reservedProduct(name = "Appels"))
        showContent(loaded(bread, apples))

        // Act
        onAllNodesWithText(cancel)[1].performClick()

        // Assert: only in the dialog, because the names are on the cards too.
        onNode(hasText("Appels") and hasAnyAncestor(isDialog())).assertIsDisplayed()
        onNode(hasText("Brood") and hasAnyAncestor(isDialog())).assertDoesNotExist()
    }

    // With only its text, a screen reader reads the same button on every card (NFR-A7).
    @Test
    fun everyCancelButtonSaysWhichProductItIsAbout() = runComposeUiTest {
        // Arrange: the last product was removed, so it has no name.
        val cancel = getString(Res.string.reservations_cancel)
        val names = listOf("Brood", "Appels", getString(Res.string.reservations_product_gone))
        val descriptions = names.map { getString(Res.string.reservations_cancel_description, it) }
        val list = loaded(
            ownReservation(id = 6, product = reservedProduct(name = "Brood")),
            ownReservation(id = 5, product = reservedProduct(name = "Appels")),
            ownReservation(id = 4, product = null),
        )

        // Act
        showContent(list)

        // Assert: in the order of the cards, and the visible text stays the same.
        val buttons = onAllNodes(hasText(cancel) and hasClickAction())
        buttons.assertCountEquals(descriptions.size)
        descriptions.forEachIndexed { index, description -> buttons[index].assertContentDescriptionEquals(description) }
    }

    // Cancelling needs only the reservation, so it works without the product. Two of these cards have the same text in
    // the place of the name, so the button and the dialog also give the price, to tell them apart.
    @Test
    fun aReservationWhoseProductDidNotLoadCanBeCancelled() = runComposeUiTest {
        // Arrange
        val cancelled = mutableListOf<Long>()
        val cancel = getString(Res.string.reservations_cancel)
        val title = getString(Res.string.reservations_cancel_title)
        val notLoaded = getString(Res.string.reservations_product_not_loaded)
        val prices = listOf(235L, 1299L).map { getString(Res.string.reservations_price, formatPrice(it, languageTag)) }
        val descriptions = prices.map { getString(Res.string.reservations_cancel_description, "$notLoaded, $it") }
        val first = ownReservation(id = 6, reservedPriceCents = 235, product = null, productLoadFailed = true)
        val second = ownReservation(id = 5, reservedPriceCents = 1299, product = null, productLoadFailed = true)
        showContent(loaded(first, second), onCancel = { cancelled += it })
        val buttons = onAllNodes(hasText(cancel) and hasClickAction())
        buttons.assertCountEquals(2)
        descriptions.forEachIndexed { index, description -> buttons[index].assertContentDescriptionEquals(description) }

        // Act
        buttons[1].performClick()

        // Assert: the price of the tapped card, not of the first one.
        onNode(hasText(notLoaded) and hasAnyAncestor(isDialog())).assertIsDisplayed()
        onNode(hasText(prices[1]) and hasAnyAncestor(isDialog())).assertIsDisplayed()
        onNode(hasText(prices[0]) and hasAnyAncestor(isDialog())).assertDoesNotExist()
        assertEquals(emptyList(), cancelled)

        // Act
        buttonInDialog(cancel).performClick()

        // Assert
        assertEquals(listOf(5L), cancelled)
        onNodeWithText(title).assertDoesNotExist()
    }

    // The name already says which reservation it is.
    @Test
    fun theDialogOfALoadedProductShowsNoPrice() = runComposeUiTest {
        // Arrange
        val cancel = getString(Res.string.reservations_cancel)
        val price = formatPrice(235, languageTag)
        showContent(loaded(ownReservation(reservedPriceCents = 235, product = reservedProduct(name = "Brood"))))

        // Act
        onNodeWithText(cancel).performClick()

        // Assert
        onNode(hasText("Brood") and hasAnyAncestor(isDialog())).assertIsDisplayed()
        onNode(hasText(price, substring = true) and hasAnyAncestor(isDialog())).assertDoesNotExist()
    }

    @Test
    fun aCancelErrorIsAboveTheListAndCanBeClosed() = runComposeUiTest {
        // Arrange
        var dismissed = 0
        val conflict = getString(Res.string.reservations_cancel_conflict)
        val ok = getString(Res.string.common_ok)

        // Act
        showContent(
            loaded(ownReservation(product = reservedProduct(name = "Goudse kaas"))),
            cancelError = ErrorMessage(Res.string.reservations_cancel_conflict),
            onDismissCancelError = { dismissed++ },
        )

        // Assert
        val messageTop = onNodeWithText(conflict).assertIsDisplayed().getBoundsInRoot().top
        val cardTop = onNodeWithText("Goudse kaas").assertIsDisplayed().getBoundsInRoot().top
        assertTrue(messageTop < cardTop, "The message must be above the list")

        // Act
        onNodeWithText(ok).performClick()

        // Assert
        assertEquals(1, dismissed)
    }

    // O-11, the UI test of an error: the supplier confirmed the pickup after this list was loaded, so the server
    // answers the cancel with 409. The real ViewModel, a fake repository.
    @Test
    fun cancellingAHandledReservationExplainsWhyAndRefreshesTheList() = runComposeUiTest {
        // Arrange
        val cancel = getString(Res.string.reservations_cancel)
        val conflict = getString(Res.string.reservations_cancel_conflict)
        val collected = statusText(ReservationStatus.COLLECTED)
        val ok = getString(Res.string.common_ok)
        val sessionStore = FakeSessionStore(Session("test-token", Role.COLLECTOR, supplierId = null))
        val repository = FakeOwnReservationsRepository(sessionStore, listOf(ownReservation(id = 5)))
        val viewModel = ReservationsViewModel(repository, sessionStore)
        setContent {
            val uiState by viewModel.uiState.collectAsState()
            LaunchedEffect(Unit) { viewModel.onShown() }
            ReservationsContent(
                uiState = uiState,
                onRetry = viewModel::load,
                onCancel = viewModel::cancel,
                onDismissCancelError = viewModel::dismissCancelError,
            )
        }
        waitForIdle()
        assertEquals(1, repository.loads)
        repository.reservations = listOf(ownReservation(id = 5, status = ReservationStatus.COLLECTED))
        repository.nextCancel {
            ApiResult.Failure(ApiError.Http(409, "Only an ACTIVE reservation can be cancelled"))
        }

        // Act
        onNodeWithText(cancel).performClick()
        buttonInDialog(cancel).performClick()
        waitForIdle()

        // Assert
        assertEquals(listOf(5L), repository.cancelRequests)
        assertEquals(2, repository.loads)
        onNodeWithText(conflict).assertIsDisplayed()
        onNodeWithText(collected).assertIsDisplayed()
        onNodeWithText(cancel).assertDoesNotExist()

        // Act
        onNodeWithText(ok).performClick()
        waitForIdle()

        // Assert
        onNodeWithText(conflict).assertDoesNotExist()
        onNodeWithText(collected).assertIsDisplayed()
    }
}
