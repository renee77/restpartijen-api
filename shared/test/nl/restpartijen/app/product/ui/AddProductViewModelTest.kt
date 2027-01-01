package nl.restpartijen.app.product.ui

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.LocalDate
import nl.restpartijen.app.core.error.ErrorMessage
import nl.restpartijen.app.core.model.Session
import nl.restpartijen.app.core.network.ApiError
import nl.restpartijen.app.core.network.ApiResult
import nl.restpartijen.app.core.session.MemorySessionStore
import nl.restpartijen.app.product.data.NewProduct
import nl.restpartijen.app.product.data.ProductLookup
import nl.restpartijen.app.product.data.ProductRepository
import nl.restpartijen.app.product.data.SupplierProduct
import nl.restpartijen.app.product.data.SupplierProductDetail
import nl.restpartijen.core.Allergen
import nl.restpartijen.core.ProductCategory
import nl.restpartijen.core.Role
import nl.restpartijen.core.product.MAX_TEXT_LENGTH
import shared.generated.resources.Res
import shared.generated.resources.add_product_barcode_invalid
import shared.generated.resources.add_product_category_required
import shared.generated.resources.add_product_date_passed
import shared.generated.resources.add_product_date_required
import shared.generated.resources.add_product_date_too_far
import shared.generated.resources.add_product_lookup_barcode_invalid
import shared.generated.resources.add_product_lookup_failed
import shared.generated.resources.add_product_lookup_not_found
import shared.generated.resources.add_product_name_required
import shared.generated.resources.add_product_name_too_long
import shared.generated.resources.add_product_not_open
import shared.generated.resources.add_product_price_invalid
import shared.generated.resources.add_product_quantity_invalid
import shared.generated.resources.error_login_required
import shared.generated.resources.error_network
import shared.generated.resources.error_rule_field
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Instant

// The ViewModel test of the form Partij toevoegen (US-01, #158).
@OptIn(ExperimentalCoroutinesApi::class)
class AddProductViewModelTest {
    // Half past midnight in Amsterdam on 29 December, while it is still the 28th in UTC: so a test also sees which time
    // zone decides what today is.
    private val clock = object : Clock {
        override fun now() = Instant.parse("2026-12-28T23:30:00Z")
    }
    private val today = LocalDate(2026, 12, 29)

    private val repository = FakeAddProductRepository()
    private val sessionStore = MemorySessionStore()

    // Lazy, so it is created after setMainDispatcher(): the ViewModel uses its viewModelScope while it is created, for
    // LoginRetry, and that scope takes the main dispatcher of that moment.
    private val viewModel by lazy { AddProductViewModel(repository, sessionStore, clock) }

