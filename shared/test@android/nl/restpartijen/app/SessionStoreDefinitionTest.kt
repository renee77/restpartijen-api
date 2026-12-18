package nl.restpartijen.app

import nl.restpartijen.app.core.session.FakeSessionStore
import nl.restpartijen.app.core.session.SessionStore
import nl.restpartijen.app.core.session.persistedSessionStoreName
import org.koin.core.annotation.KoinInternalApi
import org.koin.dsl.koinApplication
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class SessionStoreDefinitionTest {
    // Koin has no public way to list its definitions, so this test uses the internal registry. It only reads.
    @OptIn(KoinInternalApi::class)
    @Test
    fun koinDefinesTheStoreInUseAndThePersistedStoreAndNotTheFake() {
        val app = koinApplication { modules(koinModules) }

        try {
            // Loading the modules does not run a definition, so no Android Context is needed.
            val definitions = app.koin.instanceRegistry.instances.values.map { it.beanDefinition }.distinct()
            val stores = definitions.filter { SessionStore::class in listOf(it.primaryType) + it.secondaryTypes }

            // The one that everyone gets by asking for a SessionStore (K-A4): the session in use, without a name.
            assertEquals(1, stores.count { it.qualifier == null }, "Koin must define exactly one unnamed SessionStore")
            // The one that only AuthViewModel asks for, by name: the ordinary encrypted store of the device.
            assertEquals(
                1,
                stores.count { it.qualifier == persistedSessionStoreName },
                "Koin must define exactly one persisted SessionStore",
            )
            assertEquals(2, stores.size, "Koin must define no other SessionStore")
            assertTrue(
                definitions.none { FakeSessionStore::class in listOf(it.primaryType) + it.secondaryTypes },
                "FakeSessionStore must not be defined in Koin",
            )
        } finally {
            app.close()
        }
    }
}
