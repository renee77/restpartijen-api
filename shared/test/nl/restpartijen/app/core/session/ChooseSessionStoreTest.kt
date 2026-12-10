package nl.restpartijen.app.core.session

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import nl.restpartijen.app.core.model.Role
import nl.restpartijen.app.core.model.Session
import kotlin.test.Test
import kotlin.test.assertEquals

class ChooseSessionStoreTest {
    private val session = Session("token", Role.SUPPLIER, 7)

    @Test
    fun usesTheEncryptedStoreWhenTheKeyIsProtected() = runBlocking {
        val dataStore = FakeDataStore(SessionData())
        val store = chooseSessionStore(
            keyIsProtected = true,
            encryptedStore = { DataStoreSessionStore(dataStore) },
        )

        store.save(session)

        assertEquals(session.toData(), dataStore.data.first())
        assertEquals(session, store.session.first())
    }

    @Test
    fun usesTheMemoryStoreWhenTheKeyIsNotProtected() = runBlocking {
        val store = chooseSessionStore(
            keyIsProtected = false,
            encryptedStore = { DataStoreSessionStore(FakeDataStore(SessionData())) },
        )

        store.save(session)

        assertEquals(session, store.session.first())
    }

    @Test
    fun neverBuildsTheEncryptedStoreWhenTheKeyIsNotProtected() = runBlocking {
        var builds = 0
        val store = chooseSessionStore(
            keyIsProtected = false,
            encryptedStore = {
                builds++
                DataStoreSessionStore(FakeDataStore(SessionData()))
            },
        )

        store.save(session)
        store.clear()
        store.session.first()

        assertEquals(0, builds)
    }

    @Test
    fun writesNothingToTheEncryptedDataStoreWhenTheKeyIsNotProtected() = runBlocking {
        val dataStore = FakeDataStore(SessionData())
        val store = chooseSessionStore(
            keyIsProtected = false,
            encryptedStore = { DataStoreSessionStore(dataStore) },
        )

        store.save(session)

        assertEquals(SessionData(), dataStore.data.first())
    }
}
