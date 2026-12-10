import androidx.datastore.core.DataStore
import androidx.datastore.core.DataStoreFactory
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.job
import kotlinx.coroutines.runBlocking
import nl.restpartijen.app.core.model.Role
import nl.restpartijen.app.core.model.Session
import nl.restpartijen.app.core.session.DataStoreSessionStore
import nl.restpartijen.app.core.session.FakeDataStore
import nl.restpartijen.app.core.session.SessionData
import nl.restpartijen.app.core.session.SessionDataSerializer
import java.io.File
import java.nio.file.Files
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout

class DataStoreSessionStoreTest {
    // Everything that a test creates lives in this one directory, so one delete removes all of it,
    // including the temporary files that DataStore makes next to its own file.
    private val directory = Files.createTempDirectory("session-test").toFile()

    // The scope of the DataStores. We stop it before we delete the files, so no DataStore is still using them.
    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())

    @AfterTest
    fun cleanUp() {
        scope.cancel()
        directory.deleteRecursively()
    }

    // A file that does not exist yet, so a DataStore starts empty. A test can pass the same file again
    // when it needs a second store on the same file.
    private fun newFile() = File.createTempFile("session-test", ".json", directory).also { it.delete() }

    private fun createTestDataStore(
        file: File = newFile(),
        storeScope: CoroutineScope = scope,
    ): DataStore<SessionData> = DataStoreFactory.create(
        serializer = SessionDataSerializer,
        scope = storeScope,
        produceFile = { file },
    )

    @Test
    fun saveMakesSessionEmitThatSession() = runBlocking {
        val store = DataStoreSessionStore(createTestDataStore())
        val session = Session("token", Role.COLLECTOR, null)
        store.save(session)
        assertEquals(session, store.session.first())
    }

    @Test
    fun clearMakesSessionEmitNull() = runBlocking {
        val store = DataStoreSessionStore(FakeDataStore(SessionData()))
        store.save(Session("token", Role.SUPPLIER, null))
        store.clear()
        assertNull(store.session.first())
    }

    @Test
    fun secondSaveReplacesTheFirst() = runBlocking {
        val store = DataStoreSessionStore(FakeDataStore(SessionData()))
        val session1 = Session("token1", Role.SUPPLIER, null)
        val session2 = Session("token2", Role.COLLECTOR, null)
        store.save(session1)
        store.save(session2)
        assertEquals(session2, store.session.first())
    }

    @Test
    fun emptyStoreEmitsNull() = runBlocking {
        val store = DataStoreSessionStore(createTestDataStore())
        assertNull(store.session.first())
    }

    @Test
    fun aNewStoreOnTheSameFileSeesTheSavedSession() = runBlocking {
        val file = newFile()
        val firstScope = CoroutineScope(Dispatchers.IO + SupervisorJob())
        val session = Session("token", Role.SUPPLIER, 1234L)

        DataStoreSessionStore(createTestDataStore(file, firstScope)).save(session)

        // The app stops: the first DataStore ends. Two DataStores on one file at the same time are not allowed.
        firstScope.coroutineContext.job.cancelAndJoin()

        // The app starts again, on the same file (A-13).
        val second = DataStoreSessionStore(createTestDataStore(file))
        assertEquals(session, second.session.first())
    }

    @Test
    fun saveAndClearMakeTheSessionEmitAgain() = runBlocking {
        val store = DataStoreSessionStore(createTestDataStore())
        val session = Session("token", Role.SUPPLIER, 1234L)
        // Every value that the flow emits lands here, in order.
        val values = Channel<Session?>(Channel.UNLIMITED)
        val collector = launch { store.session.collect { values.send(it) } }

        try {
            // A timeout, so a missing value fails the test instead of hanging it.
            withTimeout(5_000) {
                // Wait for the start value first, so save cannot overtake it.
                assertNull(values.receive())
                store.save(session)
                assertEquals(session, values.receive())
                store.clear()
                assertNull(values.receive())
            }
        } finally {
            collector.cancel()
        }
    }

    // A DataStore that cannot read or write, as a disk error would.
    private class FailingDataStore : DataStore<SessionData> {
        override val data: Flow<SessionData> = flow { throw kotlinx.io.IOException("cannot read") }

        override suspend fun updateData(transform: suspend (t: SessionData) -> SessionData): SessionData =
            throw kotlinx.io.IOException("cannot write")
    }

    @Test
    fun anUnreadableFileMeansNoSessionInsteadOfACrash() = runBlocking {
        val store = DataStoreSessionStore(FailingDataStore())

        assertNull(store.session.first())
    }
}
