package com.br.persistentcalculator.core.operation.data.repository

import android.database.sqlite.SQLiteConstraintException
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.br.persistentcalculator.core.common.IdProvider
import com.br.persistentcalculator.core.common.MonotonicTimeProvider
import com.br.persistentcalculator.core.database.CalculatorDatabase
import com.br.persistentcalculator.core.expression.model.AngleMode
import com.br.persistentcalculator.core.operation.data.memory.InMemorySessionOperationLog
import com.br.persistentcalculator.core.operation.domain.model.NewOperation
import com.br.persistentcalculator.core.operation.domain.model.Operation
import com.br.persistentcalculator.core.operation.domain.session.SessionOperationLog
import com.br.persistentcalculator.core.testing.FakeIdProvider
import com.br.persistentcalculator.core.testing.FakeTimeProvider
import java.math.BigDecimal
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class RoomOperationRepositoryTest {
    private val database = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), CalculatorDatabase::class.java)
        .allowMainThreadQueries()
        .build()
    private val timeProvider = FakeTimeProvider(startMillis = 1_000L)
    private val sessionLog = InMemorySessionOperationLog()

    /** Fita que anota, a cada `put`, se a operação já estava no banco naquele momento. */
    private val storedBeforePut = mutableListOf<Boolean>()

    /** Linhas no banco no momento de cada `clear` da fita. */
    private val storedRowsAtClear = mutableListOf<Int>()
    private val observingLog = object : SessionOperationLog by sessionLog {
        override suspend fun put(operation: Operation) {
            storedBeforePut += database.operationDao().getById(operation.id) != null
            sessionLog.put(operation)
        }

        override suspend fun clear() {
            storedRowsAtClear += database.operationDao().observeAll().first().size
            sessionLog.clear()
        }
    }

    private fun TestScope.repository(idProvider: IdProvider = FakeIdProvider()) = RoomOperationRepository(
        dao = database.operationDao(),
        sessionLog = observingLog,
        idProvider = idProvider,
        monotonicTime = MonotonicTimeProvider(timeProvider),
        ioDispatcher = StandardTestDispatcher(testScheduler),
    )

    private fun newOperation(expression: String = "2+3", result: String = "5", parentId: String? = null) = NewOperation(
        expression = expression,
        postfixNotation = "2 3 +",
        result = BigDecimal(result),
        angleMode = AngleMode.DEG,
        parentId = parentId,
    )

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun `given new operation when recorded then id and timestamp come from the providers and it is stored`() = runTest {
        val repository = repository()

        val recorded = repository.record(newOperation())

        val expected = Operation("id-1", null, 1_000L, "2+3", "2 3 +", BigDecimal("5"), AngleMode.DEG)
        assertEquals(expected, recorded)
        assertEquals(expected, repository.getById("id-1"))
        assertEquals(listOf(expected), repository.observeAll().first())
        assertEquals(expected, repository.observeById("id-1").first())
    }

    @Test
    fun `given chained operations when read then children and lineage are mapped`() = runTest {
        val repository = repository()
        val root = repository.record(newOperation())
        timeProvider.advanceBy(10)
        val child = repository.record(newOperation(expression = "5×4", result = "20", parentId = root.id))

        assertEquals(listOf(child), repository.getChildren(root.id))
        assertEquals(listOf(root, child), repository.getLineage(child.id))
        assertEquals(listOf(child, root), repository.observeAll().first())
    }

    @Test
    fun `given parent deleted before the next equals when recorded then the operation becomes a root`() = runTest {
        val repository = repository()
        val parent = repository.record(newOperation())
        repository.delete(parent.id)

        val recorded = repository.record(newOperation(parentId = parent.id))

        assertNull(recorded.parentId)
        assertNull(repository.getById(recorded.id)?.parentId)
    }

    @Test
    fun `given operations when deleted one by one or all then they are gone`() = runTest {
        val repository = repository()
        val first = repository.record(newOperation())
        repository.record(newOperation())

        repository.delete(first.id)
        val afterDelete = repository.observeAll().first().map { it.id }
        repository.deleteAll()

        assertEquals(listOf("id-2"), afterDelete)
        assertEquals(emptyList<Operation>(), repository.observeAll().first())
    }

    @Test
    fun `given new operation when recorded then it goes to the session log after the database`() = runTest {
        val repository = repository()

        val recorded = repository.record(newOperation())

        assertEquals(listOf(recorded), sessionLog.observe().first())
        assertEquals(listOf(true), storedBeforePut)
    }

    @Test
    fun `given database failure when recording then the session log does not receive the operation`() = runTest {
        val repository = repository(idProvider = { "same" })
        val first = repository.record(newOperation())

        val failure = runCatching { repository.record(newOperation(expression = "7×6", result = "42")) }.exceptionOrNull()

        assertTrue("$failure", failure is SQLiteConstraintException)
        assertEquals(listOf(first), sessionLog.observe().first())
    }

    @Test
    fun `given stopped clock when recording several operations then timestamps are strictly increasing`() = runTest {
        val repository = repository()

        val timestamps = List(3) { repository.record(newOperation()).timestamp }

        assertEquals(listOf(1_000L, 1_001L, 1_002L), timestamps)
        assertEquals(timestamps, sessionLog.observe().first().map { it.timestamp })
    }

    @Test
    fun `given database and session log when all are deleted then both are empty and the log is cleared after the database`() = runTest {
        val repository = repository()
        repeat(2) { repository.record(newOperation()) }

        repository.deleteAll()

        assertEquals(emptyList<Operation>(), repository.observeAll().first())
        assertEquals(emptyList<Operation>(), sessionLog.observe().first())
        assertEquals(listOf(0), storedRowsAtClear)
    }

    @Test
    fun `given database failure when all are deleted then the session log keeps its operations and the error reaches the caller`() =
        runTest {
            val repository = repository()
            val recorded = repository.record(newOperation())
            database.close()

            val failure = runCatching { repository.deleteAll() }.exceptionOrNull()

            assertTrue("$failure", failure is IllegalStateException)
            assertEquals(listOf(recorded), sessionLog.observe().first())
            assertEquals(emptyList<Int>(), storedRowsAtClear)
        }

    @Test(expected = SQLiteConstraintException::class)
    fun `given dao failure when recording then the error reaches the caller`() = runTest {
        // Mesmo id duas vezes: o insert (ABORT) falha e o repositório não engole o erro.
        val repository = repository(idProvider = { "same" })
        repository.record(newOperation())

        repository.record(newOperation())
    }
}
