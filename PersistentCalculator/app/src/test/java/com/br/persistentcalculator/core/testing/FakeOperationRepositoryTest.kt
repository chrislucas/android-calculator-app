package com.br.persistentcalculator.core.testing

import com.br.persistentcalculator.core.expression.model.AngleMode
import com.br.persistentcalculator.core.operation.domain.model.NewOperation
import com.br.persistentcalculator.core.operation.domain.model.OperationLineage
import com.br.persistentcalculator.core.operation.domain.model.OperationWithChildCount
import java.io.IOException
import java.math.BigDecimal
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FakeOperationRepositoryTest {
    private val time = FakeTimeProvider(startMillis = 100L)
    private val repository = FakeOperationRepository(FakeIdProvider(), time)

    private fun newOperation(parentId: String? = null) = NewOperation("2+3", "2 3 +", BigDecimal(5), AngleMode.DEG, parentId)

    @Test
    fun `given new operations when recorded then ids and timestamps come from the fakes`() = runTest {
        val first = repository.record(newOperation())
        time.advanceBy(5)
        val second = repository.record(newOperation(parentId = first.id))

        assertEquals("id-1" to 100L, first.id to first.timestamp)
        assertEquals(Triple("id-2", 105L, "id-1"), Triple(second.id, second.timestamp, second.parentId))
        assertEquals(listOf(second, first), repository.observeAll().first())
        assertEquals(OperationLineage(listOf(first), second, emptyList(), listOf(second), 0), repository.getLineage(second.id))
        assertEquals(
            listOf(OperationWithChildCount(second, 0), OperationWithChildCount(first, 1)),
            repository.observeAllWithChildCount().first(),
        )
        assertEquals(listOf(second), repository.getChildren(first.id))
    }

    @Test
    fun `given same timestamp when observed then the last recorded comes first`() = runTest {
        val first = repository.record(newOperation())
        val second = repository.record(newOperation())

        assertEquals(listOf(second, first), repository.observeAll().first())
    }

    @Test
    fun `given parent deleted when children are read or a new child is recorded then they are roots`() = runTest {
        val parent = repository.record(newOperation())
        val child = repository.record(newOperation(parentId = parent.id))

        repository.delete(parent.id)

        assertNull(repository.getById(child.id)?.parentId)
        assertNull(repository.record(newOperation(parentId = parent.id)).parentId)
    }

    @Test(expected = IOException::class)
    fun `given failure switched on when recording then an IOException is thrown`() = runTest {
        repository.failOnRecord = true

        repository.record(newOperation())
    }
}
