package nl.restpartijen.app.product.ui

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalTime
import nl.restpartijen.app.core.error.ErrorMessage
import nl.restpartijen.app.core.error.assertErrorMessage
import nl.restpartijen.app.core.model.Session
import nl.restpartijen.app.core.network.ApiError
import nl.restpartijen.app.core.network.ApiResult
import nl.restpartijen.app.core.session.MemorySessionStore
import nl.restpartijen.app.product.data.OpeningHours
import nl.restpartijen.app.product.data.OpeningHoursRepository
import nl.restpartijen.core.Role
import shared.generated.resources.Res
import shared.generated.resources.error_forbidden
import shared.generated.resources.error_login_required
import shared.generated.resources.error_network
import shared.generated.resources.error_not_found
import shared.generated.resources.error_rule_field
import shared.generated.resources.opening_hours_closes_too_early
import shared.generated.resources.opening_hours_no_open_day
import shared.generated.resources.opening_hours_other_account
import shared.generated.resources.opening_hours_wrong_times
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

// The ViewModel test of the form Openingstijden (US-10, #162): the ViewModel with a fake repository and a session in
// memory, so the test only checks what the ViewModel adds: whose week it asks for, and what the form shows for each
// answer. Which text belongs to which status is tested in core/error.
@OptIn(ExperimentalCoroutinesApi::class)
class OpeningHoursViewModelTest {
    private val sessionStore = MemorySessionStore()

    // Monday differs from the default times of a closed day (8:00 to 18:00), so a test sees which of the two it gets.
    private val monday = OpeningHours(DayOfWeek.MONDAY, opensAt = LocalTime(9, 0), closesAt = LocalTime(17, 0))

    @BeforeTest
    fun setMainDispatcher() {
        // Unconfined: a launched coroutine runs straight away, so the state is final after each call.
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @AfterTest
    fun resetMainDispatcher() {
        Dispatchers.resetMain()
    }

    // A logged-in supplier with id 7 (K-A4: the ViewModel reads the supplierId from the session).
    private suspend fun logInAsSupplier() = sessionStore.save(Session("test-token", Role.SUPPLIER, supplierId = 7))

    // The plugin clears the session before the 401 reaches the ViewModel (A-30).
    private fun FakeOpeningHoursRepository.expireTheTokenOnSave() {
        saveResult = ApiResult.Failure(ApiError.Http(401, "Token expired"))
        beforeSaveAnswer = { sessionStore.clear() }
    }

    private fun FakeOpeningHoursRepository.saveNormally() {
        saveResult = ApiResult.Success(Unit)
        beforeSaveAnswer = {}
    }

    // uiState only starts with a collector, as on the screen; an empty one in backgroundScope stands in for the screen
    // and stops when the test ends ("Testing Kotlin flows on Android", Android Developers).
    private fun TestScope.viewModelFor(repository: OpeningHoursRepository): OpeningHoursViewModel {
        val viewModel = OpeningHoursViewModel(repository, sessionStore)
        watch(viewModel)
        return viewModel
    }

    // Cancel the job to let the screen disappear, such as under the login screen.
    private fun TestScope.watch(viewModel: OpeningHoursViewModel): Job =
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }

    // Fetching failed: only the message is left, without a form under it.
    private fun assertLoadFailed(expected: ErrorMessage, canRetry: Boolean, actual: OpeningHoursUiState) {
        assertErrorMessage(expected, assertNotNull(actual.error))
        assertEquals(canRetry, actual.canRetry)
        assertEquals(emptyList(), actual.days)
        assertFalse(actual.loading)
    }

    // No work in init ("State production", Android Developers): nothing is fetched until the screen watches.
    @Test
    fun doesNotLoadBeforeTheScreenWatches() = runTest {
        logInAsSupplier()
        val repository = FakeOpeningHoursRepository(ApiResult.Success(listOf(monday)))

        val viewModel = OpeningHoursViewModel(repository, sessionStore)

        assertEquals(emptyList(), repository.requested)
        assertTrue(viewModel.uiState.value.loading)
    }

