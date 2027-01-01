package nl.restpartijen.app.reservation.ui

import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasProgressBarRangeInfo
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isPopup
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.v2.runComposeUiTest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import nl.restpartijen.app.core.error.ErrorMessage
import nl.restpartijen.app.core.ui.formatDistance
import nl.restpartijen.app.core.ui.formatPrice
import nl.restpartijen.app.core.ui.label
import nl.restpartijen.app.reservation.data.Coordinates
import nl.restpartijen.app.reservation.data.FakeLocationProvider
import nl.restpartijen.app.reservation.data.FakeSearchRepository
import nl.restpartijen.app.reservation.data.SearchFilter
import nl.restpartijen.app.reservation.data.foundProduct
import nl.restpartijen.app.reservation.data.north
import nl.restpartijen.core.ProductCategory
import org.jetbrains.compose.resources.getPluralString
import org.jetbrains.compose.resources.getString
import shared.generated.resources.Res
import shared.generated.resources.category_ambient
import shared.generated.resources.category_fresh
import shared.generated.resources.category_frozen
import shared.generated.resources.common_retry
import shared.generated.resources.discover_category_all
import shared.generated.resources.discover_days_left
import shared.generated.resources.discover_discount
import shared.generated.resources.discover_distance
import shared.generated.resources.discover_distance_below_1_km
import shared.generated.resources.discover_empty
import shared.generated.resources.discover_filter_any
import shared.generated.resources.discover_hours_left
import shared.generated.resources.discover_location_where
import shared.generated.resources.discover_location_why
import shared.generated.resources.discover_max_price
import shared.generated.resources.discover_max_price_value
import shared.generated.resources.discover_min_days
import shared.generated.resources.discover_min_shelf_life
import shared.generated.resources.discover_original_price
import shared.generated.resources.discover_show_distance
import shared.generated.resources.error_network
import shared.generated.resources.error_unexpected
import shared.generated.resources.permission_ask_again
import shared.generated.resources.permission_not_now
import java.util.Locale
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * UI tests of [DiscoverContent] (US-04, #164), drawn headless on the JVM. The content is stateless, so most tests pass
 * in one [DiscoverUiState]. The texts come from getString, so the tests pass in every language the JVM runs in.
 *
 * A category is both a chip and a text on a card, and a card is one node for a screen reader. So a test first finds the
 * card by the name of the product, and then checks the texts in it.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class DiscoverContentTest {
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
        results: SearchResults,
        filter: SearchFilter = SearchFilter(),
        onFilterChange: (SearchFilter) -> Unit = {},
        onRetry: () -> Unit = {},
        onProductClick: (Long) -> Unit = {},
    ) = setContent {
        DiscoverContent(
            uiState = DiscoverUiState(filter, results),
            onFilterChange = onFilterChange,
            onRetry = onRetry,
            onProductClick = onProductClick,
        )
    }

    // The card of a product, after scrolling the list to it: a LazyColumn only draws what is on screen. The vertical
    // axis keeps a row of chips that can scroll sideways out of the search.
    private fun ComposeUiTest.card(name: String): SemanticsNodeInteraction {
        val list = SemanticsMatcher.keyIsDefined(SemanticsProperties.VerticalScrollAxisRange)
        onNode(hasScrollToNodeAction() and list).performScrollToNode(hasText(name))
        return onNode(hasText(name) and hasClickAction())
    }

    private fun SemanticsNodeInteraction.texts(): List<String> =
        fetchSemanticsNode().config[SemanticsProperties.Text].map { it.text }

    // A chip or a menu button. Only for a screen without cards, because a card has the text of its category too.
    private fun ComposeUiTest.filterControl(text: String): SemanticsNodeInteraction =
        onNode(hasText(text) and hasClickAction() and !hasAnyAncestor(isPopup()))

    private fun ComposeUiTest.chooseInMenu(menu: String, item: String) {
        filterControl(menu).performClick()
        waitForIdle()
        onNode(hasText(item) and hasAnyAncestor(isPopup())).performClick()
        waitForIdle()
    }

    private fun hasRole(role: Role) = SemanticsMatcher.expectValue(SemanticsProperties.Role, role)

    private fun price(cents: Long): String = formatPrice(cents, languageTag)

    private suspend fun hoursLeft(hours: Int): String = getPluralString(Res.plurals.discover_hours_left, hours, hours)

    private suspend fun daysLeft(days: Int): String = getPluralString(Res.plurals.discover_days_left, days, days)

    private suspend fun minDays(days: Int): String = getPluralString(Res.plurals.discover_min_days, days, days)

    // --- The list ---

    @Test
    fun aCardShowsEverythingAboutTheProduct() = runComposeUiTest {
        // Arrange
        val product = foundProduct(
            name = "Goudse kaas",
            category = ProductCategory.FRESH,
            supplierName = "Bakkerij Jansen",
            originalPriceCents = 356,
            discountPercentage = 30,
            currentPriceCents = 249,
            shelfLifeRemainingHours = 18,
        )
        val expected = listOf(
            getString(Res.string.category_fresh),
            "Bakkerij Jansen",
            price(356),
            getString(Res.string.discover_discount, 30),
            price(249),
            hoursLeft(18),
        )

        // Act
        showContent(SearchResults.Found(listOf(product)))

        // Assert
        val card = card("Goudse kaas")
        expected.forEach { card.assert(hasText(it, substring = true)) }
    }

    // A screen reader does not say that a price is crossed out, so without this the user hears two loose prices.
    // The unmerged tree has each text of the card as its own node.
    @Test
    fun onlyTheOldPriceIsDescribedAsTheOldPrice() = runComposeUiTest {
        // Arrange
        val product = foundProduct(originalPriceCents = 356, discountPercentage = 30, currentPriceCents = 249)
        val description = getString(Res.string.discover_original_price, price(356))

        // Act
        showContent(SearchResults.Found(listOf(product)))

        // Assert
        card(product.name).assertExists()
        onNodeWithText(price(356), useUnmergedTree = true).assertContentDescriptionEquals(description)
        onNodeWithText(price(249), useUnmergedTree = true)
            .assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.ContentDescription))
    }

    // Without a discount both prices are the same, so the card shows the price once.
    @Test
    fun aCardWithoutDiscountShowsOnlyTheCurrentPrice() = runComposeUiTest {
        // Arrange
        val product = foundProduct(originalPriceCents = 899, discountPercentage = 0, currentPriceCents = 899)
        val noDiscount = getString(Res.string.discover_discount, 0)

        // Act
        showContent(SearchResults.Found(listOf(product)))

        // Assert
        val card = card(product.name)
        assertEquals(1, card.texts().count { price(899) in it }, "The price must be on the card once")
        card.assert(!hasText(noDiscount, substring = true))
    }

    // Below 48 hours in hours, from 48 hours in whole days, rounded down: 71 hours is still 2 days.
    @Test
    fun aCardShowsHoursBelow48HoursAndDaysFromThere() = runComposeUiTest {
        // Arrange
        val expectedByHours = mapOf(
            0L to hoursLeft(0),
            1L to hoursLeft(1),
            47L to hoursLeft(47),
            48L to daysLeft(2),
            71L to daysLeft(2),
            72L to daysLeft(3),
        )
        var product by mutableStateOf(foundProduct())
        setContent {
            DiscoverContent(
                uiState = DiscoverUiState(results = SearchResults.Found(listOf(product))),
                onFilterChange = {},
                onRetry = {},
                onProductClick = {},
            )
        }

        expectedByHours.forEach { (hours, expected) ->
            // Act
            product = foundProduct(shelfLifeRemainingHours = hours)
            waitForIdle()

            // Assert
            card(product.name).assert(hasText(expected))
        }
    }

    // More products than fit on the screen, so the list has to scroll.
    @Test
    fun everyProductGetsACard() = runComposeUiTest {
        // Arrange
        val products = (1L..30L).map { foundProduct(id = it, name = "Partij $it") }

        // Act
        showContent(SearchResults.Found(products))

        // Assert
        products.forEach { card(it.name).assertExists() }
    }

    @Test
    fun tappingACardOpensThatProduct() = runComposeUiTest {
        // Arrange: two products, so the test also sees that the id belongs to the tapped card.
        val opened = mutableListOf<Long>()
        val products = listOf(foundProduct(id = 1, name = "Goudse kaas"), foundProduct(id = 2, name = "Brood"))
        showContent(SearchResults.Found(products), onProductClick = { opened += it })

        // Act
        card("Brood").performClick()

        // Assert
        assertEquals(listOf(2L), opened)
    }

    // --- The distance ---

    // Below 1 km an exact number says more than the position can know, so the card has a text for it. Each point is
    // just beside its edge, because coordinates cannot hold exactly 1000 metres.
    @Test
    fun aCardShowsTheDistanceToTheSupplier() = runComposeUiTest {
        // Arrange
        val user = Coordinates(latitude = 52.09, longitude = 5.12)
        val below1Km = getString(Res.string.discover_distance_below_1_km)
        val expectedByMeters = mapOf(
            0.0 to below1Km,
            999.0 to below1Km,
            1001.0 to distance(1000.0),
            2300.0 to distance(2300.0),
            12_000.0 to distance(12_000.0),
        )
        var product by mutableStateOf(foundProduct())
        setContent {
            DiscoverContent(
                uiState = DiscoverUiState(results = SearchResults.Found(listOf(product)), userLocation = user),
                onFilterChange = {},
                onRetry = {},
                onProductClick = {},
            )
        }

        expectedByMeters.forEach { (meters, expected) ->
            // Act
            product = foundProduct(supplierLocation = user.north(meters))
            waitForIdle()

            // Assert
            card(product.name).assert(hasText(expected))
        }
    }

    // The app does not sort: the order stays that of the server, soonest best-before first.
    @Test
    fun theDistanceDoesNotChangeTheOrder() = runComposeUiTest {
        // Arrange
        val user = Coordinates(latitude = 52.09, longitude = 5.12)
        val far = foundProduct(id = 1, name = "Goudse kaas", supplierLocation = user.north(30_000.0))
        val near = foundProduct(id = 2, name = "Brood", supplierLocation = user.north(2300.0))

        // Act
        setContent {
            DiscoverContent(
                uiState = DiscoverUiState(results = SearchResults.Found(listOf(far, near)), userLocation = user),
                onFilterChange = {},
                onRetry = {},
                onProductClick = {},
            )
        }

        // Assert
        val farTop = onNodeWithText("Goudse kaas").getBoundsInRoot().top
        val nearTop = onNodeWithText("Brood").getBoundsInRoot().top
        assertTrue(farTop < nearTop, "The first product of the server must stay on top")
    }

    // #191, no location: the card leaves the distance out, and the rest of it works. Every distance text has "km" in
    // it, in both languages, so this also catches a distance to a made-up position.
    @Test
    fun withoutAPositionACardShowsNoDistance() = runComposeUiTest {
        // Arrange
        val opened = mutableListOf<Long>()
        val product = foundProduct(id = 42, currentPriceCents = 249)
        val fresh = getString(Res.string.category_fresh)

        // Act
        showContent(SearchResults.Found(listOf(product)), onProductClick = { opened += it })

        // Assert
        val card = card(product.name)
        assertEquals(emptyList(), card.texts().filter { "km" in it })
        listOf(fresh, product.supplierName, price(249)).forEach { card.assert(hasText(it, substring = true)) }
        card.performClick()
        assertEquals(listOf(42L), opened)
    }

    private suspend fun distance(meters: Double): String =
        getString(Res.string.discover_distance, formatDistance(meters, languageTag))

    // --- The notice about the location permission ---

    private fun ComposeUiTest.showNotice(
        permission: LocationPermission,
        results: SearchResults = SearchResults.Found(listOf(foundProduct())),
    ) = setContent {
        DiscoverContent(
            uiState = DiscoverUiState(results = results),
            onFilterChange = {},
            onRetry = {},
            onProductClick = {},
            locationPermission = permission,
        )
    }

    // Not asked yet: the user asks for the distance, and only then Android shows its question.
    @Test
    fun beforeTheFirstQuestionTheNoticeOffersToShowTheDistance() = runComposeUiTest {
        // Arrange
        var asked = 0
        var notNow = 0
        val why = getString(Res.string.discover_location_why)
        val where = getString(Res.string.discover_location_where)
        val askAgain = getString(Res.string.permission_ask_again)
        val permission = LocationPermission(
            isGranted = false,
            notice = LocationNoticeKind.NOT_ASKED_YET,
            onAsk = { asked++ },
            onNotNow = { notNow++ },
        )
        showNotice(permission)
        onNodeWithText(why).assertIsDisplayed()
        onNodeWithText(where).assertDoesNotExist()
        onNodeWithText(askAgain).assertDoesNotExist()

        // Act and assert: each button calls only its own action.
        onNodeWithText(getString(Res.string.discover_show_distance)).performClick()
        assertEquals(1 to 0, asked to notNow)

        onNodeWithText(getString(Res.string.permission_not_now)).performClick()
        assertEquals(1 to 1, asked to notNow)
    }

    // Refused once: Android can still show its question.
    @Test
    fun afterOneRefusalTheNoticeOffersToAskAgain() = runComposeUiTest {
        // Arrange
        var asked = 0
        var notNow = 0
        val why = getString(Res.string.discover_location_why)
        val where = getString(Res.string.discover_location_where)
        val permission = LocationPermission(
            isGranted = false,
            notice = LocationNoticeKind.CAN_ASK_AGAIN,
            onAsk = { asked++ },
            onNotNow = { notNow++ },
        )
        showNotice(permission)
        onNodeWithText(why).assertIsDisplayed()
        onNodeWithText(where).assertDoesNotExist()
        onNodeWithText(getString(Res.string.discover_show_distance)).assertDoesNotExist()

        // Act and assert: each button calls only its own action.
        onNodeWithText(getString(Res.string.permission_ask_again)).performClick()
        assertEquals(1 to 0, asked to notNow)

        onNodeWithText(getString(Res.string.permission_not_now)).performClick()
        assertEquals(1 to 1, asked to notNow)
    }

    // Refused for good: Android no longer shows its question, so a button for it would do nothing.
    @Test
    fun afterAFinalRefusalTheNoticePointsToTheSettings() = runComposeUiTest {
        // Arrange
        var notNow = 0
        val why = getString(Res.string.discover_location_why)
        val where = getString(Res.string.discover_location_where)
        val askAgain = getString(Res.string.permission_ask_again)
        val permission = LocationPermission(
            isGranted = false,
            notice = LocationNoticeKind.TURN_ON_IN_SETTINGS,
            onNotNow = { notNow++ },
        )
        showNotice(permission)
        onNodeWithText(why).assertIsDisplayed()
        onNodeWithText(where).assertIsDisplayed()
        onNodeWithText(askAgain).assertDoesNotExist()
        onNodeWithText(getString(Res.string.discover_show_distance)).assertDoesNotExist()

        // Act
        onNodeWithText(getString(Res.string.permission_not_now)).performClick()

        // Assert
        assertEquals(1, notNow)
    }

    // Allowed, or refused and then "Not now": in both cases there is nothing to tell.
    @Test
    fun withoutANoticeNothingIsSaidAboutTheLocation() = runComposeUiTest {
        // Arrange
        val texts = listOf(
            getString(Res.string.discover_location_why),
            getString(Res.string.discover_location_where),
            getString(Res.string.discover_show_distance),
            getString(Res.string.permission_ask_again),
            getString(Res.string.permission_not_now),
        )
        var isGranted by mutableStateOf(false)
        setContent {
            DiscoverContent(
                uiState = DiscoverUiState(results = SearchResults.Found(listOf(foundProduct()))),
                onFilterChange = {},
                onRetry = {},
                onProductClick = {},
                locationPermission = LocationPermission(isGranted = isGranted),
            )
        }

        listOf(false, true).forEach {
            // Act
            isGranted = it
            waitForIdle()

            // Assert
            texts.forEach { text -> onNodeWithText(text).assertDoesNotExist() }
        }
    }

    // The notice is a card in the list, not a full screen: the filters and the products stay usable.
    @Test
    fun theNoticeIsAboveTheResultsAndHidesNothing() = runComposeUiTest {
        // Arrange
        val why = getString(Res.string.discover_location_why)
        val allCategories = getString(Res.string.discover_category_all)

        // Act
        showNotice(LocationPermission(isGranted = false, notice = LocationNoticeKind.CAN_ASK_AGAIN))

        // Assert
        filterControl(allCategories).assertIsDisplayed()
        val noticeTop = onNodeWithText(why).assertIsDisplayed().getBoundsInRoot().top
        val productTop = onNodeWithText(foundProduct().name).assertIsDisplayed().getBoundsInRoot().top
        assertTrue(noticeTop < productTop, "The notice must be above the first product")
    }

    // The permission has nothing to do with the search, so the notice does not wait for a list.
    @Test
    fun theNoticeShowsWithoutAList() = runComposeUiTest {
        // Arrange
        val why = getString(Res.string.discover_location_why)
        val allResults = listOf(
            SearchResults.Loading,
            SearchResults.Error(ErrorMessage(Res.string.error_network), canRetry = true),
            SearchResults.Found(emptyList()),
        )
        var results by mutableStateOf<SearchResults>(SearchResults.Loading)
        setContent {
            DiscoverContent(
                uiState = DiscoverUiState(results = results),
                onFilterChange = {},
                onRetry = {},
                onProductClick = {},
                locationPermission = LocationPermission(false, LocationNoticeKind.CAN_ASK_AGAIN),
            )
        }

        allResults.forEach {
            // Act
            results = it
            waitForIdle()

            // Assert
            onNodeWithText(why).assertIsDisplayed()
        }
    }

    // --- Loading, nothing found and errors ---

    @Test
    fun loadingShowsAProgressIndicator() = runComposeUiTest {
        // Act
        showContent(SearchResults.Loading)

        // Assert
        onNode(hasProgressBarRangeInfo(ProgressBarRangeInfo.Indeterminate)).assertExists()
    }

    @Test
    fun anEmptyResultShowsItsOwnText() = runComposeUiTest {
        // Arrange
        val emptyText = getString(Res.string.discover_empty)

        // Act
        showContent(SearchResults.Found(emptyList()))

        // Assert
        onNodeWithText(emptyText).assertIsDisplayed()
    }

    // #191: without network the user sees what is wrong and can try again.
    @Test
    fun aNetworkErrorShowsTheMessageAndRetry() = runComposeUiTest {
        // Arrange
        var retries = 0
        val message = getString(Res.string.error_network)
        val error = SearchResults.Error(ErrorMessage(Res.string.error_network), canRetry = true)
        showContent(error, onRetry = { retries++ })
        onNodeWithText(message).assertIsDisplayed()

        // Act
        onNodeWithText(getString(Res.string.common_retry)).performClick()

        // Assert
        assertEquals(1, retries)
    }

    @Test
    fun anErrorWithoutRetryShowsOnlyTheMessage() = runComposeUiTest {
        // Arrange
        val message = getString(Res.string.error_unexpected)
        val retry = getString(Res.string.common_retry)

        // Act
        showContent(SearchResults.Error(ErrorMessage(Res.string.error_unexpected), canRetry = false))

        // Assert
        onNodeWithText(message).assertIsDisplayed()
        onNodeWithText(retry).assertDoesNotExist()
    }

    // --- The filters ---

    // Otherwise a filter that finds nothing, or fails, could not be changed any more.
    @Test
    fun theFiltersStayVisibleWithoutAList() = runComposeUiTest {
        // Arrange
        val controls = listOf(
            getString(Res.string.discover_category_all),
            getString(Res.string.category_fresh),
            getString(Res.string.category_frozen),
            getString(Res.string.category_ambient),
            getString(Res.string.discover_max_price),
            getString(Res.string.discover_min_shelf_life),
        )
        val allResults = listOf(
            SearchResults.Loading,
            SearchResults.Error(ErrorMessage(Res.string.error_network), canRetry = true),
            SearchResults.Found(emptyList()),
        )
        var results by mutableStateOf<SearchResults>(SearchResults.Loading)
        setContent {
            DiscoverContent(
                uiState = DiscoverUiState(results = results),
                onFilterChange = {},
                onRetry = {},
                onProductClick = {},
            )
        }

        allResults.forEach {
            // Act
            results = it
            waitForIdle()

            // Assert
            controls.forEach { control -> filterControl(control).assertIsDisplayed() }
        }
    }

    // A screen reader hears which category is on, so the chips need the selected property.
    @Test
    fun onlyTheChosenCategoryIsSelected() = runComposeUiTest {
        // Arrange: null is the chip for all categories.
        val chips = mapOf(null to getString(Res.string.discover_category_all)) +
            ProductCategory.entries.associateWith { getString(it.label) }
        var filter by mutableStateOf(SearchFilter())
        setContent {
            DiscoverContent(
                uiState = DiscoverUiState(filter, SearchResults.Loading),
                onFilterChange = {},
                onRetry = {},
                onProductClick = {},
            )
        }

        chips.keys.forEach { chosen ->
            // Act
            filter = SearchFilter(category = chosen)
            waitForIdle()

            // Assert
            chips.forEach { (category, text) ->
                if (category == chosen) {
                    filterControl(text).assertIsSelected()
                } else {
                    filterControl(text).assertIsNotSelected()
                }
            }
        }
    }

    // Only one category can be on, so a screen reader must call a chip a radio button and not a checkbox.
    @Test
    fun theCategoryChipsAreRadioButtons() = runComposeUiTest {
        // Arrange
        val chosen = getString(Res.string.category_frozen)
        val others = listOf(
            getString(Res.string.discover_category_all),
            getString(Res.string.category_fresh),
            getString(Res.string.category_ambient),
        )

        // Act
        showContent(SearchResults.Loading, filter = SearchFilter(category = ProductCategory.FROZEN))

        // Assert
        filterControl(chosen).assert(hasRole(Role.RadioButton)).assertIsSelected()
        others.forEach { filterControl(it).assert(hasRole(Role.RadioButton)).assertIsNotSelected() }
    }

    // These chips open a list of choices, with and without a choice.
    @Test
    fun theMenuChipsAreDropdownLists() = runComposeUiTest {
        // Arrange
        val textsByFilter = mapOf(
            SearchFilter() to
                listOf(getString(Res.string.discover_max_price), getString(Res.string.discover_min_shelf_life)),
            SearchFilter(maxPriceCents = 500, minShelfLifeHours = 72) to
                listOf(getString(Res.string.discover_max_price_value, price(500)), minDays(3)),
        )
        var filter by mutableStateOf(SearchFilter())
        setContent {
            DiscoverContent(
                uiState = DiscoverUiState(filter, SearchResults.Loading),
                onFilterChange = {},
                onRetry = {},
                onProductClick = {},
            )
        }

        textsByFilter.forEach { (current, texts) ->
            // Act
            filter = current
            waitForIdle()

            // Assert
            texts.forEach { filterControl(it).assert(hasRole(Role.DropdownList)) }
        }
    }

    @Test
    fun tappingACategoryKeepsTheOtherFilters() = runComposeUiTest {
        // Arrange
        val current = SearchFilter(category = ProductCategory.FRESH, maxPriceCents = 500, minShelfLifeHours = 24)
        val changes = mutableListOf<SearchFilter>()
        showContent(SearchResults.Loading, filter = current, onFilterChange = { changes += it })

        // Act
        filterControl(getString(Res.string.category_frozen)).performClick()
        filterControl(getString(Res.string.category_ambient)).performClick()
        filterControl(getString(Res.string.discover_category_all)).performClick()

        // Assert: the state does not change here, so each tap starts from the same filter.
        val expected = listOf(
            current.copy(category = ProductCategory.FROZEN),
            current.copy(category = ProductCategory.AMBIENT),
            current.copy(category = null),
        )
        assertEquals(expected, changes)
    }

    @Test
    fun choosingAMaximumPriceKeepsTheOtherFilters() = runComposeUiTest {
        // Arrange
        val current = SearchFilter(category = ProductCategory.FRESH, minShelfLifeHours = 24)
        val changes = mutableListOf<SearchFilter>()
        val menu = getString(Res.string.discover_max_price)
        showContent(SearchResults.Loading, filter = current, onFilterChange = { changes += it })

        // Act
        listOf(250L, 500L, 1000L).forEach { chooseInMenu(menu, price(it)) }

        // Assert
        assertEquals(listOf(250L, 500L, 1000L).map { current.copy(maxPriceCents = it) }, changes)
        // Choosing closes the menu.
        onNode(isPopup()).assertDoesNotExist()
    }

    @Test
    fun choosingAMinimumShelfLifeKeepsTheOtherFilters() = runComposeUiTest {
        // Arrange: the menu shows days, the filter counts in hours.
        val current = SearchFilter(category = ProductCategory.FRESH, maxPriceCents = 500)
        val changes = mutableListOf<SearchFilter>()
        val menu = getString(Res.string.discover_min_shelf_life)
        showContent(SearchResults.Loading, filter = current, onFilterChange = { changes += it })

        // Act
        listOf(1, 3, 7).forEach { chooseInMenu(menu, minDays(it)) }

        // Assert
        assertEquals(listOf(24, 72, 168).map { current.copy(minShelfLifeHours = it) }, changes)
        onNode(isPopup()).assertDoesNotExist()
    }

    // Each menu shows its own choice, and "any" takes away only that filter.
    @Test
    fun theMenusShowTheChoiceAndCanClearIt() = runComposeUiTest {
        // Arrange
        val current = SearchFilter(category = ProductCategory.FRESH, maxPriceCents = 500, minShelfLifeHours = 72)
        val changes = mutableListOf<SearchFilter>()
        val any = getString(Res.string.discover_filter_any)
        showContent(SearchResults.Loading, filter = current, onFilterChange = { changes += it })

        // Act
        chooseInMenu(getString(Res.string.discover_max_price_value, price(500)), any)
        chooseInMenu(minDays(3), any)

        // Assert
        assertEquals(listOf(current.copy(maxPriceCents = null), current.copy(minShelfLifeHours = null)), changes)
    }

    // The check mark has no description, so a screen reader depends on the selected property.
    @Test
    fun withoutAFilterOnlyAnyIsSelectedInTheMenu() = runComposeUiTest {
        // Arrange
        showContent(SearchResults.Loading)

        // Act
        filterControl(getString(Res.string.discover_max_price)).performClick()
        waitForIdle()

        // Assert
        assertOnlySelectedPrice(getString(Res.string.discover_filter_any))
    }

    @Test
    fun onlyTheChosenPriceIsSelectedInTheMenu() = runComposeUiTest {
        // Arrange
        showContent(SearchResults.Loading, filter = SearchFilter(maxPriceCents = 500))

        // Act
        filterControl(getString(Res.string.discover_max_price_value, price(500))).performClick()
        waitForIdle()

        // Assert
        assertOnlySelectedPrice(price(500))
    }

    // The menu for the maximum price must be open.
    private suspend fun ComposeUiTest.assertOnlySelectedPrice(expected: String) {
        val items = listOf(getString(Res.string.discover_filter_any), price(250), price(500), price(1000))
        items.forEach { text ->
            val item = onNode(hasText(text) and hasAnyAncestor(isPopup()))
            if (text == expected) item.assertIsSelected() else item.assertIsNotSelected()
        }
    }

    // The acceptance criterion of US-04 from the menu to the list: the real ViewModel, and a repository that filters
    // like the server. The cheese was more expensive than the maximum before its discount: the current price counts.
    @Test
    fun aMaximumPriceLeavesOnlyTheMatchingProducts() = runComposeUiTest {
        // Arrange
        val cheese = foundProduct(id = 1, name = "Goudse kaas", originalPriceCents = 598, currentPriceCents = 419)
        val salmon = foundProduct(id = 2, name = "Zalmfilet", originalPriceCents = 1299, currentPriceCents = 909)
        val repository = FakeSearchRepository(listOf(cheese, salmon))
        showWithViewModel(repository)
        listOf(cheese, salmon).forEach { card(it.name).assertExists() }

        // Act
        chooseInMenu(getString(Res.string.discover_max_price), price(500))

        // Assert
        assertEquals(SearchFilter(maxPriceCents = 500), repository.requested.last())
        card("Goudse kaas").assertExists()
        onNodeWithText("Zalmfilet").assertDoesNotExist()
    }

    private fun ComposeUiTest.showWithViewModel(repository: FakeSearchRepository) {
        val viewModel = DiscoverViewModel(repository, FakeLocationProvider())
        setContent {
            val uiState by viewModel.uiState.collectAsState()
            DiscoverContent(
                uiState = uiState,
                onFilterChange = viewModel::changeFilter,
                onRetry = viewModel::load,
                onProductClick = {},
            )
        }
        viewModel.onShown()
        waitForIdle()
    }
}
