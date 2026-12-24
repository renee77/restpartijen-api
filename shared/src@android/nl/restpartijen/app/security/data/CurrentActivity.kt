package nl.restpartijen.app.security.data

import androidx.fragment.app.FragmentActivity
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull

/**
 * The activity that is on screen, for the fingerprint question (US-14). BiometricPrompt needs one, and the shared code
 * does not know Android. MainActivity registers itself in onCreate and removes itself in onDestroy, so after a
 * rotation the new activity takes over, as the BiometricPrompt documentation asks.
 */
class CurrentActivity {
    private val current = MutableStateFlow<FragmentActivity?>(null)

    fun attach(activity: FragmentActivity) {
        current.value = activity
    }

    // Only removes the activity that asks: a new activity may already have taken over.
    fun detach(activity: FragmentActivity) {
        current.compareAndSet(activity, null)
    }

    /** The activity, waiting a moment when none is registered yet; null when there still is none. */
    internal suspend fun await(): FragmentActivity? = withTimeoutOrNull(AWAIT_MILLIS) {
        current.filterNotNull().first()
    }

    private companion object {
        const val AWAIT_MILLIS = 2_000L
    }
}