    // K-A4: the week is the one of the supplier in the session, not a fixed or passed-in id.
    @Test
    fun asksForTheWeekOfTheLoggedInSupplier() = runTest {
        logInAsSupplier()
        val repository = FakeOpeningHoursRepository(ApiResult.Success(listOf(monday)))

        viewModelFor(repository)

        assertEquals(listOf(7L), repository.requested)
    }

    // The API gives only the open days; the form always has a row for all seven, from Monday to Sunday.
    @Test
    fun showsSevenDaysWithTheStoredTimesFilledIn() = runTest {
        logInAsSupplier()

        val viewModel = viewModelFor(FakeOpeningHoursRepository(ApiResult.Success(listOf(monday))))

        val days = viewModel.uiState.value.days
        assertEquals(DayOfWeek.entries, days.map { it.day })
        assertEquals(
            DayInput(DayOfWeek.MONDAY, open = true, opensAt = LocalTime(9, 0), closesAt = LocalTime(17, 0)),
            days.first(),
        )
        // Not in the answer, so closed; 8:00 to 18:00 waits behind the switch (decision Eva, 25 Dec).
        assertEquals(
            DayInput(DayOfWeek.TUESDAY, open = false, opensAt = LocalTime(8, 0), closesAt = LocalTime(18, 0)),
            days[1],
        )
    }

    @Test
    fun showsLoadingUntilTheWeekIsThere() = runTest {
        logInAsSupplier()
        val repository = FakeOpeningHoursRepository(ApiResult.Success(listOf(monday))).apply { hold() }

        val viewModel = viewModelFor(repository)
        assertTrue(viewModel.uiState.value.loading)

        repository.release()
        assertFalse(viewModel.uiState.value.loading)
    }

    @Test
    fun offersRetryWhenThereIsNoNetwork() = runTest {
        logInAsSupplier()

        val viewModel = viewModelFor(FakeOpeningHoursRepository(ApiResult.Failure(ApiError.Network)))

        assertLoadFailed(ErrorMessage(Res.string.error_network), canRetry = true, actual = viewModel.uiState.value)
    }

    // Fetching again gives the same 404, so no "Opnieuw" (canRetry, FTD §11.2).
    @Test
    fun offersNoRetryForAnUnknownSupplier() = runTest {
        logInAsSupplier()
        val repository = FakeOpeningHoursRepository(ApiResult.Failure(ApiError.Http(404, "Supplier not found")))

        val viewModel = viewModelFor(repository)

        assertLoadFailed(ErrorMessage(Res.string.error_not_found), canRetry = false, actual = viewModel.uiState.value)
    }

    @Test
    fun showsTheWeekAfterARetry() = runTest {
        logInAsSupplier()
        val repository = FakeOpeningHoursRepository(ApiResult.Failure(ApiError.Network))
        val viewModel = viewModelFor(repository)

        repository.result = ApiResult.Success(listOf(monday))
        repository.hold()
        viewModel.load()
        // The old message is gone as soon as the retry starts, not only once the answer is there.
        assertTrue(viewModel.uiState.value.loading)
        assertNull(viewModel.uiState.value.error)

        repository.release()
        assertEquals(DayOfWeek.entries, viewModel.uiState.value.days.map { it.day })
        assertNull(viewModel.uiState.value.error)
        assertFalse(viewModel.uiState.value.canRetry)
    }

    // An admin has a session without a supplierId, so there is no week to ask for; logging in again does not help.
    @Test
    fun asksNothingForAnAdmin() = runTest {
        sessionStore.save(Session("test-token", Role.ADMIN, supplierId = null))
        val repository = FakeOpeningHoursRepository(ApiResult.Success(listOf(monday)))

        val viewModel = viewModelFor(repository)

        assertEquals(emptyList(), repository.requested)
        assertLoadFailed(ErrorMessage(Res.string.error_forbidden), canRetry = false, actual = viewModel.uiState.value)
    }

