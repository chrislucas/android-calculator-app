package com.br.persistentcalculator.feature.graph.data.local

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class GraphFunctionDaoTest {
    private val database = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), GraphDatabase::class.java)
        .allowMainThreadQueries()
        .build()
    private val dao = database.graphFunctionDao()

    @After
    fun tearDown() {
        database.close()
    }

    private fun entity(id: String, position: Int) =
        GraphFunctionEntity(id = id, position = position, source = "x^$position", colorIndex = position, isVisible = position % 2 == 0)

    @Test
    fun `given functions inserted out of order when read then they come back by position`() = runTest {
        dao.insertAll(listOf(entity("c", 2), entity("a", 0), entity("b", 1)))

        assertEquals(listOf("a", "b", "c"), dao.getAll().map { it.id })
        assertEquals(entity("c", 2), dao.getAll().last())
    }

    @Test
    fun `given saved functions when replaced then only the new list remains`() = runTest {
        dao.insertAll(listOf(entity("old1", 0), entity("old2", 1)))

        dao.replaceAll(listOf(entity("new", 0), entity("old2", 1)))

        assertEquals(listOf("new", "old2"), dao.getAll().map { it.id })
    }

    @Test
    fun `given replacement that fails when replaced then the old list is kept`() = runTest {
        dao.insertAll(listOf(entity("a", 0), entity("b", 1)))

        // Dois com o mesmo id: o INSERT falha no meio e a transação desfaz o DELETE.
        val failure = runCatching { dao.replaceAll(listOf(entity("x", 0), entity("x", 1))) }.exceptionOrNull()

        assertNotNull(failure)
        assertEquals(listOf("a", "b"), dao.getAll().map { it.id })
    }

    @Test
    fun `given saved functions when all are deleted then the table is empty`() = runTest {
        dao.insertAll(listOf(entity("a", 0)))

        dao.deleteAll()

        assertTrue(dao.getAll().isEmpty())
    }
}