    @BeforeTest
    fun setMainDispatcher() {
        // Unconfined: a launched coroutine runs straight away, so the state is final after each call.
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @AfterTest
    fun resetMainDispatcher() {
        Dispatchers.resetMain()
    }

    @Test
    fun startsWithAnEmptyForm() {
        assertEquals(AddProductUiState(), viewModel.uiState.value)
    }

    // Every field in one test: a function that forgets the earlier input would show here.
    @Test
    fun keepsEverythingTheSupplierFillsIn() {
        viewModel.setCategory(ProductCategory.FRESH)
        viewModel.setName("Volkorenbrood")
        viewModel.setOriginalPrice("12,50")
        viewModel.setBestBeforeAt(LocalDate(2027, 1, 5))
        viewModel.setQuantity("10")
        viewModel.setBarcode("8712345678906")
        viewModel.setAllergen(Allergen.CEREALS_CONTAINING_GLUTEN, chosen = true)

        assertEquals(
            ProductInput(
                category = ProductCategory.FRESH,
                name = "Volkorenbrood",
                originalPrice = "12,50",
                bestBeforeAt = LocalDate(2027, 1, 5),
                quantity = "10",
                barcode = "8712345678906",
                allergens = setOf(Allergen.CEREALS_CONTAINING_GLUTEN),
            ),
            viewModel.uiState.value.input,
        )
    }

    @Test
    fun removesOnlyTheAllergenThatIsSwitchedOff() {
        viewModel.setAllergen(Allergen.MILK, chosen = true)
        viewModel.setAllergen(Allergen.EGGS, chosen = true)

        viewModel.setAllergen(Allergen.MILK, chosen = false)

        assertEquals(setOf(Allergen.EGGS), viewModel.uiState.value.input.allergens)
    }

    private fun nameError() = viewModel.uiState.value.fieldErrors[ProductField.NAME]

    @Test
    fun asksForANameWhenItIsEmpty() {
        viewModel.place()

        assertEquals(Res.string.add_product_name_required, nameError())
    }

    @Test
    fun asksForANameWhenItHasOnlySpaces() {
        viewModel.setName("   ")
        viewModel.place()

        assertEquals(Res.string.add_product_name_required, nameError())
    }

    @Test
    fun refusesANameThatIsOneCharacterTooLong() {
        viewModel.setName("a".repeat(MAX_TEXT_LENGTH + 1))
        viewModel.place()

        assertEquals(Res.string.add_product_name_too_long, nameError())
    }

    @Test
    fun acceptsTheLongestName() {
        viewModel.setName("a".repeat(MAX_TEXT_LENGTH))
        viewModel.place()

        assertNull(nameError())
    }

    // The check waits for the button (decision Eva, 29 Dec): a message while typing comes too early.
    @Test
    fun showsNoMessageBeforePlacing() {
        viewModel.setName("   ")

        assertNull(nameError())
    }

    @Test
    fun removesTheMessageOnceTheNameChanges() {
        viewModel.place()
        assertNotNull(nameError())

        viewModel.setName("V")

        assertNull(nameError())
    }

    // The text field sends its text again when the screen is rebuilt, such as after a rotation.
    @Test
    fun keepsTheMessageWhenTheFieldSendsTheSameNameAgain() {
        viewModel.place()

        viewModel.setName("")

        assertEquals(Res.string.add_product_name_required, nameError())
    }

    @Test
    fun keepsTheMessageOfTheNameWhenAnotherFieldChanges() {
        viewModel.place()

        viewModel.setQuantity("10")

        assertEquals(Res.string.add_product_name_required, nameError())
    }

    private fun quantityError() = viewModel.uiState.value.fieldErrors[ProductField.QUANTITY]

    @Test
    fun refusesAQuantityThatIsNotAWholeNumberOfAtLeastOne() {
        for (quantity in listOf("", "abc", "1,5", "0", "-1")) {
            viewModel.setQuantity(quantity)
            viewModel.place()

            assertEquals(Res.string.add_product_quantity_invalid, quantityError(), "quantity \"$quantity\"")
        }
    }

    @Test
    fun acceptsAQuantityOfOne() {
        viewModel.setQuantity("1")
        viewModel.place()

        assertNull(quantityError())
    }

    @Test
    fun removesTheMessageOnceTheQuantityChanges() {
        viewModel.place()
        assertNotNull(quantityError())

        viewModel.setQuantity("1")

        assertNull(quantityError())
    }

    // Every wrong field gets its message in one go, so the supplier does not find them one by one.
    @Test
    fun showsTheMessagesOfAllWrongFieldsAtOnce() {
        viewModel.place()

        // Not the barcode: a product without one is fine.
        assertEquals(
            setOf(
                ProductField.CATEGORY,
                ProductField.NAME,
                ProductField.ORIGINAL_PRICE,
                ProductField.BEST_BEFORE_AT,
                ProductField.QUANTITY,
            ),
            viewModel.uiState.value.fieldErrors.keys,
        )
    }

    private fun priceError() = viewModel.uiState.value.fieldErrors[ProductField.ORIGINAL_PRICE]

    // "1.250" can mean 1250 euros or 1.25, so the app does not guess (decision Eva, 29 Dec).
    @Test
    fun refusesAPriceThatIsNotAnAmount() {
        for (price in listOf("", "abc", "-5", "12,505", "1.250")) {
            viewModel.setOriginalPrice(price)
            viewModel.place()

            assertEquals(Res.string.add_product_price_invalid, priceError(), "price \"$price\"")
        }
    }

    @Test
    fun acceptsAPriceWithACommaOrADot() {
        for (price in listOf("0", "12", "12,5", "12,50", "12.50")) {
            viewModel.setOriginalPrice(price)
            viewModel.place()

            assertNull(priceError(), "price \"$price\"")
        }
    }

    @Test
    fun removesTheMessageOnceThePriceChanges() {
        viewModel.place()
        assertNotNull(priceError())

        viewModel.setOriginalPrice("12,50")

        assertNull(priceError())
    }

    // Only prices that the check allows. "0,29" is the hard one: 0.29 * 100 is 28.999999999999996, so cutting off the
    // decimals would make it 28 cents.
    @Test
    fun turnsThePriceIntoCents() {
        val centsPerPrice = mapOf(
            "0" to 0L,
            "12" to 1200L,
            "12,5" to 1250L,
            "12,50" to 1250L,
            "12.50" to 1250L,
            "0,29" to 29L,
        )

        for ((price, cents) in centsPerPrice) {
            assertEquals(cents, priceToCents(price), "price \"$price\"")
        }
    }

    private fun dateError() = viewModel.uiState.value.fieldErrors[ProductField.BEST_BEFORE_AT]

    @Test
    fun asksForADateWhenNoneIsChosen() {
        viewModel.place()

        assertEquals(Res.string.add_product_date_required, dateError())
    }

    @Test
    fun refusesADateThatHasPassed() {
        viewModel.setBestBeforeAt(LocalDate(2026, 12, 28))
        viewModel.place()

        assertEquals(Res.string.add_product_date_passed, dateError())
    }

    // A product is good for the whole day on its label, on the server too (toBestBeforeAt).
    @Test
    fun acceptsToday() {
        viewModel.setBestBeforeAt(today)
        viewModel.place()

        assertNull(dateError())
    }

    @Test
    fun removesTheMessageOnceTheDateChanges() {
        viewModel.place()
        assertNotNull(dateError())

        viewModel.setBestBeforeAt(today)

        assertNull(dateError())
    }

    private fun barcodeError() = viewModel.uiState.value.fieldErrors[ProductField.BARCODE]

    @Test
    fun refusesABarcodeThatIsNotSevenToFourteenDigits() {
        for (barcode in listOf("123456", "123456789012345", "12345ab")) {
            viewModel.setBarcode(barcode)
            viewModel.place()

            assertEquals(Res.string.add_product_barcode_invalid, barcodeError(), "barcode \"$barcode\"")
        }
    }

    // Empty is right too: bread from a bakery has no barcode.
    @Test
    fun acceptsNoBarcodeAndTheShortestAndLongestOne() {
        for (barcode in listOf("", "1234567", "12345678901234")) {
            viewModel.setBarcode(barcode)
            viewModel.place()

            assertNull(barcodeError(), "barcode \"$barcode\"")
        }
    }

    @Test
    fun removesTheMessageOnceTheBarcodeChanges() {
        viewModel.setBarcode("123")
        viewModel.place()
        assertNotNull(barcodeError())

        viewModel.setBarcode("1234")

        assertNull(barcodeError())
    }

    private fun categoryError() = viewModel.uiState.value.fieldErrors[ProductField.CATEGORY]

    @Test
    fun asksForAProductKindWhenNoneIsChosen() {
        viewModel.place()

        assertEquals(Res.string.add_product_category_required, categoryError())
    }

    @Test
    fun removesTheMessageOnceAProductKindIsChosen() {
        viewModel.place()
        assertNotNull(categoryError())

        viewModel.setCategory(ProductCategory.FRESH)

        assertNull(categoryError())
    }

    @Test
    fun showsNoMessagesWhenEveryFieldIsRight() {
        viewModel.setCategory(ProductCategory.FRESH)
        viewModel.setName("Volkorenbrood")
        viewModel.setOriginalPrice("12,50")
        viewModel.setBestBeforeAt(today)
        viewModel.setQuantity("10")
        viewModel.place()

        assertEquals(emptyMap(), viewModel.uiState.value.fieldErrors)
    }

    private fun found(name: String?, vararg allergens: Allergen) =
        ApiResult.Success(ProductLookup(name, allergens.toSet(), manualEntryRequired = false))

    // The name of the API wins: the supplier asked for it with the button (decision Eva, 31 Dec).
    @Test
    fun fillsInTheNameAndTheAllergensThatWereFound() {
        repository.answer = found(name = "Pindakaas", Allergen.PEANUTS)
        viewModel.setName("pinda")
        viewModel.setBarcode("8712345678906")

        viewModel.lookUp()

        assertEquals(listOf("8712345678906"), repository.lookedUp)
        assertEquals("Pindakaas", viewModel.uiState.value.input.name)
        assertEquals(setOf(Allergen.PEANUTS), viewModel.uiState.value.input.allergens)
    }

    // An allergen never disappears without the supplier seeing it (decision Eva, 31 Dec).
    @Test
    fun keepsTheAllergensThatWereAlreadyChosen() {
        repository.answer = found(name = "Pindakaas", Allergen.PEANUTS)
        viewModel.setAllergen(Allergen.MILK, chosen = true)
        viewModel.setBarcode("8712345678906")

        viewModel.lookUp()

        assertEquals(setOf(Allergen.MILK, Allergen.PEANUTS), viewModel.uiState.value.input.allergens)
    }

    @Test
    fun keepsTheTypedNameWhenTheProductHasNone() {
        repository.answer = found(name = null, Allergen.PEANUTS)
        viewModel.setName("Pindakaas")
        viewModel.setBarcode("8712345678906")

        viewModel.lookUp()

        assertEquals("Pindakaas", viewModel.uiState.value.input.name)
        assertEquals(setOf(Allergen.PEANUTS), viewModel.uiState.value.input.allergens)
    }

    // The message was about the old name, as when the supplier types a new one.
    @Test
    fun removesTheMessageOfTheNameOnceItIsFound() {
        viewModel.place()
        assertNotNull(nameError())
        repository.answer = found(name = "Pindakaas")
        viewModel.setBarcode("8712345678906")

        viewModel.lookUp()

        assertNull(nameError())
    }

    // Nothing goes to the server: the barcode becomes part of the URL (FTD §10). Empty is wrong here too, unlike when
    // placing: there is nothing to look up (decision Eva, 31 Dec).
    @Test
    fun doesNotLookUpABarcodeThatIsNotSevenToFourteenDigits() {
        for (barcode in listOf("", "123456", "123456789012345", "12345ab")) {
            viewModel.setBarcode(barcode)
            viewModel.lookUp()

            assertEquals(Res.string.add_product_lookup_barcode_invalid, barcodeError(), "barcode \"$barcode\"")
        }
        assertEquals(emptyList(), repository.lookedUp)
    }

    @Test
    fun keepsTheMessagesOfOtherFieldsWhenTheBarcodeIsWrong() {
        viewModel.place()
        viewModel.lookUp()

        assertNotNull(nameError())
        assertNotNull(barcodeError())
    }

    private fun lookUpWith(answer: ApiResult<ProductLookup>) {
        repository.answer = answer
        viewModel.setBarcode("8712345678906")
        viewModel.lookUp()
    }

    @Test
    fun showsNoMessageWhenTheProductIsFound() {
        lookUpWith(found(name = "Pindakaas"))

        assertNull(barcodeError())
    }

    // The allergens are filled in all the same (see keepsTheTypedNameWhenTheProductHasNone).
    @Test
    fun saysThatNoNameWasFoundForAProductWithoutOne() {
        lookUpWith(found(name = null, Allergen.PEANUTS))

        assertEquals(Res.string.add_product_lookup_not_found, barcodeError())
    }

    @Test
    fun saysThatNoNameWasFoundForAnUnknownBarcode() {
        lookUpWith(ApiResult.Failure(ApiError.Http(404, "No product found for this barcode")))

        assertEquals(Res.string.add_product_lookup_not_found, barcodeError())
    }

    // The API answers 200 here, so this is a Success for the app: Open Food Facts gave no answer, or a limit is
    // reached.
    @Test
    fun saysThatTheLookupFailedWhenOpenFoodFactsGaveNoAnswer() {
        lookUpWith(ApiResult.Success(ProductLookup(name = null, allergens = emptySet(), manualEntryRequired = true)))

        assertEquals(Res.string.add_product_lookup_failed, barcodeError())
    }

    @Test
    fun saysThatTheLookupFailedWithoutAConnectionOrWithAServerError() {
        for (error in listOf(ApiError.Network, ApiError.Http(500, "Internal error"))) {
            lookUpWith(ApiResult.Failure(error))

            assertEquals(Res.string.add_product_lookup_failed, barcodeError(), "$error")
        }
    }

    // The name is still empty, so its message is still right.
    @Test
    fun keepsTheMessageOfTheNameWhenNoNameIsFound() {
        viewModel.place()

        lookUpWith(found(name = null))

        assertNotNull(nameError())
    }

    @Test
    fun isLookingUpUntilTheAnswerIsThere() {
        val gate = CompletableDeferred<Unit>()
        repository.gate = gate

        lookUpWith(found(name = "Pindakaas"))
        assertTrue(viewModel.uiState.value.lookingUp)

        gate.complete(Unit)
        assertFalse(viewModel.uiState.value.lookingUp)
    }

    @Test
    fun isNoLongerLookingUpAfterAFailure() {
        lookUpWith(ApiResult.Failure(ApiError.Network))

        assertFalse(viewModel.uiState.value.lookingUp)
    }

    // Otherwise the message of the last time would stand next to the sign that the app is looking.
    @Test
    fun removesTheOldMessageWhenLookingUpAgain() {
        lookUpWith(ApiResult.Failure(ApiError.Network))
        repository.gate = CompletableDeferred()

        viewModel.lookUp()

        assertNull(barcodeError())
    }

    private val filledIn = ProductInput(
        category = ProductCategory.FRESH,
        name = "Volkorenbrood",
        originalPrice = "12,50",
        bestBeforeAt = today,
        quantity = "10",
        barcode = "8712345678906",
        allergens = setOf(Allergen.CEREALS_CONTAINING_GLUTEN),
    )

    @Test
    fun turnsTheInputIntoANewProduct() {
        assertEquals(
            NewProduct(
                category = ProductCategory.FRESH,
                name = "Volkorenbrood",
                originalPriceCents = 1250,
                bestBeforeAt = today,
                quantity = 10,
                barcode = "8712345678906",
                allergens = setOf(Allergen.CEREALS_CONTAINING_GLUTEN),
            ),
            filledIn.toNewProduct(),
        )
    }

    // The API refuses an empty barcode; a product without one has null.
    @Test
    fun hasNoBarcodeWhenTheFieldIsEmpty() {
        assertNull(filledIn.copy(barcode = "").toNewProduct().barcode)
    }

    @Test
    fun doesNotSendAFormWithAWrongField() {
        viewModel.place()

        assertEquals(emptyList(), repository.placed)
    }

    @Test
    fun placesTheProductWhenEveryFieldIsRight() {
        fillInTheForm()
        viewModel.place()

        assertEquals(listOf(filledIn.toNewProduct()), repository.placed)
        assertTrue(viewModel.uiState.value.placed)
    }

    // The button is off meanwhile, so the product is not placed twice.
    @Test
    fun isSendingUntilTheAnswerIsThere() {
        val gate = CompletableDeferred<Unit>()
        repository.gate = gate
        fillInTheForm()

        viewModel.place()
        assertTrue(viewModel.uiState.value.sending)

        gate.complete(Unit)
        assertFalse(viewModel.uiState.value.sending)
    }

    // The supplier can try again without typing everything again.
    @Test
    fun showsTheErrorAndKeepsTheFormWhenPlacingFails() {
        repository.placeAnswer = ApiResult.Failure(ApiError.Network)
        fillInTheForm()

        viewModel.place()

        assertEquals(ErrorMessage(Res.string.error_network), viewModel.uiState.value.error)
        assertEquals(filledIn, viewModel.uiState.value.input)
        assertFalse(viewModel.uiState.value.sending)
        assertFalse(viewModel.uiState.value.placed)
    }

    @Test
    fun removesTheOldErrorWhenPlacingAgain() {
        repository.placeAnswer = ApiResult.Failure(ApiError.Network)
        fillInTheForm()
        viewModel.place()

        repository.placeAnswer = ApiResult.Success(Unit)
        viewModel.place()

        assertNull(viewModel.uiState.value.error)
    }

    @Test
    fun placesTheProductOnceAfterTwoTaps() {
        repository.gate = CompletableDeferred()
        fillInTheForm()

        viewModel.place()
        viewModel.place()

        assertEquals(1, repository.placed.size)
    }

    @Test
    fun asksForTheLoginAndPlacesTheProductAfterIt() = runTest {
        logInAsSupplier()
        repository.expireTheTokenOnPlace()
        fillInTheForm()

        viewModel.place()
        assertTrue(viewModel.loginRequired.value)

        viewModel.loginHandled()
        repository.placeNormally()
        logInAsSupplier()

        assertEquals(listOf(filledIn.toNewProduct(), filledIn.toNewProduct()), repository.placed)
        assertTrue(viewModel.uiState.value.placed)
    }

    // The supplier goes back instead of logging in.
    @Test
    fun keepsTheFormWhenComingBackWithoutALogin() = runTest {
        logInAsSupplier()
        repository.expireTheTokenOnPlace()
        fillInTheForm()
        viewModel.place()
        viewModel.loginHandled()

        viewModel.onShown()

        assertEquals(ErrorMessage(Res.string.error_login_required), viewModel.uiState.value.error)
        assertEquals(filledIn, viewModel.uiState.value.input)
        assertFalse(viewModel.uiState.value.sending)
    }

    // The session stays, so LoginRetry tries once more by itself. A second 401 shows the message.
    @Test
    fun showsTheLoginTextAfterASecond401() = runTest {
        logInAsSupplier()
        repository.placeAnswer = ApiResult.Failure(ApiError.Http(401, "Token refused"))
        fillInTheForm()

        viewModel.place()

        assertEquals(2, repository.placed.size)
        assertEquals(ErrorMessage(Res.string.error_login_required), viewModel.uiState.value.error)
        assertFalse(viewModel.uiState.value.sending)
    }

    @Test
    fun asksForTheLoginAndLooksUpTheBarcodeAfterIt() = runTest {
        logInAsSupplier()
        repository.expireTheTokenOnLookup()
        viewModel.setBarcode("8712345678906")

        viewModel.lookUp()
        assertTrue(viewModel.loginRequired.value)

        viewModel.loginHandled()
        repository.lookUpNormally(found(name = "Pindakaas"))
        logInAsSupplier()

        assertEquals("Pindakaas", viewModel.uiState.value.input.name)
        assertFalse(viewModel.uiState.value.lookingUp)
    }

    // The message is at the barcode, because that is what the supplier was doing.
    @Test
    fun saysAtTheBarcodeThatALoginIsNeededWhenComingBackWithoutOne() = runTest {
        logInAsSupplier()
        repository.expireTheTokenOnLookup()
        viewModel.setBarcode("8712345678906")
        viewModel.lookUp()
        viewModel.loginHandled()

        viewModel.onShown()

        assertEquals(Res.string.error_login_required, barcodeError())
        assertNull(viewModel.uiState.value.error)
        assertFalse(viewModel.uiState.value.lookingUp)
    }

    // LoginRetry remembers one action, so the form does one thing at a time.
    @Test
    fun doesNotPlaceOrLookUpAgainWhileLookingUp() {
        repository.gate = CompletableDeferred()
        fillInTheForm()

        viewModel.lookUp()
        viewModel.lookUp()
        viewModel.place()

        assertEquals(1, repository.lookedUp.size)
        assertEquals(emptyList(), repository.placed)
    }

    @Test
    fun doesNotLookUpWhilePlacing() {
        repository.gate = CompletableDeferred()
        fillInTheForm()

        viewModel.place()
        viewModel.lookUp()

        assertEquals(emptyList(), repository.lookedUp)
    }

    private fun placeWith(error: ApiError) {
        repository.placeAnswer = ApiResult.Failure(error)
        fillInTheForm()
        viewModel.place()
    }

    @Test
    fun saysAtTheDateThatItIsTooFarAway() {
        placeWith(ApiError.Http(422, "Too far away", field = "bestBeforeAt"))

        assertEquals(Res.string.add_product_date_too_far, dateError())
        assertNull(viewModel.uiState.value.error)
        assertFalse(viewModel.uiState.value.sending)
    }

    // The field stays in the message, so the screen knows when to offer the opening hours.
    @Test
    fun saysThatTheSupplierIsNotOpenBeforeTheDate() {
        placeWith(ApiError.Http(422, "Not open", field = "openingHours"))

        assertEquals(
            ErrorMessage(Res.string.add_product_not_open, field = "openingHours"),
            viewModel.uiState.value.error,
        )
        assertEquals(emptyMap(), viewModel.uiState.value.fieldErrors)
    }

    // The app checks the quantity itself, so this only happens when the app and the server disagree.
    @Test
    fun showsAnotherRefusedFieldAtThatField() {
        placeWith(ApiError.Http(422, "Refused", field = "quantity"))

        assertEquals(Res.string.error_rule_field, quantityError())
        assertNull(viewModel.uiState.value.error)
    }

    private suspend fun logInAsSupplier() = sessionStore.save(Session("test-token", Role.SUPPLIER, supplierId = 7))

    // The plugin clears the session before the 401 reaches the ViewModel (A-30).
    private fun FakeAddProductRepository.expireTheTokenOnPlace() {
        placeAnswer = ApiResult.Failure(ApiError.Http(401, "Token expired"))
        beforePlaceAnswer = { sessionStore.clear() }
    }

    private fun FakeAddProductRepository.placeNormally() {
        placeAnswer = ApiResult.Success(Unit)
        beforePlaceAnswer = {}
    }

    private fun FakeAddProductRepository.expireTheTokenOnLookup() {
        answer = ApiResult.Failure(ApiError.Http(401, "Token expired"))
        beforeLookupAnswer = { sessionStore.clear() }
    }

    private fun FakeAddProductRepository.lookUpNormally(lookup: ApiResult<ProductLookup>) {
        answer = lookup
        beforeLookupAnswer = {}
    }

    private fun fillInTheForm() {
        viewModel.setCategory(ProductCategory.FRESH)
        viewModel.setName(filledIn.name)
        viewModel.setOriginalPrice(filledIn.originalPrice)
        viewModel.setBestBeforeAt(today)
        viewModel.setQuantity(filledIn.quantity)
        viewModel.setBarcode(filledIn.barcode)
        for (allergen in filledIn.allergens) viewModel.setAllergen(allergen, chosen = true)
    }
}

/**
 * Gives [answer] to every lookup and [placeAnswer] to every product that is placed, and remembers what was asked. With
 * a [gate] the answer waits until the test completes it. The form uses nothing else of the repository.
 */
private class FakeAddProductRepository : ProductRepository {
    var answer: ApiResult<ProductLookup> =
        ApiResult.Success(ProductLookup(name = null, allergens = emptySet(), manualEntryRequired = true))
    var gate: CompletableDeferred<Unit>? = null
    val lookedUp = mutableListOf<String>()
    var placeAnswer: ApiResult<Unit> = ApiResult.Success(Unit)
    val placed = mutableListOf<NewProduct>()

    // Run just before the answer, such as clearing the session the way the plugin does on a 401 (A-30).
    var beforeLookupAnswer: suspend () -> Unit = {}
    var beforePlaceAnswer: suspend () -> Unit = {}

    override suspend fun lookup(barcode: String): ApiResult<ProductLookup> {
        lookedUp += barcode
        gate?.await()
        beforeLookupAnswer()
        return answer
    }

    override suspend fun addProduct(product: NewProduct): ApiResult<Unit> {
        placed += product
        gate?.await()
        beforePlaceAnswer()
        return placeAnswer
    }

    override fun getSupplierProductsStream(supplierId: Long): Flow<List<SupplierProduct>> =
        error("Not used in this test")

    override suspend fun refreshSupplierProducts(supplierId: Long): ApiResult<Unit> = error("Not used in this test")

    override suspend fun getProduct(productId: Long): ApiResult<SupplierProductDetail> = error("Not used in this test")

    override suspend fun deleteProduct(productId: Long): ApiResult<Unit> = error("Not used in this test")
}