    // The other six rows stay as they were: the form only replaces the row that changed.
    @Test
    fun opensOnlyTheChosenDay() = runTest {
        logInAsSupplier()
        val viewModel = viewModelFor(FakeOpeningHoursRepository(ApiResult.Success(listOf(monday))))
        val before = viewModel.uiState.value.days

        viewModel.setOpen(DayOfWeek.TUESDAY, open = true)

        val after = viewModel.uiState.value.days
        assertEquals(DayInput(DayOfWeek.TUESDAY, open = true), after[1])
        assertEquals(before.filter { it.day != DayOfWeek.TUESDAY }, after.filter { it.day != DayOfWeek.TUESDAY })
    }

    // Switching a day off by accident does not cost the supplier the times.
    @Test
    fun keepsTheTimesOfADaySwitchedOffAndOn() = runTest {
        logInAsSupplier()
        val viewModel = viewModelFor(FakeOpeningHoursRepository(ApiResult.Success(listOf(monday))))
        val before = viewModel.uiState.value.days

        viewModel.setOpen(DayOfWeek.MONDAY, open = false)
        assertFalse(viewModel.uiState.value.days.first().open)

        viewModel.setOpen(DayOfWeek.MONDAY, open = true)
        assertEquals(before, viewModel.uiState.value.days)
    }

    @Test
    fun changesOnlyTheOpeningTimeOfTheChosenDay() = runTest {
        logInAsSupplier()
        val viewModel = viewModelFor(FakeOpeningHoursRepository(ApiResult.Success(listOf(monday))))
        val before = viewModel.uiState.value

        viewModel.setOpensAt(DayOfWeek.MONDAY, LocalTime(10, 0))

        // The whole state, so it also shows when a change brings back the loading indicator.
        val changedMonday = before.days.first().copy(opensAt = LocalTime(10, 0))
        assertEquals(before.copy(days = listOf(changedMonday) + before.days.drop(1)), viewModel.uiState.value)
    }

    @Test
    fun changesOnlyTheClosingTimeOfTheChosenDay() = runTest {
        logInAsSupplier()
        val viewModel = viewModelFor(FakeOpeningHoursRepository(ApiResult.Success(listOf(monday))))
        val before = viewModel.uiState.value.days

        viewModel.setClosesAt(DayOfWeek.MONDAY, LocalTime(21, 0))

        val after = viewModel.uiState.value.days
        assertEquals(before.first().copy(closesAt = LocalTime(21, 0)), after.first())
        assertEquals(before.drop(1), after.drop(1))
    }

    // The server refuses this week too, but only its message names the day, and the app never shows that message.
    @Test
    fun showsAMessageAtADayThatClosesBeforeItOpens() = runTest {
        logInAsSupplier()
        val repository = FakeOpeningHoursRepository(ApiResult.Success(listOf(monday)))
        val viewModel = viewModelFor(repository)
        viewModel.setOpensAt(DayOfWeek.MONDAY, LocalTime(18, 0))
        viewModel.setClosesAt(DayOfWeek.MONDAY, LocalTime(9, 0))

        viewModel.save()

        assertEquals(Res.string.opening_hours_closes_too_early, viewModel.uiState.value.days.first().error)
        assertEquals(emptyList(), repository.saved)
    }

    // Equal is not after: such a day is open for zero minutes.
    @Test
    fun showsAMessageAtADayThatClosesWhenItOpens() = runTest {
        logInAsSupplier()
        val repository = FakeOpeningHoursRepository(ApiResult.Success(listOf(monday)))
        val viewModel = viewModelFor(repository)
        viewModel.setClosesAt(DayOfWeek.MONDAY, monday.opensAt)

        viewModel.save()

        assertEquals(Res.string.opening_hours_closes_too_early, viewModel.uiState.value.days.first().error)
        assertEquals(emptyList(), repository.saved)
    }

    // One minute is enough: only equal or earlier is wrong, also within the same hour.
    @Test
    fun savesADayThatClosesOneMinuteAfterItOpens() = runTest {
        logInAsSupplier()
        val repository = FakeOpeningHoursRepository(ApiResult.Success(listOf(monday)))
        val viewModel = viewModelFor(repository)
        viewModel.setClosesAt(DayOfWeek.MONDAY, LocalTime(9, 1))

        viewModel.save()

        assertEquals(listOf(listOf(monday.copy(closesAt = LocalTime(9, 1)))), repository.saved)
    }

