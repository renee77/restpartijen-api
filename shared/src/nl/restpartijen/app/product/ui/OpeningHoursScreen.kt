package nl.restpartijen.app.product.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TimePickerDefaults
import androidx.compose.material3.TimeScroll
import androidx.compose.material3.Typography
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalTime
import nl.restpartijen.app.core.route.LoginRequiredEffect
import nl.restpartijen.app.core.theme.Spacing
import nl.restpartijen.app.core.ui.ErrorNotice
import nl.restpartijen.app.core.ui.LoadingIndicator
import nl.restpartijen.app.core.ui.PrimaryButton
import nl.restpartijen.app.core.ui.SecondaryButton
import nl.restpartijen.app.core.ui.formatTime
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import shared.generated.resources.Res
import shared.generated.resources.arrow_drop_down
import shared.generated.resources.common_cancel
import shared.generated.resources.common_ok
import shared.generated.resources.common_save
import shared.generated.resources.opening_hours_closed
import shared.generated.resources.opening_hours_closes_at
import shared.generated.resources.opening_hours_instruction
import shared.generated.resources.opening_hours_new_batches_only
import shared.generated.resources.opening_hours_opens_at

/**
 * The form Openingstijden (US-10, #162): the supplier sees and changes the opening hours of the week. It knows no
 * navigation; the caller decides where it goes after saving and where the login is. The title and the way back are in
 * the top bar (#206).
 *
 * @param onSaved called once the API has stored the week; leaves this screen
 * @param onLoginRequired opens the login screen
 */
@Composable
fun OpeningHoursScreen(onSaved: () -> Unit, onLoginRequired: () -> Unit) {
    val viewModel = koinViewModel<OpeningHoursViewModel>()

    // Collects only while the screen is visible. The first collector of uiState also starts the fetch (Lazily).
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val loginRequired by viewModel.loginRequired.collectAsStateWithLifecycle()

    // Steps 2 and 4 of K-A3 (#214): saving with an expired token opens the login, and coming back without a login
    // turns the save button on again.
    LoginRequiredEffect(
        loginRequired = loginRequired,
        onLoginRequired = onLoginRequired,
        loginHandled = viewModel::loginHandled,
        onShown = viewModel::onShown,
    )

    SavedEffect(saved = uiState.saved, onSaved = onSaved)

    OpeningHoursContent(
        uiState = uiState,
        onRetry = viewModel::load,
        onOpenChanges = viewModel::setOpen,
        onOpensAtChanges = viewModel::setOpensAt,
        onClosesAtChanges = viewModel::setClosesAt,
        onSave = viewModel::save,
    )
}

/**
 * Calls [onSaved] once the week is saved. An effect and not a plain if, so a recomposition cannot leave the screen
 * twice. A composable of its own, so a test can check it without the ViewModel.
 */
@Composable
internal fun SavedEffect(saved: Boolean, onSaved: () -> Unit) {
    // The effect keeps the lambda it started with; rememberUpdatedState gives it the newest onSaved.
    val currentOnSaved by rememberUpdatedState(onSaved)
    LaunchedEffect(saved) {
        if (saved) currentOnSaved()
    }
}

/**
 * Draws [uiState]; remembers nothing itself, so a test or preview can pass in any state (state hoisting).
 *
 * @param onRetry fetches the week again; only offered when the error allows it ([OpeningHoursUiState.canRetry])
 * @param onOpenChanges called with the day and the new position of its switch: true for open
 * @param onOpensAtChanges called with the day and its new opening time
 * @param onClosesAtChanges called with the day and its new closing time
 * @param onSave checks the week and sends it to the API
 */
