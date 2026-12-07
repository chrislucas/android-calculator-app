package com.br.persistentcalculator.core.operation.data.memory

import com.br.persistentcalculator.core.expression.model.AngleMode
import com.br.persistentcalculator.core.operation.domain.model.Operation
import java.math.BigDecimal
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class InMemorySessionOperationLogTest {
    private val log = InMemorySessionOperationLog()

    private fun operation(timestamp: Long) =
        Operation("id-$timestamp", null, timestamp, "$timestamp+1", "$timestamp 1 +", BigDecimal(timestamp + 1), AngleMode.DEG)

    @Test
    fun `given new log when observed then it is empty`() = runTest {
        assertEquals(emptyList<Operation>(), log.observe().first())
    }

    @Test
    fun `given operations put out of order when observed then they come in increasing timestamp`() = runTest {
        listOf(30L, 10L, 20L).forEach { log.put(operation(it)) }

        assertEquals(listOf(10L, 20L, 30L), log.observe().first().map { it.timestamp })
    }

    @Test
    fun `given timestamp when read then the operation with that key is returned`() = runTest {
        log.put(operation(10L))
        log.put(operation(20L))

        assertEquals(operation(20L), log.get(20L))
        assertNull(log.get(15L))
    }

    @Test
    fun `given more than two hundred operations when put then the oldest are dropped`() = runTest {
        (1L..250L).forEach { log.put(operation(it)) }

        val entries = log.observe().first()
        assertEquals(200, entries.size)
        assertEquals(51L, entries.first().timestamp)
        assertEquals(250L, entries.last().timestamp)
        assertNull(log.get(50L))
    }

    @Test
    fun `given entries when cleared then the log is empty`() = runTest {
        log.put(operation(1L))

        log.clear()

        assertEquals(emptyList<Operation>(), log.observe().first())
        assertNull(log.get(1L))
    }

    @Test
    fun `given one hundred parallel puts when observed then none is lost`() = runBlocking {
        withContext(Dispatchers.Default) {
            (1L..100L).forEach { timestamp -> launch { log.put(operation(timestamp)) } }
        }

        val entries = log.observe().first()
        assertEquals(100, entries.size)
        assertTrue(entries.zipWithNext().all { (older, newer) -> older.timestamp < newer.timestamp })
    }
}