    // The message at the day can be out of view, so the one at the save button says that something is wrong.
    @Test
    fun showsAMessageAboutTheWeekWhenADayIsWrong() = runTest {
        logInAsSupplier()
        val viewModel = viewModelFor(FakeOpeningHoursRepository(ApiResult.Success(listOf(monday))))
        viewModel.setClosesAt(DayOfWeek.MONDAY, monday.opensAt)

        viewModel.save()

        val error = assertNotNull(viewModel.uiState.value.error)
        assertErrorMessage(ErrorMessage(Res.string.opening_hours_wrong_times), error)
    }

    // The times of a closed day do not go to the server, so they cannot be wrong.
    @Test
    fun ignoresTheTimesOfAClosedDay() = runTest {
        logInAsSupplier()
        val viewModel = viewModelFor(FakeOpeningHoursRepository(ApiResult.Success(listOf(monday))))
        viewModel.setOpensAt(DayOfWeek.TUESDAY, LocalTime(18, 0))
        viewModel.setClosesAt(DayOfWeek.TUESDAY, LocalTime(9, 0))

        viewModel.save()

        assertNull(viewModel.uiState.value.days[1].error)
    }

    // An empty week gives a 422 on the server; here the message is about the week, because no single day is wrong.
    @Test
    fun showsAMessageWhenNoDayIsOpen() = runTest {
        logInAsSupplier()
        val repository = FakeOpeningHoursRepository(ApiResult.Success(listOf(monday)))
        val viewModel = viewModelFor(repository)
        viewModel.setOpen(DayOfWeek.MONDAY, open = false)
        val before = viewModel.uiState.value

        viewModel.save()

        val error = assertNotNull(viewModel.uiState.value.error)
        assertErrorMessage(ErrorMessage(Res.string.opening_hours_no_open_day), error)
        assertEquals(before, viewModel.uiState.value.copy(error = null))
        assertEquals(emptyList(), repository.saved)
    }

    // The message was about the old times, so it does not stay next to the new ones.
    @Test
    fun removesTheMessageOfADayOnceThatDayChanges() = runTest {
        logInAsSupplier()
        val viewModel = viewModelFor(FakeOpeningHoursRepository(ApiResult.Success(listOf(monday))))
        viewModel.setClosesAt(DayOfWeek.MONDAY, monday.opensAt)
        viewModel.save()
        assertNotNull(viewModel.uiState.value.days.first().error)

        viewModel.setClosesAt(DayOfWeek.MONDAY, monday.closesAt)

        assertNull(viewModel.uiState.value.days.first().error)
    }

    @Test
    fun removesTheMessageAboutTheWeekOnceADayOpens() = runTest {
        logInAsSupplier()
        val viewModel = viewModelFor(FakeOpeningHoursRepository(ApiResult.Success(listOf(monday))))
        viewModel.setOpen(DayOfWeek.MONDAY, open = false)
        viewModel.save()
        assertNotNull(viewModel.uiState.value.error)

        viewModel.setOpen(DayOfWeek.TUESDAY, open = true)

        assertNull(viewModel.uiState.value.error)
    }

    // A closed day is left out: the API takes a missing day as closed.
    @Test
    fun savesOnlyTheOpenDaysOfTheSupplier() = runTest {
        logInAsSupplier()
        val repository = FakeOpeningHoursRepository(ApiResult.Success(listOf(monday)))
        val viewModel = viewModelFor(repository)
        viewModel.setOpen(DayOfWeek.TUESDAY, open = true)

        viewModel.save()

        val tuesday = OpeningHours(DayOfWeek.TUESDAY, opensAt = LocalTime(8, 0), closesAt = LocalTime(18, 0))
        assertEquals(listOf(listOf(monday, tuesday)), repository.saved)
        assertEquals(listOf(7L), repository.savedFor)
    }

