package com.restpartijen.api.security

import io.ktor.client.HttpClient
import io.ktor.client.engine.cio.CIO
import io.ktor.client.request.bearerAuth
import io.ktor.client.request.get
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import io.ktor.network.tls.certificates.buildKeyStore
import io.ktor.network.tls.certificates.saveToFile
import io.ktor.network.tls.extensions.HashAlgorithm
import io.ktor.server.engine.ConnectorType
import io.ktor.server.netty.EngineMain
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import nl.restpartijen.core.security.dto.LoginRequest
import nl.restpartijen.core.security.dto.LoginResponse
import java.io.File
import java.net.InetAddress
import java.security.KeyStore
import javax.net.ssl.TrustManagerFactory
import javax.net.ssl.X509TrustManager
import kotlin.io.path.createTempDirectory
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

/**
 * W-A1: the real application, started the way production starts it (EngineMain with the real application.yaml),
 * on a real https connector. testApplication has no network and no TLS, so it cannot show this.
 * The certificate and the keystore are made for this test only and deleted afterwards.
 */
class HttpsLoginRealAppTest {
    private val keyAlias = "test-key"

    // Throwaway: protects a keystore that only exists during this test. Not a real secret.
    private val keyPassword = "test-only-password"

    /** The one demo password of all seed accounts (SeedData, README.md). */
    private val demoPassword = "Demo-Restpartij-2026"

    @Test
    fun `login and a protected call work over https`() = runBlocking {
        val directory = createTempDirectory("https-test").toFile()
        var properties: Map<String, String> = emptyMap()
        try {
            // 1. A throwaway self-signed certificate, valid for the names the real one has.
            val keyStore = buildKeyStore {
                certificate(keyAlias) {
                    password = keyPassword
                    // The defaults (SHA-1, 1024 bits) are too weak for a current JDK.
                    hash = HashAlgorithm.SHA256
                    keySizeInBits = 2048
                    domains = listOf("localhost")
                    ipAddresses = listOf(InetAddress.getByName("127.0.0.1"), InetAddress.getByName("10.0.2.2"))
                }
            }
            val keyStoreFile = File(directory, "test.p12")
            keyStore.saveToFile(keyStoreFile, keyPassword)

            // 2. application.yaml reads these from the environment. System properties stand in for the
            //    environment (Ktor looks at them first), so the test can set them. Port 0: a free port.
            properties = mapOf(
                "JWT_SECRET" to "0123456789abcdef0123456789abcdef",
                "OFF_CONTACT_EMAIL" to "test@example.org",
                "HTTPS_PORT" to "0",
                "HTTPS_KEYSTORE_PATH" to keyStoreFile.path,
                "HTTPS_KEYSTORE_PASSWORD" to keyPassword,
                "HTTPS_KEY_PASSWORD" to keyPassword,
                "HTTPS_KEY_ALIAS" to keyAlias,
            )
            properties.forEach { (name, value) -> System.setProperty(name, value) }

            // 3. The same call as production's main(); only the http port is overridden, so the test
            //    does not clash with a running server on 8080.
            val server = EngineMain.createServer(arrayOf("-P:ktor.deployment.port=0"))
            server.startSuspend(wait = false)

            // 4. A client that trusts only the certificate, like the app will.
            val trustStore = KeyStore.getInstance(KeyStore.getDefaultType()).apply {
                load(null, null)
                setCertificateEntry("server", keyStore.getCertificate(keyAlias))
            }
            val x509TrustManager = TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm())
                .apply { init(trustStore) }
                .trustManagers
                .filterIsInstance<X509TrustManager>()
                .first()
            val client = HttpClient(CIO) { engine { https { trustManager = x509TrustManager } } }

            try {
                val httpsPort = server.engine.resolvedConnectors().firstOrNull { it.type == ConnectorType.HTTPS }?.port
                assertNotNull(httpsPort, "The server has no https connector")
                val baseUrl = "https://localhost:$httpsPort/api/v1"

                // 5. Log in over https ...
                val login = client.post("$baseUrl/auth/login") {
                    contentType(ContentType.Application.Json)
                    setBody(Json.encodeToString(LoginRequest("admin@mail.com", demoPassword)))
                }
                assertEquals(HttpStatusCode.OK, login.status)
                val token = Json.decodeFromString<LoginResponse>(login.bodyAsText()).token

                // 6. ... and call a protected endpoint with the token.
                val overview = client.get("$baseUrl/admin/products") { bearerAuth(token) }
                assertEquals(HttpStatusCode.OK, overview.status)
            } finally {
                client.close()
                server.stopSuspend(0, 0)
            }
        } finally {
            properties.keys.forEach { System.clearProperty(it) }
            directory.deleteRecursively()
        }
    }
}
