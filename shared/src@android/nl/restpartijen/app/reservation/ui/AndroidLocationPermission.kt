package nl.restpartijen.app.reservation.ui

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.pm.PackageManager
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import nl.restpartijen.app.core.permission.PermissionRequestState
import nl.restpartijen.app.core.permission.PermissionStep
import nl.restpartijen.app.core.permission.nextPermissionStep

// Android wants both in one question; the user then chooses between precise and approximate.
private val LocationPermissions =
    arrayOf(Manifest.permission.ACCESS_COARSE_LOCATION, Manifest.permission.ACCESS_FINE_LOCATION)

/**
 * The location permission for Discover, by the fixed rule of FTD §15 ([nextPermissionStep]). Shows Android's
 * question only after a tap on the card of Discover, and reads the permission again when the user comes back from the
 * phone's settings. Unlike the gate for the local network it never hides the screen: the list works without a location.
 */
@Composable
fun rememberLocationPermission(): LocationPermission {
    val context = LocalContext.current
    // Only an activity knows whether the user refused before; null in a preview.
    val activity = LocalActivity.current

    val grantedAtStart = remember { context.hasLocationPermission() }
    val showRationaleAtStart = remember { activity.shouldShowLocationRationale() }
    // Keeps "asked before", "Niet nu" and an open dialog across a rotation.
    val state = rememberSaveable(saver = PermissionRequestState.saver(grantedAtStart, showRationaleAtStart)) {
        PermissionRequestState(grantedAtStart, showRationaleAtStart)
    }

    // Reads the permission itself instead of the answer: approximate only is a yes too.
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        state.onDialogAnswered(context.hasLocationPermission(), activity.shouldShowLocationRationale())
    }

    fun askAndroid() {
        if (state.tryOpenDialog()) launcher.launch(LocationPermissions)
    }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        state.onResumed(context.hasLocationPermission(), activity.shouldShowLocationRationale())
    }

    return LocationPermission(
        isGranted = state.facts.granted,
        notice = nextPermissionStep(state.facts).toLocationNotice(),
        onAsk = ::askAndroid,
        onNotNow = state::onNotNow,
    )
}

/** The card that Discover shows for this step, or null for none. */
internal fun PermissionStep.toLocationNotice(): LocationNoticeKind? = when (this) {
    // Not asked by itself: the question would close the fingerprint question at the start of the app (US-14).
    PermissionStep.AskSystem -> LocationNoticeKind.NOT_ASKED_YET

    PermissionStep.ExplainAndAskAgain -> LocationNoticeKind.CAN_ASK_AGAIN

    // Also after closing the question without an answer: Android does not tell that apart from a final refusal.
    PermissionStep.ExplainWhereToTurnOn -> LocationNoticeKind.TURN_ON_IN_SETTINGS

    PermissionStep.ShowApp -> null
}

private fun Context.hasLocationPermission(): Boolean =
    LocationPermissions.any { checkSelfPermission(it) == PackageManager.PERMISSION_GRANTED }

private fun Activity?.shouldShowLocationRationale(): Boolean =
    this != null && LocationPermissions.any { shouldShowRequestPermissionRationale(it) }
