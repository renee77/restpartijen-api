package nl.restpartijen.app.product.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalTime
import nl.restpartijen.app.core.error.ErrorMessage
import nl.restpartijen.app.core.error.canRetry
import nl.restpartijen.app.core.error.toErrorMessage
import nl.restpartijen.app.core.network.ApiError
import nl.restpartijen.app.core.network.ApiResult
import nl.restpartijen.app.core.route.LoginRetry
import nl.restpartijen.app.core.session.SessionStore
import nl.restpartijen.app.product.data.OpeningHours
import nl.restpartijen.app.product.data.OpeningHoursRepository
import org.jetbrains.compose.resources.StringResource
import shared.generated.resources.Res
import shared.generated.resources.error_forbidden
import shared.generated.resources.error_login_required
import shared.generated.resources.opening_hours_closes_too_early
import shared.generated.resources.opening_hours_no_open_day
import shared.generated.resources.opening_hours_other_account
import shared.generated.resources.opening_hours_wrong_times

/**
 * Holds the state of the form Openingstijden (US-10, #162, FTD §5.2): fetches the week of the logged-in supplier once
 * the screen first watches [uiState]. What the form shows for each answer is decided here, not in the screen (FTD
 * §8.2). The supplier comes from the session (K-A4), never from the screen.
 */
