package nl.restpartijen.app

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.fragment.app.FragmentActivity
import nl.restpartijen.app.core.permission.LocalNetworkPermissionGate
import nl.restpartijen.app.security.data.CurrentActivity
import org.koin.android.ext.android.inject

// Only starts the app: all screens live in the shared module, behind App().
// A FragmentActivity and not a plain ComponentActivity, because BiometricPrompt (the fingerprint, US-14) can only be
// hosted by a FragmentActivity or a Fragment. It still is a ComponentActivity, so setContent works as before.
class MainActivity : FragmentActivity() {
    private val currentActivity: CurrentActivity by inject()

    override fun onCreate(savedInstanceState: Bundle?) {
        // Before super.onCreate, otherwise the status bar icons are white on white.
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        // The fingerprint question needs the activity that is on screen now (US-14).
        currentActivity.attach(this)
        setContent { App(permissionGate = { content -> LocalNetworkPermissionGate(content) }) }
    }

    override fun onDestroy() {
        currentActivity.detach(this)
        super.onDestroy()
    }
}