@Composable
fun OpeningHoursContent(
    uiState: OpeningHoursUiState,
    onRetry: () -> Unit,
    onOpenChanges: (DayOfWeek, Boolean) -> Unit,
    onOpensAtChanges: (DayOfWeek, LocalTime) -> Unit,
    onClosesAtChanges: (DayOfWeek, LocalTime) -> Unit,
    onSave: () -> Unit,
) {
    // LocalLocale is state, so a change of language while the screen is open redraws the times.
    val languageTag = LocalLocale.current.toLanguageTag()

    Scaffold { innerPadding ->
        Box(modifier = Modifier.padding(innerPadding)) {
            when {
                uiState.loading -> LoadingIndicator()

                uiState.days.isEmpty() && uiState.error != null -> ErrorNotice(
                    message = stringResource(uiState.error.text),
                    onRetry = if (uiState.canRetry) onRetry else null,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(Spacing.medium),
                )

                else -> Column(
                    modifier = Modifier
                        .verticalScroll(rememberScrollState())
                        .padding(Spacing.medium),
                    verticalArrangement = Arrangement.spacedBy(Spacing.medium),
                ) {
                    Text(text = stringResource(Res.string.opening_hours_instruction))
                    Text(text = stringResource(Res.string.opening_hours_new_batches_only))

                    for (input in uiState.days) {
                        // The row only knows its new value; here the day is added to it.
                        DayRow(
                            input = input,
                            languageTag = languageTag,
                            // A change while the week is being sent would not be saved.
                            enabled = !uiState.sending,
                            onOpenChanges = { open -> onOpenChanges(input.day, open) },
                            onOpensAtChanges = { time -> onOpensAtChanges(input.day, time) },
                            onClosesAtChanges = { time -> onClosesAtChanges(input.day, time) },
                        )
                    }

                    // About the week as a whole; a message about one day stands at that day. Right above the button,
                    // so it is in view after a tap on save (decision Eva, 26 Dec). No retry button: saving again is
                    // the way to try again.
                    if (uiState.error != null) {
                        Text(
                            text = stringResource(uiState.error.text),
                            color = MaterialTheme.colorScheme.error,
                            textAlign = TextAlign.Center,
                            // TalkBack reads the message when it appears.
                            modifier = Modifier
                                .fillMaxWidth()
                                .semantics { liveRegion = LiveRegionMode.Polite },
                        )
                    }

                    // Only off while the week is being sent. It stays on when nothing has changed or something is not
                    // right, because a grey button does not say why it is grey (decision Eva, 26 Dec).
                    PrimaryButton(
                        text = stringResource(Res.string.common_save),
                        onClick = onSave,
                        modifier = Modifier.fillMaxWidth(),
                        enabled = !uiState.sending,
                    )
                }
            }
        }
    }
}

/**
 * One day of the week: its name with the switch, and below that its times or "Gesloten". A message about this day
 * stands at the bottom.
 *
 * @param languageTag the language of the device, for the notation of the times
 * @param enabled false turns the switch and the times grey and makes them ignore taps
 * @param onOpenChanges called with the new position of the switch: true for open
 * @param onOpensAtChanges called with the new opening time
 * @param onClosesAtChanges called with the new closing time
 */