class OpeningHoursViewModel(private val repository: OpeningHoursRepository, private val sessionStore: SessionStore) :
    ViewModel() {
    // Every change of the form lands here. Private, so only this ViewModel changes the state; the screen gets a
    // read-only view of it.
    private val _uiState = MutableStateFlow(OpeningHoursUiState())

    // Whose week is in the form; null until load() knows. Saving uses this one, so a week always goes back to the
    // supplier it was fetched for.
    private var loadedSupplierId: Long? = null

    // Handles a missing session and a 401 (K-A3, FTD §8.5). Above loginRequired, because properties are created from
    // top to bottom and loginRequired reads it.
    private val loginRetry = LoginRetry(sessionStore, viewModelScope)

    /**
     * True while the screen has to open the login (step 2 of K-A3, FTD §8.5). A StateFlow of its own, not a field of
     * the UiState: LoginRetry owns the value.
     */
    val loginRequired: StateFlow<Boolean> = loginRetry.loginRequired

    /**
     * The state of the form. Starts when the screen first collects it, not in init: Android Developers advises against
     * async work in init ("State production", Android Developers).
     */
    val uiState: StateFlow<OpeningHoursUiState> = _uiState
        .onStart { load() }
        // Lazily, not WhileSubscribed: the state keeps running while the login screen covers this one. Coming back then
        // does not fetch again, which would overwrite what the supplier has changed in the form.
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Lazily,
            initialValue = OpeningHoursUiState(),
        )

    /**
     * Fetches the week and moves [uiState] from loading to the seven days, or to a message. Called once when the screen
     * starts watching, and by the screen for "Opnieuw". Without a session it asks for the login and loads after it. An
     * error of the API or the network becomes a message, never an exception (A-22).
     */
    fun load() {
        // viewModelScope stops the fetch when the ViewModel is cleared, so a closed screen gets no late answer.
        viewModelScope.launch { loadNow() }
    }

    // A suspend function, because LoginRetry runs it as its action after the login.
    private suspend fun loadNow() {
        // First, so a retry shows loading straight away instead of the old message.
        _uiState.value = OpeningHoursUiState()

        val session = sessionStore.session.first()
        if (session == null) {
            // Step 1 of K-A3: without a session there is no supplierId (K-A4), so log in first and then load.
            loginRetry.require { loadNow() }
            return
        }

        // An admin has a session but no opening hours; logging in again does not help, so no "Opnieuw".
        val supplierId = session.supplierId
        if (supplierId == null) {
            _uiState.value = OpeningHoursUiState(
                loading = false,
                error = ErrorMessage(Res.string.error_forbidden),
            )
            return
        }

        loadedSupplierId = supplierId

        // GET /suppliers/{id}/opening-hours is public, so fetching gives no 401 and needs no LoginRetry.
        val result = repository.getOpeningHours(supplierId)
        // when is an expression: each branch gives the next state, so no answer can be left without one.
        _uiState.value = when (result) {
            is ApiResult.Success -> OpeningHoursUiState(
                loading = false,
                days = toDays(result.data),
            )

            is ApiResult.Failure -> OpeningHoursUiState(
                loading = false,
                error = result.error.toErrorMessage(),
                canRetry = result.error.canRetry(),
            )
        }
    }

    /** Called by the screen once it has opened the login, so [loginRequired] is false again (step 2 of K-A3, §8.5). */
    fun loginHandled() = loginRetry.loginHandled()

    /**
     * Called by the screen each time it is shown (step 4 of K-A3, FTD §8.5). Back from the login without logging in,
     * the waiting fetch or save is dropped and a message says that a login is needed (decision Eva, 26 Dec). The form
     * stays, so the supplier can tap save again.
     */
    fun onShown() {
        viewModelScope.launch {
            // Only LoginRetry knows whether the login was opened, so only it can tell a way back from a normal opening.
            if (loginRetry.onShown()) {
                _uiState.value = _uiState.value.copy(
                    // One of the two was on: loading for a fetch, sending for a save.
                    loading = false,
                    sending = false,
                    error = ErrorMessage(Res.string.error_login_required),
                    // No days means that the fetch was waiting. After a save the save button is the way to try again.
                    canRetry = _uiState.value.days.isEmpty(),
                )
            }
        }
    }

    /**
     * Checks the week and sends the open days to the API. A wrong day gets a message, and so does a week without an
     * open day; then nothing is sent. The form stays as it is until the API has stored the week, also after an error,
     * so the supplier can tap save again. A 401 asks for the login and sends the same week after it (K-A3).
     */
    fun save() {
        // A second tap can come before the screen has switched the button off.
        if (_uiState.value.sending) return

        val days = mutableListOf<DayInput>()
        var isOpen = false

        for (input in _uiState.value.days) {
            // Every day gets the result of the check, so a message of the previous save goes away too.
            days.add(input.copy(error = checkTimes(input)))
            if (input.open) {
                isOpen = true
            }
        }

        val weekError = when {
            !isOpen -> ErrorMessage(Res.string.opening_hours_no_open_day)

            // The message at the day itself can be out of view, so the screen also says something at the save button.
            days.any { it.error != null } -> ErrorMessage(Res.string.opening_hours_wrong_times)

            else -> null
        }
        _uiState.value = _uiState.value.copy(days = days, error = weekError)

        if (weekError != null) return

        // Days only come with a loaded supplier, so without one the code itself is wrong: fail loudly (A-22).
        val supplierId = checkNotNull(loadedSupplierId) { "The form has days, but no supplier was loaded" }
        // Before the launch, so a second tap always sees it.
        _uiState.value = _uiState.value.copy(sending = true)

        viewModelScope.launch { saveNow(supplierId, toOpeningHours(days)) }
    }

    // Only the sending, so LoginRetry can run it again after a login: save() would stop there, because sending is still
    // true. The week and the supplier are parameters, so the same week goes out again for the same supplier, also when
    // someone else logs in.
    private suspend fun saveNow(supplierId: Long, week: List<OpeningHours>) {
        val result = repository.saveOpeningHours(supplierId, week)

        // An expired token: LoginRetry asks for the login and sends the week again afterwards (K-A3, FTD §8.5). False
        // means this already was the retry, so the 401 shows as an error below instead of asking again.
        if (result is ApiResult.Failure && (result.error as? ApiError.Http)?.status == 401) {
            if (loginRetry.require { saveNow(supplierId, week) }) return
        }

        // copy and not a new state as in load(): what the supplier filled in has to stay.
        _uiState.value = when (result) {
            is ApiResult.Success -> _uiState.value.copy(
                sending = false,
                saved = true,
            )

            is ApiResult.Failure -> _uiState.value.copy(
                sending = false,
                error = toSaveError(result.error),
            )
        }
    }

    // A 403 means that someone else logged in while the form was open: the week still belongs to the loaded supplier.
    // The general text asks for a different kind of account, and that is not what is wrong here.
    private fun toSaveError(error: ApiError): ErrorMessage {
        val refused = (error as? ApiError.Http)?.status == 403
        return if (refused) ErrorMessage(Res.string.opening_hours_other_account) else error.toErrorMessage()
    }

    // The API leaves out a closed day, but the form needs a row for it to switch it on. So this walks along the whole
    // week, from Monday to Sunday, and not along the answer of the API.
    private fun toDays(week: List<OpeningHours>): List<DayInput> {
        val days = mutableListOf<DayInput>()
        for (day in DayOfWeek.entries) {
            val hours = week.find { it.day == day }
            if (hours == null) {
                // Closed, with the default times behind the switch.
                days.add(DayInput(day))
            } else {
                days.add(DayInput(day = day, open = true, opensAt = hours.opensAt, closesAt = hours.closesAt))
            }
        }
        return days
    }

    // The way back from [toDays]: a closed day is left out, because the API takes a missing day as closed.
    private fun toOpeningHours(week: List<DayInput>): List<OpeningHours> {
        val days = mutableListOf<OpeningHours>()
        for (weekDay in week) {
            if (weekDay.open) {
                val openDay = OpeningHours(day = weekDay.day, opensAt = weekDay.opensAt, closesAt = weekDay.closesAt)
                days.add(openDay)
            }
        }
        return days
    }

    /**
     * Switches [day] to open or closed in the form. Only the form changes: the API gets the week in one go once the
     * supplier saves. The times of the day stay, so switching off by accident costs nothing. Does
     * nothing while the week is being sent.
     */
    fun setOpen(day: DayOfWeek, open: Boolean) = changeDay(day) { it.copy(open = open) }

    /**
     * Changes the opening time of [day] in the form; the API gets it once the supplier saves. Does nothing while the
     * week is being sent.
     */
    fun setOpensAt(day: DayOfWeek, time: LocalTime) = changeDay(day) { it.copy(opensAt = time) }

    /**
     * Changes the closing time of [day] in the form; the API gets it once the supplier saves. Does nothing while the
     * week is being sent.
     */
    fun setClosesAt(day: DayOfWeek, time: LocalTime) = changeDay(day) { it.copy(closesAt = time) }

    // Replaces the row of one day by what [change] makes of it; the other six go along unchanged. The message of that
    // day and the one about the week go away, because they were about the old input; the next save checks again.
    private fun changeDay(day: DayOfWeek, change: (DayInput) -> DayInput) {
        // The week is already on its way, and after saving the screen closes: a change now would be lost.
        if (_uiState.value.sending) return

        val days = mutableListOf<DayInput>()
        for (input in _uiState.value.days) {
            if (input.day == day) {
                days.add(change(input).copy(error = null))
            } else {
                days.add(input)
            }
        }
        // copy, so the other fields stay; a new OpeningHoursUiState would show loading again.
        _uiState.value = _uiState.value.copy(days = days, error = null)
    }

    // The message for one day, or null when it is right. The times of a closed day do not go to the API, so they do not
    // count. Equal times are wrong too: the API wants closing after opening.
    private fun checkTimes(input: DayInput): StringResource? =
        if (input.open && input.opensAt >= input.closesAt) Res.string.opening_hours_closes_too_early else null
}