    // While the answer is not there yet the button is off, and the form stays.
    @Test
    fun showsSendingUntilTheApiAnswers() = runTest {
        logInAsSupplier()
        val repository = FakeOpeningHoursRepository(ApiResult.Success(listOf(monday)))
        val viewModel = viewModelFor(repository)
        repository.hold()

        viewModel.save()

        assertTrue(viewModel.uiState.value.sending)
        assertFalse(viewModel.uiState.value.saved)
    }

    // The week on its way does not have the change any more, and after saving the screen closes: the change would be
    // lost without a message.
    @Test
    fun ignoresChangesWhileTheWeekIsBeingSent() = runTest {
        logInAsSupplier()
        val repository = FakeOpeningHoursRepository(ApiResult.Success(listOf(monday)))
        val viewModel = viewModelFor(repository)
        repository.hold()
        viewModel.save()
        val sending = viewModel.uiState.value

        viewModel.setOpen(DayOfWeek.TUESDAY, open = true)
        viewModel.setOpensAt(DayOfWeek.MONDAY, LocalTime(10, 0))
        viewModel.setClosesAt(DayOfWeek.MONDAY, LocalTime(21, 0))

        assertEquals(sending, viewModel.uiState.value)
    }

    // The screen goes back to My offer on saved.
    @Test
    fun marksTheWeekAsSavedOnceTheApiStoredIt() = runTest {
        logInAsSupplier()
        val repository = FakeOpeningHoursRepository(ApiResult.Success(listOf(monday)))
        val viewModel = viewModelFor(repository)

        viewModel.save()

        assertTrue(viewModel.uiState.value.saved)
        assertFalse(viewModel.uiState.value.sending)
    }

    // Nothing the supplier filled in is lost, and the button is on again to try once more.
    @Test
    fun keepsTheFormWhenSavingFails() = runTest {
        logInAsSupplier()
        val repository = FakeOpeningHoursRepository(ApiResult.Success(listOf(monday)))
        val viewModel = viewModelFor(repository)
        repository.saveResult = ApiResult.Failure(ApiError.Network)
        val before = viewModel.uiState.value

        viewModel.save()

        assertErrorMessage(ErrorMessage(Res.string.error_network), assertNotNull(viewModel.uiState.value.error))
        // Besides the message nothing is different: the same days, not loading, not sending and not saved.
        assertEquals(before, viewModel.uiState.value.copy(error = null))
    }

    // Only a 401 asks for the login and sends again. Another refusal gives the same answer the second time.
    @Test
    fun sendsTheWeekOnceWhenTheServerRefusesIt() = runTest {
        logInAsSupplier()
        val repository = FakeOpeningHoursRepository(ApiResult.Success(listOf(monday)))
        val viewModel = viewModelFor(repository)
        repository.saveResult = ApiResult.Failure(ApiError.Http(422, "Refused", field = "closesAt"))
        val before = viewModel.uiState.value

        viewModel.save()

        assertEquals(1, repository.saved.size)
        assertFalse(viewModel.loginRequired.value)
        val error = assertNotNull(viewModel.uiState.value.error)
        assertErrorMessage(ErrorMessage(Res.string.error_rule_field, field = "closesAt"), error)
        assertEquals(before, viewModel.uiState.value.copy(error = null))
    }

    // The message of the failed try must not stop the next one.
    @Test
    fun savesAgainAfterAFailure() = runTest {
        logInAsSupplier()
        val repository = FakeOpeningHoursRepository(ApiResult.Success(listOf(monday)))
        val viewModel = viewModelFor(repository)
        repository.saveResult = ApiResult.Failure(ApiError.Network)
        viewModel.save()

        repository.saveResult = ApiResult.Success(Unit)
        viewModel.save()

        assertTrue(viewModel.uiState.value.saved)
        assertNull(viewModel.uiState.value.error)
    }

    // Two quick taps: the second one can come before the screen has switched the button off.
    @Test
    fun sendsTheWeekOnceForTwoQuickTaps() = runTest {
        logInAsSupplier()
        val repository = FakeOpeningHoursRepository(ApiResult.Success(listOf(monday)))
        val viewModel = viewModelFor(repository)
        repository.hold()

        viewModel.save()
        viewModel.save()

        assertEquals(1, repository.saved.size)
    }

