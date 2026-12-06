package nl.restpartijen.app.core.permission

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect

/**
 * Shows [content] when the app may use the local network, or when the user chose "Niet nu".
 * In that last case [content] has no network access and must cope with network errors (FTD §11.2, §15).
 * Android 16 and lower always pass. On Android 17 and higher [nextPermissionStep] decides
 * what to show: the app, Android's permission dialog, or [LocalNetworkPermissionExplanationScreen].
 * When the user comes back from the phone's settings, the gate checks again.
 */
@Composable
fun LocalNetworkPermissionGate(content: @Composable () -> Unit) {
    // The Android context: our access to the system, used to check the permission.
    val context = LocalContext.current
    // The Activity is the Android screen that hosts this UI (MainActivity). Only an
    // Activity can tell whether the user denied the permission before
    // (shouldShowRequestPermissionRationale). It is null where no Activity exists,
    // such as in a preview.
    val activity = LocalActivity.current

    // The two facts Android knows, read once when the gate is built. Plain remember is enough:
    // after a rotation, or when Android cleared the app, the gate is built again and reads them again.
    val grantedAtStart = remember { context.hasLocalNetworkAccess() }
    val showRationaleAtStart = remember { activity.shouldShowLocalNetworkRationale() }

    // Everything the gate knows and remembers, and the logic around it, lives in PermissionRequestState,
    // which a JVM test can check. This composable only passes on what Android says and draws the step.
    // rememberSaveable with the saver keeps what the gate remembers itself (asked before, "Niet nu",
    // an open dialog) across a rotation; the saver gets the two fresh facts from Android.
    val state = rememberSaveable(saver = PermissionRequestState.saver(grantedAtStart, showRationaleAtStart)) {
        PermissionRequestState(grantedAtStart, showRationaleAtStart)
    }

    // Starts Android's permission dialog. The lambda runs when the user has answered it:
    // Android tells whether the permission was granted, and the rationale is read again.
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { isGranted ->
        state.onDialogAnswered(granted = isGranted, showRationale = activity.shouldShowLocalNetworkRationale())
    }

    // After a rotation the AskSystem effect below runs again, and a fast double tap on "Opnieuw vragen"
    // asks twice. tryOpenDialog() is false while a dialog is open, so no second one starts on top of it.
    fun askAndroid() {
        if (state.tryOpenDialog()) launcher.launch(Manifest.permission.ACCESS_LOCAL_NETWORK)
    }

    // Runs every time the app comes back to the front (resume), for example from the phone's
    // settings, where the user may have turned the permission on (FTD §15, rule 2). Reading the
    // facts again changes the state, so the gate redraws and opens the app by itself.
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        state.onResumed(
            granted = context.hasLocalNetworkAccess(),
            showRationale = activity.shouldShowLocalNetworkRationale(),
        )
    }

    when (nextPermissionStep(state.facts)) {
        PermissionStep.ShowApp -> content()

        // Launching during composition crashes, so it runs in an effect. Behind Android's dialog
        // only the theme's background shows, also in dark mode, so the app does not call the API yet.
        PermissionStep.AskSystem -> {
            Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {}
            LaunchedEffect(Unit) { askAndroid() }
        }

        PermissionStep.ExplainAndAskAgain -> LocalNetworkPermissionExplanationScreen(
            onAskAgain = { askAndroid() },
            onNotNow = { state.onNotNow() },
        )

        // No onAskAgain: Android no longer shows its dialog, so the screen says where to turn it on.
        PermissionStep.ExplainWhereToTurnOn -> LocalNetworkPermissionExplanationScreen(
            onAskAgain = null,
            onNotNow = { state.onNotNow() },
        )
    }
}

/**
 * True when the app may use the local network. ACCESS_LOCAL_NETWORK only exists
 * from Android 17 (API 37); on older versions INTERNET is enough (FTD §11.4).
 * Assumes targetSdk 37 or higher (the toolchain default). With a lower targetSdk,
 * Android grants the access through INTERNET and the app must not request it.
 */
private fun Context.hasLocalNetworkAccess(): Boolean = Build.VERSION.SDK_INT < Build.VERSION_CODES.CINNAMON_BUN ||
    checkSelfPermission(Manifest.permission.ACCESS_LOCAL_NETWORK) == PackageManager.PERMISSION_GRANTED

/**
 * True after the user denied the permission once, so the app should explain why it needs it.
 * No Activity (for example in a preview) means no explanation is needed.
 */
private fun Activity?.shouldShowLocalNetworkRationale(): Boolean =
    this?.shouldShowRequestPermissionRationale(Manifest.permission.ACCESS_LOCAL_NETWORK) ?: false
