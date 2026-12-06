package nl.restpartijen.app.core.network

// The https port: HTTPS_PORT in the server's environment (README, section Https).
private const val PORT = 8443

/**
 * Where the app finds the API (FTD §11.1).
 *
 * The shared code holds no address of its own: [host] depends on where the app runs, so the platform gives it
 * (corePlatformModule on Android, with the emulator's address). The port and the path belong to the server and
 * are the same everywhere.
 *
 * The Kotlin Toolchain cannot set a value per build type: it has no buildConfigField or resValue (O-14).
 * Running on a real phone instead of the emulator therefore means changing the host in corePlatformModule,
 * using a certificate that is valid for that address, and building again.
 *
 * @param host the name or IP address of the machine the server runs on, without protocol or port.
 */
class ApiConfig(val host: String) {
    // https since the API has it (A-07, W-A1); a debug build trusts our self-signed certificate through
    // network_security_config.xml (FTD §11.3).
    // The trailing slash is required: without it, Ktor replaces the last segment ("v1") with the request path.
    val baseUrl = "https://$host:$PORT/api/v1/"
}