    // Route A: the screen opens without a session. There is no supplierId then (K-A4), so the login comes first (K-A3).
    @Test
    fun asksForLoginWithoutASession() = runTest {
        val repository = FakeOpeningHoursRepository(ApiResult.Success(listOf(monday)))

        val viewModel = viewModelFor(repository)
        assertTrue(viewModel.loginRequired.value)
        assertEquals(emptyList(), repository.requested)

        // Otherwise the screen would open the login again every time it sees the state (§8.5).
        viewModel.loginHandled()
        assertFalse(viewModel.loginRequired.value)
    }

    @Test
    fun loadsTheWeekAfterLogin() = runTest {
        val repository = FakeOpeningHoursRepository(ApiResult.Success(listOf(monday)))
        val viewModel = viewModelFor(repository)
        viewModel.loginHandled()

        logInAsSupplier()

        assertEquals(listOf(7L), repository.requested)
        assertEquals(DayOfWeek.entries, viewModel.uiState.value.days.map { it.day })
    }

    // "Opnieuw" is the way back to the login.
    @Test
    fun showsTheLoginTextWithRetryWhenComingBackWithoutLogin() = runTest {
        val viewModel = viewModelFor(FakeOpeningHoursRepository(ApiResult.Success(listOf(monday))))
        viewModel.loginHandled()

        viewModel.onShown()

        val state = viewModel.uiState.value
        assertLoadFailed(ErrorMessage(Res.string.error_login_required), canRetry = true, actual = state)
        viewModel.load()
        assertTrue(viewModel.loginRequired.value)
    }

    // Route B: the token expired while the supplier filled in the form. After the login the same week goes out again;
    // loading it again would overwrite the form.
    @Test
    fun savesTheSameWeekAfterLogin() = runTest {
        logInAsSupplier()
        val repository = FakeOpeningHoursRepository(ApiResult.Success(listOf(monday)))
        val viewModel = viewModelFor(repository)
        viewModel.setOpensAt(DayOfWeek.MONDAY, LocalTime(10, 0))
        repository.expireTheTokenOnSave()

        viewModel.save()
        assertTrue(viewModel.loginRequired.value)
        // The save is not finished yet, so the button stays off.
        assertTrue(viewModel.uiState.value.sending)

        viewModel.loginHandled()
        repository.saveNormally()
        logInAsSupplier()

        val changed = listOf(monday.copy(opensAt = LocalTime(10, 0)))
        assertEquals(listOf(changed, changed), repository.saved)
        assertEquals(listOf(7L), repository.requested)
        assertTrue(viewModel.uiState.value.saved)
    }

    // Lazily, not WhileSubscribed: with WhileSubscribed(5_000) a login of over 5 seconds would fetch the week again,
    // and that overwrites what the supplier has changed.
    @Test
    fun keepsTheChangesWhenTheLoginTakesLong() = runTest {
        logInAsSupplier()
        val repository = FakeOpeningHoursRepository(ApiResult.Success(listOf(monday)))
        val viewModel = OpeningHoursViewModel(repository, sessionStore)
        val screen = watch(viewModel)
        viewModel.setOpensAt(DayOfWeek.MONDAY, LocalTime(10, 0))
        val before = viewModel.uiState.value

        screen.cancel()
        advanceTimeBy(60_000)
        watch(viewModel)

        assertEquals(listOf(7L), repository.requested)
        assertEquals(before, viewModel.uiState.value)
    }

    // Decision Eva, 26 Dec: a message, so the supplier knows that the week was not saved.
    @Test
    fun keepsTheFormWhenComingBackFromTheLoginWithoutLogin() = runTest {
        logInAsSupplier()
        val repository = FakeOpeningHoursRepository(ApiResult.Success(listOf(monday)))
        val viewModel = viewModelFor(repository)
        viewModel.setOpensAt(DayOfWeek.MONDAY, LocalTime(10, 0))
        val before = viewModel.uiState.value.days
        repository.expireTheTokenOnSave()
        viewModel.save()
        viewModel.loginHandled()

        viewModel.onShown()

        assertErrorMessage(ErrorMessage(Res.string.error_login_required), assertNotNull(viewModel.uiState.value.error))
        assertEquals(before, viewModel.uiState.value.days)
        assertFalse(viewModel.uiState.value.sending)
    }