@Composable
private fun DayRow(
    input: DayInput,
    languageTag: String,
    enabled: Boolean,
    onOpenChanges: (Boolean) -> Unit,
    onOpensAtChanges: (LocalTime) -> Unit,
    onClosesAtChanges: (LocalTime) -> Unit,
) {
    val dayName = stringResource(input.day.label())

    Column {
        // The tap is on the row and not on the switch: the name can be tapped too, and TalkBack reads it with the
        // switch. The padding comes after toggleable, so it belongs to the area to tap (48 dp high).
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .toggleable(
                    value = input.open,
                    enabled = enabled,
                    role = Role.Switch,
                    onValueChange = onOpenChanges,
                )
                .padding(vertical = Spacing.small),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Takes the width that the switch leaves over, so the switch stands at the end of the row.
            Text(text = dayName, modifier = Modifier.weight(1f))

            Switch(checked = input.open, onCheckedChange = null, enabled = enabled)
        }

        // Below the name and not next to it, so the times still fit with a large font.
        Row(
            horizontalArrangement = Arrangement.spacedBy(Spacing.small),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (input.open) {
                TimeButton(
                    title = stringResource(Res.string.opening_hours_opens_at, dayName),
                    time = input.opensAt,
                    languageTag = languageTag,
                    enabled = enabled,
                    onTimeChanges = onOpensAtChanges,
                )
                Text(text = "–")
                TimeButton(
                    title = stringResource(Res.string.opening_hours_closes_at, dayName),
                    time = input.closesAt,
                    languageTag = languageTag,
                    enabled = enabled,
                    onTimeChanges = onClosesAtChanges,
                )
            } else {
                Text(text = stringResource(Res.string.opening_hours_closed))
            }
        }

        if (input.error != null) {
            Text(
                text = stringResource(input.error),
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}

/**
 * One time in the row of a day; a tap opens the dialog to change it. Each button remembers for itself whether its
 * dialog is open, so the row does not have to know which of its two times is being changed.
 *
 * @param title the title of the dialog. A screen reader also reads it with the button, because a time alone does not
 * say of which day it is, or whether the day opens or closes then
 * @param onTimeChanges called with the new time after OK; not called after cancel
 */
@Composable
private fun TimeButton(
    title: String,
    time: LocalTime,
    languageTag: String,
    enabled: Boolean,
    onTimeChanges: (LocalTime) -> Unit,
) {
    // Saveable, so the dialog stays open when the phone is turned.
    var choosing by rememberSaveable { mutableStateOf(false) }

    SecondaryButton(
        text = formatTime(time, languageTag),
        onClick = { choosing = true },
        // Without the time: TalkBack reads the text of the button after this.
        modifier = Modifier.semantics { contentDescription = title },
        enabled = enabled,
        trailingIcon = Res.drawable.arrow_drop_down,
    )

    if (choosing) {
        ChangeTimeDialog(
            title = title,
            time = time,
            onConfirm = { newTime ->
                choosing = false
                onTimeChanges(newTime)
            },
            onDismiss = { choosing = false },
        )
    }
}

/**
 * Lets the supplier choose one time with a wheel for the hour and one for the minute. Closing it in another way than
 * the two buttons (back, a tap outside) counts as cancel.
 *
 * @param title says which time this is about, because the wheel looks the same for every day
 * @param time the time the wheel starts on
 * @param onConfirm called with the chosen time
 */
@Composable
private fun ChangeTimeDialog(title: String, time: LocalTime, onConfirm: (LocalTime) -> Unit, onDismiss: () -> Unit) {
    val state = rememberTimePickerState(
        initialHour = time.hour,
        initialMinute = time.minute,
        // The rows show 24 hours too (formatTime); without this the wheel follows the setting of the phone.
        is24Hour = true,
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = title,
                modifier = Modifier
                    .fillMaxWidth()
                    .semantics { heading() },
                textAlign = TextAlign.Center,
            )
        },
        text = {
            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                MaterialTheme(typography = wheelTypography()) {
                    TimeScroll(state = state, shapes = TimePickerDefaults.shapes())
                }
            }
        },
        // One row as wide as the dialog puts the buttons in the middle, as in the DeleteDialog of the detail screen.
        confirmButton = {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(Spacing.small, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(Spacing.small),
            ) {
                SecondaryButton(text = stringResource(Res.string.common_cancel), onClick = onDismiss)
                PrimaryButton(
                    text = stringResource(Res.string.common_ok),
                    onClick = { onConfirm(LocalTime(state.hour, state.minute)) },
                )
            }
        },
    )
}

/**
 * The typography of the app with regular instead of bold digits for the wheel. TimeScroll has no parameter for its
 * font: it takes these styles from the theme, where they are bold for headings.
 */
@Composable
private fun wheelTypography(): Typography {
    val typography = MaterialTheme.typography
    val chosen = typography.displayLarge.copy(fontWeight = FontWeight.Normal)

    return typography.copy(
        // In this order: the colon, the chosen digits, and the digits above and below them.
        displayLarge = chosen,
        displayLargeEmphasized = chosen,
        displayMedium = typography.displayMedium.copy(fontWeight = FontWeight.Normal),
    )
}
