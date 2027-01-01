package nl.restpartijen.app.reservation.ui

/** What Discover tells the user while it may not use the location (FTD §15). */
enum class LocationNoticeKind {
    // Not asked in this run: explain why, and ask only after a tap on "Afstand tonen".
    NOT_ASKED_YET,

    // Refused once: explain why, and offer to ask again.
    CAN_ASK_AGAIN,

    // Android no longer shows its question: say where to turn the permission on.
    TURN_ON_IN_SETTINGS,
}

/**
 * What Discover knows about the location permission. Holds no Android code: the platform fills it in, through a
 * parameter of App() (FTD §8.8).
 *
 * @property isGranted the app may use the location; approximate is enough
 * @property notice what to tell the user, or null for nothing
 * @property onAsk shows the question of the system
 * @property onNotNow hides the notice until the app starts again
 */
class LocationPermission(
    val isGranted: Boolean,
    val notice: LocationNoticeKind? = null,
    val onAsk: () -> Unit = {},
    val onNotNow: () -> Unit = {},
)