    // The session stays, so the 401 belonged to an older token. LoginRetry tries once more by itself; a second 401
    // shows the message instead of trying forever.
    @Test
    fun showsTheLoginTextAfterASecond401() = runTest {
        logInAsSupplier()
        val repository = FakeOpeningHoursRepository(ApiResult.Success(listOf(monday)))
        val viewModel = viewModelFor(repository)
        repository.saveResult = ApiResult.Failure(ApiError.Http(401, "Token refused"))

        viewModel.save()

        assertEquals(2, repository.saved.size)
        assertFalse(viewModel.loginRequired.value)
        assertErrorMessage(ErrorMessage(Res.string.error_login_required), assertNotNull(viewModel.uiState.value.error))
        assertFalse(viewModel.uiState.value.sending)
    }

    // The week on the screen is the one of supplier 7. With the id of the new session it would replace the week of
    // supplier 8; now the server refuses it.
    @Test
    fun savesForTheLoadedSupplierAfterALoginAsAnotherOne() = runTest {
        logInAsSupplier()
        val repository = FakeOpeningHoursRepository(ApiResult.Success(listOf(monday)))
        val viewModel = viewModelFor(repository)
        repository.expireTheTokenOnSave()
        viewModel.save()
        viewModel.loginHandled()

        sessionStore.save(Session("other-token", Role.SUPPLIER, supplierId = 8))

        assertEquals(listOf(7L, 7L), repository.savedFor)
    }

    // The general text of a 403 asks for a different kind of account, but here only the account is another one.
    @Test
    fun saysThatTheWeekBelongsToAnotherAccountAfterA403() = runTest {
        logInAsSupplier()
        val repository = FakeOpeningHoursRepository(ApiResult.Success(listOf(monday)))
        val viewModel = viewModelFor(repository)
        repository.saveResult = ApiResult.Failure(ApiError.Http(403, "Not your opening hours"))

        viewModel.save()

        val error = assertNotNull(viewModel.uiState.value.error)
        assertErrorMessage(ErrorMessage(Res.string.opening_hours_other_account), error)
        assertFalse(viewModel.uiState.value.sending)
    }

    // The screen calls onShown() each time it is shown, so also when nobody has been to the login.
    @Test
    fun showsNoMessageWhenTheScreenIsShownWithoutALogin() = runTest {
        logInAsSupplier()
        val viewModel = viewModelFor(FakeOpeningHoursRepository(ApiResult.Success(listOf(monday))))

        viewModel.onShown()

        assertNull(viewModel.uiState.value.error)
    }
}

// Gives [result] for a fetched week and [saveResult] for a saved one, and remembers what was asked and for whom. After
// hold() a request waits for release(), so a test can look at the state in between.
private class FakeOpeningHoursRepository(var result: ApiResult<List<OpeningHours>>) : OpeningHoursRepository {
    val requested = mutableListOf<Long>()
    val saved = mutableListOf<List<OpeningHours>>()
    val savedFor = mutableListOf<Long>()
    var saveResult: ApiResult<Unit> = ApiResult.Success(Unit)

    // Runs just before the answer to a save, such as clearing the session the way the plugin does on a 401 (A-30).
    var beforeSaveAnswer: suspend () -> Unit = {}
    private var gate: CompletableDeferred<Unit>? = null

    fun hold() {
        gate = CompletableDeferred()
    }

    fun release() {
        gate?.complete(Unit)
    }

    override suspend fun getOpeningHours(supplierId: Long): ApiResult<List<OpeningHours>> {
        requested += supplierId
        gate?.await()
        return result
    }

    override suspend fun saveOpeningHours(supplierId: Long, week: List<OpeningHours>): ApiResult<Unit> {
        saved.add(week)
        savedFor.add(supplierId)
        gate?.await()
        beforeSaveAnswer()
        return saveResult
    }
}
