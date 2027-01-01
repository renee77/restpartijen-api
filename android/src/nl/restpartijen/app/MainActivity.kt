package nl.restpartijen.app

import android.graphics.Color
import android.os.Bundle
import android.view.View
import android.view.ViewTreeObserver
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.fragment.app.FragmentActivity
import nl.restpartijen.app.core.permission.LocalNetworkPermissionGate
import nl.restpartijen.app.reservation.ui.rememberLocationPermission
import nl.restpartijen.app.security.data.CurrentActivity
import org.koin.android.ext.android.inject

// The colours that enableEdgeToEdge uses by default behind the navigation buttons; it does not share them.
private val LightScrim = Color.argb(0xe6, 0xFF, 0xFF, 0xFF)
private val DarkScrim = Color.argb(0x80, 0x1b, 0x1b, 0x1b)

// Only starts the app: all screens live in the shared module, behind App().
// A FragmentActivity and not a plain ComponentActivity, because BiometricPrompt (the fingerprint, US-14) can only be
// hosted by a FragmentActivity or a Fragment. It still is a ComponentActivity, so setContent works as before.
class MainActivity : FragmentActivity() {
    private val currentActivity: CurrentActivity by inject()

    // False until App() has read the theme choice.
    private var themeIsKnown = false

    override fun onCreate(savedInstanceState: Bundle?) {
        // Before super.onCreate, otherwise the status bar icons are white on white.
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        // The fingerprint question needs the activity that is on screen now (US-14).
        currentActivity.attach(this)
        keepStartScreenUntilThemeIsKnown()
        setContent {
            App(
                permissionGate = { content -> LocalNetworkPermissionGate(content) },
                onDarkThemeChange = ::adaptSystemBars,
                locationPermission = { rememberLocationPermission() },
            )
        }
    }

    override fun onDestroy() {
        currentActivity.detach(this)
        super.onDestroy()
    }

    // On Android 12+ the start screen with the app icon stays until the first draw; before that the window background
    // does. App() is empty while the theme choice is read (US-15), so without this a blank screen would show.
    private fun keepStartScreenUntilThemeIsKnown() {
        val content = findViewById<View>(android.R.id.content)
        content.viewTreeObserver.addOnPreDrawListener(
            object : ViewTreeObserver.OnPreDrawListener {
                override fun onPreDraw(): Boolean {
                    if (themeIsKnown) content.viewTreeObserver.removeOnPreDrawListener(this)
                    return themeIsKnown
                }
            },
        )
    }

    // By default the icons in the system bars follow the device. The app can be dark on a light device and the other
    // way round (US-15), so they have to follow the app to stay readable.
    private fun adaptSystemBars(darkTheme: Boolean) {
        // App() calls this once it knows the theme, so the first screen can be drawn.
        themeIsKnown = true
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { darkTheme },
            navigationBarStyle = SystemBarStyle.auto(LightScrim, DarkScrim) { darkTheme },
        )
    }
}
