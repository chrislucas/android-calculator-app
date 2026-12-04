package com.br.persistentcalculator.core.operation.data.local

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.br.persistentcalculator.core.database.CalculatorDatabase
import com.br.persistentcalculator.core.operation.data.operationEntity
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class OperationDaoTest {
    private val database = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), CalculatorDatabase::class.java)
        .allowMainThreadQueries()
        .build()
    private val dao = database.operationDao()

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun `given inserted operation when read by id then it comes back`() = runTest {
        val entity = operationEntity("a", result = "0.3333333333333333333333333333333333")

        dao.insert(entity)

        assertEquals(entity, dao.getById("a"))
        assertNull(dao.getById("missing"))
    }

    @Test
    fun `given observer when operations are inserted then list is reemitted newest first`() = runTest {
        val emissions = Channel<List<String>>(Channel.UNLIMITED)
        backgroundScope.launch { dao.observeAll().collect { list -> emissions.send(list.map { it.id }) } }
        val initial = emissions.receive()

        dao.insert(operationEntity("old", timestamp = 1))
        val afterFirst = emissions.receive()
        dao.insert(operationEntity("new", timestamp = 2))
        val afterSecond = emissions.receive()

        assertEquals(emptyList<String>(), initial)
        assertEquals(listOf("old"), afterFirst)
        assertEquals(listOf("new", "old"), afterSecond)
    }

    @Test
    fun `given observer by id when the operation is deleted then null is emitted`() = runTest {
        dao.insert(operationEntity("a"))
        val emissions = Channel<String?>(Channel.UNLIMITED)
        backgroundScope.launch { dao.observeById("a").collect { emissions.send(it?.id) } }
        val before = emissions.receive()

        dao.deleteById("a")

        assertEquals("a", before)
        assertNull(emissions.receive())
    }

    @Test
    fun `given children when listed then they come oldest first and only direct ones`() = runTest {
        dao.insert(operationEntity("root", timestamp = 1))
        dao.insert(operationEntity("late", parentId = "root", timestamp = 30))
        dao.insert(operationEntity("early", parentId = "root", timestamp = 20))
        dao.insert(operationEntity("grandchild", parentId = "early", timestamp = 40))

        assertEquals(listOf("early", "late"), dao.getChildren("root").map { it.id })
    }

    @Test
    fun `given operations with zero one and three children when observed with counts then each count is right in one query`() = runTest {
        dao.insert(operationEntity("none", timestamp = 1))
        dao.insert(operationEntity("one", timestamp = 2))
        dao.insert(operationEntity("three", timestamp = 3))
        dao.insert(operationEntity("one-child", parentId = "one", timestamp = 4))
        (1..3).forEach { dao.insert(operationEntity("three-child-$it", parentId = "three", timestamp = 4L + it)) }
        dao.insert(operationEntity("grandchild", parentId = "three-child-1", timestamp = 10))

        val rows = dao.observeAllWithChildCount().first()

        assertEquals(
            mapOf(
                "none" to 0,
                "one" to 1,
                "three" to 3,
                "one-child" to 0,
                "three-child-1" to 1,
                "three-child-2" to 0,
                "three-child-3" to 0,
                "grandchild" to 0,
            ),
            rows.associate { it.operation.id to it.childCount },
        )
        // Mesma ordem de observeAll (mais recente primeiro) e cada operação uma vez só, apesar do JOIN.
        assertEquals(dao.observeAll().first().map { it.id }, rows.map { it.operation.id })
    }

    @Test
    fun `given chain of depth 3 when lineage is read then it goes from root to the operation`() = runTest {
        dao.insert(operationEntity("root", timestamp = 1))
        dao.insert(operationEntity("child", parentId = "root", timestamp = 2))
        dao.insert(operationEntity("grandchild", parentId = "child", timestamp = 3))
        dao.insert(operationEntity("sibling", parentId = "root", timestamp = 4))

        assertEquals(listOf("root", "child", "grandchild"), dao.getLineage("grandchild", maxDepth = 1000).map { it.id })
        assertEquals(listOf("root"), dao.getLineage("root", maxDepth = 1000).map { it.id })
        assertEquals(emptyList<String>(), dao.getLineage("missing", maxDepth = 1000))
    }

    @Test
    fun `given depth limit when lineage is read then it stops at the limit`() = runTest {
        dao.insert(operationEntity("root", timestamp = 1))
        dao.insert(operationEntity("child", parentId = "root", timestamp = 2))
        dao.insert(operationEntity("grandchild", parentId = "child", timestamp = 3))

        assertEquals(listOf("child", "grandchild"), dao.getLineage("grandchild", maxDepth = 1).map { it.id })
    }

    @Test
    fun `given parent with children when parent is deleted then children become roots`() = runTest {
        dao.insert(operationEntity("root", timestamp = 1))
        dao.insert(operationEntity("child", parentId = "root", timestamp = 2))

        dao.deleteById("root")

        assertNull(dao.getById("root"))
        assertNull(dao.getById("child")?.parentId)
        assertEquals("child", dao.getById("child")?.id)
    }

    @Test(expected = android.database.sqlite.SQLiteConstraintException::class)
    fun `given unknown parent when inserted then the foreign key rejects it`() = runTest {
        dao.insert(operationEntity("orphan", parentId = "missing"))
    }

    @Test
    fun `given operations when all are deleted then the table is empty`() = runTest {
        dao.insert(operationEntity("a", timestamp = 1))
        dao.insert(operationEntity("b", parentId = "a", timestamp = 2))

        dao.deleteAll()

        assertNull(dao.getById("a"))
        assertNull(dao.getById("b"))
    }
}
